package dev.capri.voice;

import dev.capri.core.Config;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Capri's voice: the OS built-in text-to-speech (macOS `say`, Windows SAPI).
 * No audio is bundled and no real person's voice is imitated; the user picks any installed voice.
 */
public final class Speaker {
    private static Process current;
    private static volatile String voice;

    private static boolean mac() { return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac"); }
    private static boolean win() { return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win"); }
    private static Path voiceFile() { return Config.dir().resolve("voice.txt"); }

    public static String voice() {
        if (voice == null) {
            try { voice = Files.isRegularFile(voiceFile()) ? Files.readString(voiceFile()).trim() : ""; }
            catch (Exception e) { voice = ""; }
            if (voice.isEmpty()) voice = mac() ? "Samantha" : "";
        }
        return voice;
    }

    public static void setVoice(String name) {
        voice = name;
        try { Files.createDirectories(Config.dir()); Files.writeString(voiceFile(), name); } catch (Exception ignored) { }
    }

    /** Names of installed system voices (English first on macOS). */
    public static List<String> listVoices() {
        List<String> out = new ArrayList<>();
        try {
            Process p = mac()
                    ? new ProcessBuilder("say", "-v", "?").start()
                    : new ProcessBuilder("powershell", "-NoProfile", "-Command",
                        "Add-Type -AssemblyName System.Speech; (New-Object System.Speech.Synthesis.SpeechSynthesizer).GetInstalledVoices() | % { $_.VoiceInfo.Name }").start();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String l;
                while ((l = r.readLine()) != null) {
                    if (mac()) {
                        if (!l.contains(" en_")) continue;
                        l = l.replaceAll("\\s+[a-z]{2}_[A-Z]{2}\\s+#.*$", "").trim();
                    }
                    if (!l.isBlank() && !out.contains(l.trim())) out.add(l.trim());
                }
            }
        } catch (Exception ignored) { }
        return out;
    }

    public static synchronized void say(String text) {
        if (text == null || text.isBlank()) return;
        stop();
        String clean = text.replaceAll("[\"`$\\\\]", "").replace("\n", ". ");
        if (clean.length() > 300) clean = clean.substring(0, 300);
        try {
            if (mac()) {
                current = new ProcessBuilder("say", "-v", voice(), "-r", "195", clean).start();
            } else if (win()) {
                String v = voice();
                String pick = v.isEmpty() ? "try { $s.SelectVoiceByHints('Female') } catch {}"
                        : "try { $s.SelectVoice('" + v.replace("'", "''") + "') } catch {}";
                String ps = "Add-Type -AssemblyName System.Speech; $s = New-Object System.Speech.Synthesis.SpeechSynthesizer; "
                        + pick + "; $s.Rate = 1; $s.Speak('" + clean.replace("'", "''") + "')";
                current = new ProcessBuilder("powershell", "-NoProfile", "-Command", ps).start();
            }
        } catch (Exception ignored) { /* no TTS available: silent */ }
    }

    public static synchronized void stop() {
        if (current != null && current.isAlive()) current.destroy();
    }

    private Speaker() { }
}
