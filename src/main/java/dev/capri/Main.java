package dev.capri;

import dev.capri.core.Config;
import dev.capri.ui.SetupWizard;
import dev.capri.ui.Theme;

import javax.swing.SwingUtilities;

public final class Main {
    public static void main(String[] args) {
        boolean force = args.length > 0 && args[0].equals("--setup");
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            Config cfg = Config.load();
            if (force || !cfg.isConfigured()) {
                new SetupWizard(cfg).setVisible(true);
            } else {
                new SetupWizard(cfg, true).setVisible(true);
            }
        });
    }
}
