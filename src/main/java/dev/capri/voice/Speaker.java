package dev.capri.voice;

import java.util.Locale;

/**
 * Capri's voice: the OS built-in text-to-speech (macOS `say`, Windows SAPI) using a bright,
 * upbeat female system voice. No audio is bundled and no real person's voice is imitated.
 */
public final class Speaker {
    private static Process current;

    public static synchronized void say(String text) {
        if (text == null || text.isBlank()) return;
        stop();
        String clean = text.replaceAll("[\"`$\\\\]", "").replace("\n", ". ");
        if (clean.length() > 300) clean = clean.substring(0, 300);
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        try {
            if (os.contains("mac")) {
                current = new ProcessBuilder("say", "-v", System.getProperty("capri.voice", "Samantha"), "-r", "195", clean).start();
            } else if (os.contains("win")) {
                String ps = "Add-Type -AssemblyName System.Speech; $s = New-Object System.Speech.Synthesis.SpeechSynthesizer; "
                        + "try { $s.SelectVoiceByHints('Female') } catch {}; $s.Rate = 1; $s.Speak('" + clean.replace("'", "''") + "')";
                current = new ProcessBuilder("powershell", "-NoProfile", "-Command", ps).start();
            }
        } catch (Exception ignored) { /* no TTS available: silent */ }
    }

    public static synchronized void stop() {
        if (current != null && current.isAlive()) current.destroy();
    }

    private Speaker() { }
}
