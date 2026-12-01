package dev.capri.ui;

import dev.capri.core.Config;
import dev.capri.core.ConnectionTester;
import dev.capri.core.Provider;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.net.URI;

/** 3-step setup: boot -> pick AI -> authenticate -> done. */
public final class SetupWizard extends JFrame {
    private final Config cfg;
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private Provider selected;
    private final JPasswordField keyField = new JPasswordField();
    private final JLabel status = Theme.label(" ", Theme.DIM, Theme.MONO);
    private final JLabel keyTitle = Theme.label("", Theme.CYAN, Theme.MONO_BOLD);
    private final JLabel doneText = Theme.label("", Theme.OK, Theme.MONO_BOLD);
    private JButton connectBtn;

    public SetupWizard(Config cfg) { this(cfg, false); }

    public SetupWizard(Config cfg, boolean alreadyConfigured) {
        super("CAPRI DECK // SETUP");
        this.cfg = cfg;
        setUndecorated(true);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(720, 540);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);

        root.setOpaque(false);
        root.add(welcome(), "welcome");
        root.add(pick(), "pick");
        root.add(auth(), "auth");
        root.add(art(), "art");
        root.add(done(), "done");
        JPanel frame = new JPanel(new BorderLayout());
        frame.setBackground(Theme.BG);
        frame.setBorder(BorderFactory.createLineBorder(Theme.PINK, 1));
        frame.add(new TopBar(this), BorderLayout.NORTH);
        frame.add(root, BorderLayout.CENTER);
        setContentPane(frame);

