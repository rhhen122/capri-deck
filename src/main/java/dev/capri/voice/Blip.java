package dev.capri.voice;

import javax.sound.sampled.*;
import java.util.Random;

/**
 * Capri's "voice": a short synthesized blip per letter, like a visual novel / Undertale text box.
 * Generated in code (no audio files, no real person's voice).
 */
public final class Blip {
    private static final float RATE = 22050f;
    private static final Random R = new Random();
    private static volatile boolean muted;
    private static SourceDataLine line;

    public static void setMuted(boolean m) { muted = m; }
    public static boolean isMuted() { return muted; }

    private static synchronized SourceDataLine line() {
        if (line == null) {
            try {
                AudioFormat f = new AudioFormat(RATE, 16, 1, true, false);
                line = AudioSystem.getSourceDataLine(f);
                line.open(f, 4096);
                line.start();
            } catch (Exception e) { line = null; }
        }
        return line;
    }

    /** Play one blip for a character; pitch varies slightly per letter so speech feels alive. */
    public static void play(char c) {
        if (muted || !Character.isLetterOrDigit(c)) return;
        SourceDataLine l = line();
        if (l == null) return;
        // pitch: base ~ E5, shifted by letter, small random wobble. Upbeat, slightly high.
        double freq = 660 * Math.pow(2, ((Character.toLowerCase(c) % 12) - 4) / 24.0) * (1 + (R.nextDouble() - 0.5) * 0.03);
        int n = (int) (RATE * 0.055);
        byte[] buf = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            double ph = (i * freq / RATE) % 1.0;
            double sq = ph < 0.5 ? 1 : -1;                      // square wave
            double env = Math.min(1, i / 60.0) * (1 - (double) i / n); // quick attack, linear decay
            short v = (short) (sq * env * 5200);
            buf[2 * i] = (byte) v;
            buf[2 * i + 1] = (byte) (v >> 8);
        }
        synchronized (Blip.class) {
            if (l.available() >= buf.length) l.write(buf, 0, buf.length);
        }
    }

    private Blip() { }
}
