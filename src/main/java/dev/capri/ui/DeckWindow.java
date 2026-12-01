package dev.capri.ui;

import dev.capri.core.Brain;
import dev.capri.core.Config;

import javax.swing.*;
import java.awt.*;

/** Main Capri window: a neon console that runs basic commands. */
public final class DeckWindow extends JFrame {
    public DeckWindow(Config cfg) { this(cfg, null); }

    public DeckWindow(Config cfg, java.util.function.Consumer<String> onReply) {
        setUndecorated(true);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(760, 520);
        setLocationRelativeTo(null);
        setTitle("Capri Deck");

        JTextArea out = new JTextArea();
        out.setEditable(false);
        out.setLineWrap(true);
        out.setWrapStyleWord(true);
        out.setBackground(Theme.PANEL);
        out.setForeground(Theme.CYAN);
        out.setFont(Theme.MONO);
        out.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        out.setText("CAPRI ONLINE // " + (cfg.hasAi() ? "linked to " + cfg.provider.label
                : "basic mode (no AI)") + "\nType 'help' for commands" + (cfg.hasAi() ? ", or just talk to me." : ".") + "\n\n");

        JTextField in = new JTextField();
        in.setBackground(Theme.BG);
        in.setForeground(Theme.YELLOW);
        in.setCaretColor(Theme.PINK);
        in.setFont(Theme.MONO);
        in.setBorder(Theme.neon(Theme.PINK));
        in.addActionListener(e -> {
            String line = in.getText().trim();
            in.setText("");
            if (line.isEmpty()) return;
            if (line.equalsIgnoreCase("quit") || line.equalsIgnoreCase("exit")) { dispose(); return; }
            out.append("capri> " + line + "\n");
            in.setEnabled(false);
            new SwingWorker<String, Void>() {
                @Override protected String doInBackground() { return Brain.reply(line); }
                @Override protected void done() {
                    String res;
                    try { res = get(); } catch (Exception ex) { res = "> error: " + ex.getMessage(); }
                    if (onReply != null && !res.isEmpty()) onReply.accept(res);
                    if (!res.isEmpty()) out.append(res + "\n");
                    out.setCaretPosition(out.getDocument().getLength());
                    in.setEnabled(true);
                    in.requestFocusInWindow();
                }
            }.execute();
        });

        JScrollPane sp = new JScrollPane(out);
        sp.setBorder(Theme.neon(Theme.CYAN));
        sp.getViewport().setBackground(Theme.PANEL);

        Theme.GridPanel body = new Theme.GridPanel(new BorderLayout(0, 10));
        body.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        body.add(sp, BorderLayout.CENTER);
        body.add(in, BorderLayout.SOUTH);

        JPanel frame = new JPanel(new BorderLayout());
        frame.setBorder(BorderFactory.createLineBorder(Theme.PINK, 1));
        frame.add(new TopBar(this, "CAPRI DECK  //  CONSOLE"), BorderLayout.NORTH);
        frame.add(body, BorderLayout.CENTER);
        setContentPane(frame);
        SwingUtilities.invokeLater(in::requestFocusInWindow);
    }
}
