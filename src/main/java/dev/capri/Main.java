package dev.capri;

import dev.capri.core.Config;
import dev.capri.ui.SetupWizard;
import dev.capri.ui.Theme;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.util.List;

public final class Main {
    public static void main(String[] args) {
        List<String> a = List.of(args);
        if (a.contains("--help") || a.contains("-h")) {
            System.out.println(CliSetup.HELP);
            return;
        }
        if (a.contains("--about")) {
            System.out.println(CliSetup.ABOUT);
            return;
        }
        if (a.contains("--shell")) {
            dev.capri.core.Commands.shell();
            return;
        }
        if (a.contains("--voice")) {
            dev.capri.voice.VoiceListener.runMic();
            return;
        }
        int vf = a.indexOf("--voice-file");
        if (vf >= 0 && a.size() > vf + 1) {
            dev.capri.voice.VoiceListener.runFile(java.nio.file.Path.of(a.get(vf + 1)));
            return;
        }
        Config cfg = Config.load();
        if (a.contains("--cli") || GraphicsEnvironment.isHeadless()) {
            if (cfg.isConfigured() && !a.contains("--setup")) {
                System.out.println("Already linked to " + cfg.provider.label + ". Use --setup to reconfigure.");
                return;
            }
            CliSetup.run(cfg);
            return;
        }
        boolean force = a.contains("--setup");
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            if (cfg.isConfigured() && !force) {
                new dev.capri.ui.Mascot(cfg).setVisible(true);
            } else new SetupWizard(cfg).setVisible(true);
        });
    }
}
