package dev.capri.voice;

import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

import javax.sound.sampled.*;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.*;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Offline wake-word listener: say "Hey Capri" followed by a command.
 * Uses Vosk (Apache-2.0) with the small English model, downloaded once to the Capri config dir.
 */
public final class VoiceListener {
    private static final String MODEL_NAME = "vosk-model-small-en-us-0.15";
    private static final String MODEL_URL = "https://alphacephei.com/vosk/models/" + MODEL_NAME + ".zip";
    private static final float RATE = 16000f;

    /** Receives (command, reply) for every recognised "Hey Capri". command is empty for wake word only. */
    public static volatile java.util.function.BiConsumer<String, String> onCommand;

    public static Thread startBackground() {
        Thread t = new Thread(VoiceListener::runMic, "capri-voice");
        t.setDaemon(true);
        t.start();
        return t;
    }

    public static void runMic() {
        try (Model model = loadModel()) {
            AudioFormat fmt = new AudioFormat(RATE, 16, 1, true, false);
            try (TargetDataLine mic = AudioSystem.getTargetDataLine(fmt)) {
                mic.open(fmt);
                mic.start();
                System.out.println("> LISTENING... say \"Hey Capri\" then your command. Ctrl+C to quit.");
                byte[] buf = new byte[4096];
                try (Recognizer rec = new Recognizer(model, RATE)) {
                    while (true) {
                        int n = mic.read(buf, 0, buf.length);
                        if (n > 0 && rec.acceptWaveForm(buf, n)) handle(text(rec.getResult()));
                    }
                }
            }
        } catch (LineUnavailableException e) {
            System.err.println("Microphone unavailable. Check permissions (macOS: System Settings > Privacy > Microphone, "
                    + "enable your terminal; Windows: Settings > Privacy > Microphone).");
            if (onCommand == null) System.exit(1);
        } catch (Exception e) {
            System.err.println("Voice error: " + e);
            if (onCommand == null) System.exit(1);
        }
    }

    /** Test helper: transcribe a 16 kHz mono WAV file through the same wake-word path. */
    public static void runFile(Path wav) {
        try (Model model = loadModel();
             AudioInputStream in = AudioSystem.getAudioInputStream(wav.toFile());
             Recognizer rec = new Recognizer(model, in.getFormat().getSampleRate())) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) >= 0) {
                if (rec.acceptWaveForm(buf, n)) handle(text(rec.getResult()));
            }
            handle(text(rec.getFinalResult()));
        } catch (Exception e) {
            System.err.println("Voice error: " + e);
            System.exit(1);
        }
    }

    private static void handle(String heard) {
        if (heard.isBlank()) return;
        if (System.getenv("CAPRI_DEBUG") != null) System.out.println("heard: " + heard);
        Optional<String> cmd = WakeWord.extract(heard);
        if (cmd.isEmpty()) return;
        var cb = onCommand;
        if (cmd.get().isEmpty()) {
            System.out.println("> CAPRI: yes?");
            if (cb != null) cb.accept("", "Yes? I'm listening.");
        } else {
            System.out.println("> COMMAND: " + cmd.get());
            final String c = cmd.get();
            Thread t = new Thread(() -> {
                String reply = dev.capri.core.Brain.reply(c);
                System.out.println(reply);
                if (cb != null) cb.accept(c, reply);
            }, "capri-brain");
            t.setDaemon(true);
            t.start();
        }
    }

    private static String text(String json) {
        int i = json.indexOf("\"text\"");
        if (i < 0) return "";
        int a = json.indexOf('"', json.indexOf(':', i) + 1);
        int b = json.indexOf('"', a + 1);
        return a >= 0 && b > a ? json.substring(a + 1, b) : "";
    }

    private static Model loadModel() throws IOException {
        LibVosk.setLogLevel(LogLevel.WARNINGS);
        Path dir = dev.capri.core.Config.dir().resolve("models");
        Path model = dir.resolve(MODEL_NAME);
        if (!Files.isDirectory(model)) {
            System.out.println("> First run: downloading speech model (~40 MB)...");
            Files.createDirectories(dir);
            try (InputStream raw = URI.create(MODEL_URL).toURL().openStream();
                 ZipInputStream zip = new ZipInputStream(raw)) {
                ZipEntry e;
                while ((e = zip.getNextEntry()) != null) {
                    Path out = dir.resolve(e.getName()).normalize();
                    if (!out.startsWith(dir)) throw new IOException("Bad zip entry");
                    if (e.isDirectory()) Files.createDirectories(out);
                    else {
                        Files.createDirectories(out.getParent());
                        Files.copy(zip, out, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
        }
        return new Model(model.toString());
    }

    private VoiceListener() { }
}
