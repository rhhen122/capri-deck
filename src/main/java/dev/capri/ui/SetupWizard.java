package dev.capri.ui;

import dev.capri.core.Config;
import dev.capri.core.ConnectionTester;
import dev.capri.core.Provider;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.net.URI;

/** Setup: welcome -> Capri's art (required) -> connect an AI (optional) -> launch. */
public final class SetupWizard extends JFrame {
    private final Config cfg;
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final JPasswordField keyField = new JPasswordField();
    private final JLabel status = Theme.label(" ", Theme.DIM, Theme.MONO);
    private final JLabel doneText = Theme.label("", Theme.OK, Theme.MONO_BOLD);
    private final JLabel artNote = Theme.label(" ", Theme.DIM, Theme.MONO.deriveFont(12f));
    private JButton connectBtn, artNext;
    private JPanel artList;

    public SetupWizard(Config cfg) { this(cfg, false); }

    public SetupWizard(Config cfg, boolean alreadyConfigured) {
        super("CAPRI DECK // SETUP");
        if (dev.capri.Main.ICON != null) setIconImage(dev.capri.Main.ICON);
        this.cfg = cfg;
        setUndecorated(true);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(720, 560);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);

        root.setOpaque(false);
        root.add(welcome(), "welcome");
        root.add(art(), "art");
        root.add(ai(), "ai");
        root.add(done(), "done");
        JPanel frame = new JPanel(new BorderLayout());
        frame.setBackground(Theme.BG);
        frame.setBorder(BorderFactory.createLineBorder(Theme.PINK, 1));
        frame.add(new TopBar(this), BorderLayout.NORTH);
        frame.add(root, BorderLayout.CENTER);
        setContentPane(frame);