        if (alreadyConfigured) {
            doneText.setText("<html>CAPRI ONLINE<br><br>" + (cfg.hasAi() ? "Linked to " + cfg.provider.label
                    : "Basic commands only (no AI)") + ".<br>Run with --setup to reconfigure.</html>");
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

    private JPanel welcome() {
        Theme.GridPanel p = page("CAPRI_", "// personal AI companion  //  v0.9.0-beta");
        JLabel body = Theme.label("<html>Wake up, choomba.<br><br>"
                + "This setup jacks Capri into the AI of your choice:<br>"
                + "&nbsp;&nbsp;&gt; Claude (Anthropic)<br>"
                + "&nbsp;&nbsp;&gt; ChatGPT (OpenAI)<br>"
                + "&nbsp;&nbsp;&gt; GitHub Copilot</html>", Theme.YELLOW, Theme.MONO);
        p.add(body, BorderLayout.CENTER);
        JLabel note = Theme.label("<html>// built with AI assistance (see README)</html>", Theme.DIM, Theme.MONO.deriveFont(12f));
        JButton next = Theme.button("Initialize", Theme.PINK);
        next.addActionListener(e -> cards.show(root, "pick"));
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(note, BorderLayout.WEST);
        south.add(footer(next), BorderLayout.EAST);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    private JPanel pick() {
        Theme.GridPanel p = page("SELECT NEURAL LINK", "// choose your AI provider");
        JPanel list = new JPanel(new GridLayout(4, 1, 0, 12));
        list.setOpaque(false);
        Color[] colors = {Theme.PINK, Theme.CYAN, Theme.YELLOW};
        for (Provider pr : Provider.values()) {
            Color c = colors[pr.ordinal()];
            JButton b = Theme.button(pr.label + "  //  " + pr.vendor, c);
            b.addActionListener((ActionEvent e) -> {
                selected = pr;
                keyTitle.setText("ENTER " + pr.credentialHint.toUpperCase());
                keyField.setText("");
                status.setForeground(Theme.DIM);
                status.setText(" ");
                cards.show(root, "auth");
                keyField.requestFocusInWindow();
            });
            list.add(b);
        }
        JButton basic = Theme.button("Skip  //  basic commands only (no AI)", Theme.DIM);
        basic.addActionListener(e -> {
            try {
                cfg.basicOnly = true;
                cfg.save();
                doneText.setText("<html>BASIC MODE<br><br>No AI connected. Try:<br>java -jar capri-deck.jar --shell<br>"
                        + "(type 'help' for commands)</html>");
                cards.show(root, "done");
            } catch (IOException ex) { doneText.setText("Save failed: " + ex.getMessage()); cards.show(root, "done"); }
        });
        list.add(basic);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setBorder(BorderFactory.createEmptyBorder(16, 0, 16, 0));
        wrap.add(list, BorderLayout.CENTER);
        p.add(wrap, BorderLayout.CENTER);
        JButton back = Theme.button("Back", Theme.DIM);
        back.addActionListener(e -> cards.show(root, "welcome"));
        p.add(footer(back), BorderLayout.SOUTH);
        return p;
    }

    private JPanel auth() {
        Theme.GridPanel p = page("AUTHENTICATE", "// credentials stay on this machine");
        keyField.setFont(Theme.MONO);
        keyField.setBackground(Theme.PANEL);
        keyField.setForeground(Theme.YELLOW);
        keyField.setCaretColor(Theme.PINK);
        keyField.setBorder(Theme.neon(Theme.CYAN));

        JButton help = Theme.button("Get a key", Theme.CYAN);
        help.addActionListener(e -> {
            try { Desktop.getDesktop().browse(URI.create(selected.helpUrl)); }
            catch (Exception ex) { status.setText("Open manually: " + selected.helpUrl); }
        });

        JPanel mid = new JPanel(new GridLayout(4, 1, 0, 10));
        mid.setOpaque(false);
        mid.add(keyTitle);
        mid.add(keyField);
        mid.add(status);
        JPanel hp = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        hp.setOpaque(false);
        hp.add(help);
        mid.add(hp);
        p.add(mid, BorderLayout.CENTER);

        JButton back = Theme.button("Back", Theme.DIM);
        back.addActionListener(e -> cards.show(root, "pick"));
        connectBtn = Theme.button("Connect", Theme.PINK);
        connectBtn.addActionListener(e -> connect());
        keyField.addActionListener(e -> connect());
        p.add(footer(back, connectBtn), BorderLayout.SOUTH);
        return p;
    }

    private void connect() {
        String cred = new String(keyField.getPassword()).trim();
        if (cred.isEmpty()) {
            status.setForeground(Theme.PINK);
            status.setText("> NO CREDENTIAL ENTERED");
            return;
        }
        connectBtn.setEnabled(false);
        status.setForeground(Theme.YELLOW);
        status.setText("> JACKING IN...");
        final Provider pr = selected;
        new SwingWorker<ConnectionTester.Result, Void>() {
            @Override protected ConnectionTester.Result doInBackground() {
                return ConnectionTester.test(pr, cred);
            }
            @Override protected void done() {
                connectBtn.setEnabled(true);
                try {
                    ConnectionTester.Result r = get();
                    if (!r.ok()) {
                        status.setForeground(Theme.PINK);
                        status.setText("> " + r.message());
                        return;
                    }
                    cfg.basicOnly = false;
                    cfg.provider = pr;
                    cfg.credential = cred;
                    cfg.save();
                    doneText.setText("<html>" + r.message() + "<br><br>Config saved to<br>"
                            + Config.dir() + "</html>");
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

    private JPanel art() {
        Theme.GridPanel p = page("CAPRI LOOK", "// add your own images (several = animation)");
        JPanel list = new JPanel(new GridLayout(PoseStore.NAMES.length / 2, 2, 8, 8));
        list.setOpaque(false);
        Color[] cols = {Theme.PINK, Theme.CYAN, Theme.YELLOW, Theme.OK, Theme.CYAN, Theme.PINK, Theme.OK, Theme.YELLOW};
        JLabel note = Theme.label(" ", Theme.DIM, Theme.MONO.deriveFont(12f));
        for (int i = 0; i < PoseStore.NAMES.length; i++) {
            final String pose = PoseStore.NAMES[i];
            final String label = PoseStore.LABELS[i];
            JButton b = Theme.button("<html><center>" + label + "<br>" + describe(pose) + "</center></html>", cols[i]);
            b.addActionListener(e -> {
                int n = PoseStore.choose(this, pose);
                if (n < 0) return;
                b.setText("<html><center>" + label + "<br>" + describe(pose) + "</center></html>");
                note.setForeground(n == 0 ? Theme.PINK : Theme.OK);
                note.setText(n == 0 ? "> couldn't read those images" : "> saved " + n + " frame(s) for " + label);
            });
            list.add(b);
        }
        JPanel mid = new JPanel(new BorderLayout(0, 8));
        mid.setOpaque(false);
        mid.add(list, BorderLayout.CENTER);
        mid.add(note, BorderLayout.SOUTH);
        p.add(mid, BorderLayout.CENTER);
        JButton reset = Theme.button("Reset all", Theme.PINK);
        reset.addActionListener(e -> {
            PoseStore.resetAll();
            note.setForeground(Theme.OK);
            note.setText("> reset to the built-in Capri");
            for (int i = 0; i < list.getComponentCount(); i++)
                ((JButton) list.getComponent(i)).setText("<html><center>" + PoseStore.LABELS[i] + "<br>" + describe(PoseStore.NAMES[i]) + "</center></html>");
        });
        JButton back = Theme.button("Back", Theme.DIM);
        back.addActionListener(e -> cards.show(root, "done"));
        p.add(footer(reset, back), BorderLayout.SOUTH);
        return p;
    }

    private static String describe(String pose) {
        int n = PoseStore.frameCount(pose);
        return n == 0 ? "default" : n + (n == 1 ? " image" : " frames");
    }

    private JPanel done() {
        Theme.GridPanel p = page("LINK ACTIVE", "// setup complete");
        p.add(doneText, BorderLayout.CENTER);
        JButton close = Theme.button("Launch Capri", Theme.PINK);
        close.addActionListener(e -> { dispose(); new Mascot(cfg).setVisible(true); });
        JButton redo = Theme.button("Reconfigure", Theme.CYAN);
        redo.addActionListener(e -> cards.show(root, "pick"));
        JButton look = Theme.button("Customize art", Theme.YELLOW);
        look.addActionListener(e -> cards.show(root, "art"));
        p.add(footer(look, redo, close), BorderLayout.SOUTH);
        return p;
    }
}