        if (alreadyConfigured) {
            refreshDone();
            cards.show(root, "done");
        }
    }

    private Theme.GridPanel page(String title, String subtitle) {
        Theme.GridPanel p = new Theme.GridPanel(new BorderLayout(0, 16));
        p.setBorder(BorderFactory.createEmptyBorder(32, 40, 32, 40));
        JPanel head = new JPanel(new GridLayout(2, 1, 0, 4));
        head.setOpaque(false);
        head.add(Theme.label(title, Theme.PINK, Theme.TITLE));
        head.add(Theme.label(subtitle, Theme.CYAN, Theme.MONO));
        p.add(head, BorderLayout.NORTH);
        return p;
    }

    private JPanel footer(JComponent... items) {
        JPanel f = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        f.setOpaque(false);
        for (JComponent c : items) f.add(c);
        return f;
    }

    private static String html(String s) { return "<html><center>" + s + "</center></html>"; }

    // ---------- 1. welcome ----------
    private JPanel welcome() {
        Theme.GridPanel p = page("CAPRI_", "// your desktop companion  //  v0.10.0-beta");
        JLabel body = Theme.label("<html>Wake up, choomba.<br><br>"
                + "Two quick steps:<br>"
                + "&nbsp;&nbsp;1. Give Capri a face. She comes with <b>no built-in art</b>,<br>"
                + "&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;so you upload your own images.<br>"
                + "&nbsp;&nbsp;2. Optionally plug in an AI (Claude, ChatGPT, GitHub, or a<br>"
                + "&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;local Ollama). Skip it and she still runs 30+ commands.</html>", Theme.YELLOW, Theme.MONO);
        p.add(body, BorderLayout.CENTER);
        JLabel note = Theme.label("<html>// built with AI assistance (see README)</html>", Theme.DIM, Theme.MONO.deriveFont(12f));
        JButton next = Theme.button("Start", Theme.PINK);
        next.addActionListener(e -> { refreshArt(); cards.show(root, "art"); });
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(note, BorderLayout.WEST);
        south.add(footer(next), BorderLayout.EAST);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    // ---------- 2. art (required) ----------
    private JPanel art() {
        Theme.GridPanel p = page("GIVE CAPRI A FACE", "// upload your own images (PNG, JPG, GIF, WebP)");
        artList = new JPanel(new GridLayout(PoseStore.NAMES.length / 2, 2, 8, 8));
        artList.setOpaque(false);
        Color[] cols = {Theme.PINK, Theme.CYAN, Theme.YELLOW, Theme.OK, Theme.CYAN, Theme.PINK, Theme.OK, Theme.YELLOW};
        for (int i = 0; i < PoseStore.NAMES.length; i++) {
            final String pose = PoseStore.NAMES[i];
            final String label = PoseStore.LABELS[i];
            JButton b = Theme.button(html(label + "<br>" + describe(pose)), cols[i]);
            b.addActionListener(e -> {
                int n = PoseStore.choose(this, pose);
                if (n < 0) return;
                artNote.setForeground(n == 0 ? Theme.PINK : Theme.OK);
                artNote.setText(n == 0 ? "> couldn't read those images" : "> saved " + n + " frame(s) for " + label);
                refreshArt();
            });
            artList.add(b);
        }
        JPanel mid = new JPanel(new BorderLayout(0, 8));
        mid.setOpaque(false);
        mid.add(Theme.label("<html>Start with <b>Hanging out</b> (required). Every other pose falls back to it.<br>"
                + "Pick several images for one pose to animate it, or one wide sprite sheet to split.</html>",
                Theme.DIM, Theme.MONO.deriveFont(12f)), BorderLayout.NORTH);
        mid.add(artList, BorderLayout.CENTER);
        mid.add(artNote, BorderLayout.SOUTH);
        p.add(mid, BorderLayout.CENTER);
        JButton back = Theme.button("Back", Theme.DIM);
        back.addActionListener(e -> cards.show(root, "welcome"));
        artNext = Theme.button("Next", Theme.PINK);
        artNext.addActionListener(e -> cards.show(root, "ai"));
        p.add(footer(back, artNext), BorderLayout.SOUTH);
        return p;
    }

    private void refreshArt() {
        for (int i = 0; i < artList.getComponentCount(); i++)
            ((JButton) artList.getComponent(i)).setText(html(PoseStore.LABELS[i] + "<br>" + describe(PoseStore.NAMES[i])));
        boolean ok = PoseStore.hasArt();
        artNext.setEnabled(ok);
        if (!ok) { artNote.setForeground(Theme.YELLOW); artNote.setText("> add at least a 'Hanging out' image to continue"); }
    }

    private static String describe(String pose) {
        int n = PoseStore.frameCount(pose);
        return n == 0 ? "not set" : n + (n == 1 ? " image" : " frames");
    }

    // ---------- 3. AI (optional) ----------
    private JPanel ai() {
        Theme.GridPanel p = page("CONNECT AN AI", "// optional. paste a key and I'll work out which one it is");
        keyField.setFont(Theme.MONO);
        keyField.setBackground(Theme.PANEL);
        keyField.setForeground(Theme.YELLOW);
        keyField.setCaretColor(Theme.PINK);
        keyField.setBorder(Theme.neon(Theme.CYAN));
        keyField.addActionListener(e -> connect());

        JPanel links = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        links.setOpaque(false);
        for (Provider pr : new Provider[]{Provider.CLAUDE, Provider.CHATGPT, Provider.COPILOT}) {
            JButton b = Theme.button("Get " + pr.vendor + " key", Theme.CYAN);
            b.addActionListener(e -> {
                try { Desktop.getDesktop().browse(URI.create(pr.helpUrl)); }
                catch (Exception ex) { status.setText("Open manually: " + pr.helpUrl); }
            });
            links.add(b);
        }
        JButton ollama = Theme.button("Use Ollama (local, free)", Theme.YELLOW);
        ollama.addActionListener(e -> link(Provider.OLLAMA, ""));

        JPanel mid = new JPanel(new GridLayout(6, 1, 0, 8));
        mid.setOpaque(false);
        mid.add(Theme.label("PASTE YOUR API KEY  (Claude, ChatGPT or GitHub)", Theme.CYAN, Theme.MONO_BOLD));
        mid.add(keyField);
        mid.add(status);
        mid.add(links);
        JPanel op = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        op.setOpaque(false);
        op.add(ollama);
        mid.add(op);
        mid.add(Theme.label("<html>Keys are saved in a plain file on this computer (see README).</html>", Theme.DIM, Theme.MONO.deriveFont(11f)));
        p.add(mid, BorderLayout.CENTER);

        JButton back = Theme.button("Back", Theme.DIM);
        back.addActionListener(e -> { refreshArt(); cards.show(root, "art"); });
        JButton skip = Theme.button("Skip (no AI)", Theme.DIM);
        skip.addActionListener(e -> {
            try {
                cfg.basicOnly = true;
                cfg.provider = null;
                cfg.credential = null;
                cfg.save();
            } catch (IOException ex) { doneText.setText("Save failed: " + ex.getMessage()); }
            refreshDone();
            cards.show(root, "done");
        });
        connectBtn = Theme.button("Connect", Theme.PINK);
        connectBtn.addActionListener(e -> connect());
        p.add(footer(back, skip, connectBtn), BorderLayout.SOUTH);
        return p;
    }

    private void connect() {
        String cred = new String(keyField.getPassword()).trim();
        if (cred.isEmpty()) {
            status.setForeground(Theme.PINK);
            status.setText("> paste a key first (or use Ollama / Skip)");
            return;
        }
        Provider pr = Provider.detect(cred);
        if (pr == null) {
            status.setForeground(Theme.PINK);
            status.setText("> I don't recognise that key. Expected sk-ant-..., sk-..., or github_pat_...");
            return;
        }
        link(pr, cred);
    }

    private void link(Provider pr, String cred) {
        connectBtn.setEnabled(false);
        status.setForeground(Theme.YELLOW);
        status.setText("> JACKING IN to " + pr.label + "...");
        new SwingWorker<ConnectionTester.Result, Void>() {
            @Override protected ConnectionTester.Result doInBackground() { return ConnectionTester.test(pr, cred); }
            @Override protected void done() {
                connectBtn.setEnabled(true);
                try {
                    ConnectionTester.Result r = get();
                    if (!r.ok()) { status.setForeground(Theme.PINK); status.setText("> " + r.message()); return; }
                    cfg.basicOnly = false;
                    cfg.provider = pr;
                    cfg.credential = cred;
                    cfg.save();
                    refreshDone();
                    cards.show(root, "done");
                } catch (IOException ex) {
                    status.setForeground(Theme.PINK);
                    status.setText("> SAVE FAILED: " + ex.getMessage());
                } catch (Exception ex) {
                    status.setForeground(Theme.PINK);
                    status.setText("> ERROR: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // ---------- 4. done ----------
    private void refreshDone() {
        doneText.setText("<html>CAPRI ONLINE<br><br>"
                + (cfg.hasAi() ? "Linked to " + cfg.provider.label + ". Anything that isn't a built-in command goes to the AI."
                : "No AI connected. She still runs 30+ built-in commands.<br>Type <b>help</b> in her console to see them.")
                + "<br><br>Right-click her any time to change art or the AI.</html>");
    }

    private JPanel done() {
        Theme.GridPanel p = page("YOU'RE IN", "// setup complete");
        refreshDone();
        p.add(doneText, BorderLayout.CENTER);
        JButton close = Theme.button("Launch Capri", Theme.PINK);
        close.addActionListener(e -> { dispose(); new Mascot(cfg).setVisible(true); });
        JButton redo = Theme.button("Change AI", Theme.CYAN);
        redo.addActionListener(e -> cards.show(root, "ai"));
        JButton look = Theme.button("Change art", Theme.YELLOW);
        look.addActionListener(e -> { refreshArt(); cards.show(root, "art"); });
        p.add(footer(look, redo, close), BorderLayout.SOUTH);
        return p;
    }
}
