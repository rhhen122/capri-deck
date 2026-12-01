package dev.capri.ui;

import dev.capri.core.Config;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;

/**
 * Capri, posing in the corner of the screen: a transparent, always-on-top, draggable
 * window with an original vector-drawn character (idle bob + blinking visor glow).
 * Click her to open the console; right-click for the menu.
 */
public final class Mascot extends JWindow {
    private static final int W = 260, H = 450;
    private final Config cfg;
    private DeckWindow console;
    private double t;
    private volatile String bubble = "";
    private volatile long bubbleUntil;
    private volatile boolean muted, listening;
    private java.awt.image.BufferedImage custom;

    public Mascot(Config cfg) {
        this.cfg = cfg;
        setAlwaysOnTop(true);
        setBackground(new Color(0, 0, 0, 0));
        setSize(W, H);
        Rectangle b = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setLocation(b.x + b.width - W - 16, b.y + b.height - H);

        loadArt();

        JPanel canvas = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                paintBubble(g2, getWidth());
                g2.translate(0, 70);
                if (custom != null) {
                    double sc = Math.min((double) getWidth() / custom.getWidth(), (double) getHeight() / custom.getHeight());
                    int dw = (int) (custom.getWidth() * sc), dh = (int) (custom.getHeight() * sc);
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g2.drawImage(custom, (getWidth() - dw) / 2, getHeight() - dh + (int) (Math.sin(t) * 3), dw, dh, null);
                } else draw(g2, getWidth(), getHeight(), t);
                g2.dispose();
            }
        };
        canvas.setOpaque(false);
        setContentPane(canvas);

        JPopupMenu menu = new JPopupMenu();
        JMenuItem open = new JMenuItem("Open console");
        open.addActionListener(e -> openConsole());
        JMenuItem art = new JMenuItem("Change Capri art...");
        art.addActionListener(e -> chooseArt());
        JMenuItem resetArt = new JMenuItem("Reset to default art");
        resetArt.addActionListener(e -> resetArt());
        JMenu voiceMenu = new JMenu("Choose voice");
        voiceMenu.addMenuListener(new javax.swing.event.MenuListener() {
            @Override public void menuSelected(javax.swing.event.MenuEvent e) {
                voiceMenu.removeAll();
                String cur = dev.capri.voice.Speaker.voice();
                for (String v : dev.capri.voice.Speaker.listVoices()) {
                    JRadioButtonMenuItem it = new JRadioButtonMenuItem(v, v.equals(cur));
                    it.addActionListener(ev -> {
                        dev.capri.voice.Speaker.setVoice(v);
                        say("Hi, this is how I sound now.");
                    });
                    voiceMenu.add(it);
                }
                if (voiceMenu.getItemCount() == 0) voiceMenu.add(new JMenuItem("(no voices found)"));
            }
            @Override public void menuDeselected(javax.swing.event.MenuEvent e) { }
            @Override public void menuCanceled(javax.swing.event.MenuEvent e) { }
        });
        JCheckBoxMenuItem mute = new JCheckBoxMenuItem("Mute voice");
        mute.addActionListener(e -> { muted = mute.isSelected(); if (muted) dev.capri.voice.Speaker.stop(); });
        JMenuItem quit = new JMenuItem("Quit Capri");
        quit.addActionListener(e -> System.exit(0));
        menu.add(open);
        menu.add(art);
        menu.add(resetArt);
        menu.add(voiceMenu);
        menu.add(mute);
        menu.add(quit);

        MouseAdapter m = new MouseAdapter() {
            Point start; boolean dragged;
            @Override public void mousePressed(MouseEvent e) {
                if (e.isPopupTrigger()) { menu.show(canvas, e.getX(), e.getY()); return; }
                start = e.getPoint(); dragged = false;
            }
            @Override public void mouseDragged(MouseEvent e) {
                if (start == null) return;
                dragged = true;
                Point l = getLocation();
                setLocation(l.x + e.getX() - start.x, l.y + e.getY() - start.y);
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (e.isPopupTrigger()) menu.show(canvas, e.getX(), e.getY());
                else if (!dragged && SwingUtilities.isLeftMouseButton(e)) openConsole();
            }
        };
        canvas.addMouseListener(m);
        canvas.addMouseMotionListener(m);
        canvas.setToolTipText("Click: console  |  Right-click: menu  |  Drag: move");

        SwingUtilities.invokeLater(() -> say(cfg.hasAi()
                ? "Hey! Capri online, linked to " + cfg.provider.label + ". Click me to talk, or say Hey Capri."
                : "Hey! Capri online. Click me to talk, or say Hey Capri."));
        startListening();

        new Timer(40, e -> { t += 0.04; canvas.repaint(); }).start();
    }

    private void openConsole() {
        if (console == null || !console.isDisplayable()) {
            console = new DeckWindow(cfg, this::say);
            console.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        }
        console.setVisible(true);
        console.toFront();
    }

    private static java.nio.file.Path artPath() { return Config.dir().resolve("capri.png"); }

    private void loadArt() {
        custom = null;
        try {
            if (java.nio.file.Files.isRegularFile(artPath())) custom = javax.imageio.ImageIO.read(artPath().toFile());
        } catch (Exception ignored) { }
    }

    /** Let the user upload their own Capri image (PNG/JPG/GIF); it is copied into the Capri config folder. */
    private void chooseArt() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Choose your Capri art (transparent PNG works best)");
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Images (png, jpg, gif)", "png", "jpg", "jpeg", "gif"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(fc.getSelectedFile());
            if (img == null) { say("I couldn't read that image."); return; }
            java.nio.file.Files.createDirectories(Config.dir());
            javax.imageio.ImageIO.write(img, "png", artPath().toFile());
            loadArt();
            say("Ooh, new look! I love it.");
        } catch (Exception ex) {
            say("Couldn't load that image.");
        }
    }

    private void resetArt() {
        try { java.nio.file.Files.deleteIfExists(artPath()); } catch (Exception ignored) { }
        loadArt();
        say("Back to my original look.");
    }

    private void startListening() {
        if (listening) return;
        listening = true;
        dev.capri.voice.VoiceListener.onCommand = (cmd, reply) -> SwingUtilities.invokeLater(() -> say(reply));
        dev.capri.voice.VoiceListener.startBackground();
    }

    /** Show a speech bubble and speak it aloud. */
    public void say(String text) {
        String t = text.replaceFirst("^>\\s*", "").trim();
        if (t.isEmpty()) return;
        String first = t.contains("\n") ? "Check the console for that one." : t;
        bubble = first;
        bubbleUntil = System.currentTimeMillis() + 3000 + first.length() * 60L;
        if (!muted) dev.capri.voice.Speaker.say(first);
    }

    private void paintBubble(Graphics2D g, int w) {
        if (System.currentTimeMillis() > bubbleUntil || bubble.isEmpty()) return;
        g.setFont(Theme.MONO.deriveFont(12f));
        FontMetrics fm = g.getFontMetrics();
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : bubble.split(" ")) {
            if (fm.stringWidth(cur + word) > w - 40 && cur.length() > 0) { lines.add(cur.toString().trim()); cur.setLength(0); }
            cur.append(word).append(' ');
        }
        lines.add(cur.toString().trim());
        if (lines.size() > 4) { lines = new java.util.ArrayList<>(lines.subList(0, 4)); lines.set(3, lines.get(3) + "..."); }
        int bh = lines.size() * fm.getHeight() + 16;
        int by = Math.max(2, 64 - bh);
        Shape box = new RoundRectangle2D.Double(8, by, w - 16, bh, 14, 14);
        g.setColor(new Color(10, 6, 20, 235)); g.fill(box);
        g.setColor(Theme.PINK); g.setStroke(new BasicStroke(1.5f)); g.draw(box);
        g.setColor(Theme.CYAN);
        int y = by + 8 + fm.getAscent();
        for (String l : lines) { g.drawString(l, 16, y); y += fm.getHeight(); }
    }

    /** Original stylised character: neon bob, visor, cropped jacket, hand-on-hip pose. */
    static void draw(Graphics2D g, int w, int h, double t) {
        double bob = Math.sin(t) * 3;
        g.translate(w / 2.0, 0);
        g.translate(0, bob);

        Color skin = new Color(0xF2C2A8), jacket = new Color(0x1B1033), pink = Theme.PINK, cyan = Theme.CYAN;
        double glow = 0.6 + 0.4 * Math.sin(t * 2);

        // soft neon aura
        for (int i = 6; i >= 1; i--) {
            g.setColor(new Color(255, 42, 109, 6));
            g.fill(new Ellipse2D.Double(-95 - i * 5, 40 - i * 5, 190 + i * 10, 330 + i * 10));
        }
        // legs
        g.setColor(new Color(0x0E0820));
        g.fill(new RoundRectangle2D.Double(-34, 235, 28, 120, 14, 14));
        g.fill(new RoundRectangle2D.Double(8, 235, 28, 120, 14, 14));
        g.setColor(cyan);
        g.setStroke(new BasicStroke(2f));
        g.draw(new Line2D.Double(-20, 245, -20, 340));
        g.draw(new Line2D.Double(22, 245, 22, 340));
        // boots
        g.setColor(pink);
        g.fill(new RoundRectangle2D.Double(-40, 345, 40, 18, 10, 10));
        g.fill(new RoundRectangle2D.Double(4, 345, 40, 18, 10, 10));
        // torso (jacket)
        Path2D torso = new Path2D.Double();
        torso.moveTo(-48, 120); torso.lineTo(48, 120); torso.lineTo(40, 245); torso.lineTo(-40, 245); torso.closePath();
        g.setColor(jacket); g.fill(torso);
        g.setColor(pink); g.setStroke(new BasicStroke(2.5f)); g.draw(torso);
        g.setColor(cyan);
        g.draw(new Line2D.Double(0, 125, 0, 242));
        // crop-top midriff
        g.setColor(skin);
        g.fill(new Rectangle2D.Double(-30, 200, 60, 22));
        // back arm (relaxed)
        g.setColor(jacket);
        g.fill(new RoundRectangle2D.Double(-70, 122, 26, 100, 20, 20));
        g.setColor(skin); g.fill(new Ellipse2D.Double(-68, 215, 22, 22));
        // front arm: hand on hip
        Path2D arm = new Path2D.Double();
        arm.moveTo(44, 124); arm.lineTo(70, 150); arm.lineTo(52, 205); arm.lineTo(36, 190); arm.closePath();
        g.setColor(jacket); g.fill(arm);
        g.setColor(pink); g.draw(arm);
        g.setColor(skin); g.fill(new Ellipse2D.Double(32, 188, 22, 22));
        // collar
        g.setColor(pink);
        g.fill(new Rectangle2D.Double(-30, 112, 60, 10));
        // neck + head
        g.setColor(skin);
        g.fill(new Rectangle2D.Double(-9, 96, 18, 20));
        // back hair
        g.setColor(new Color(0x2A0F4F));
        g.fill(new RoundRectangle2D.Double(-46, 24, 92, 100, 60, 60));
        g.setColor(skin);
        g.fill(new Ellipse2D.Double(-34, 32, 68, 78));
        // bob fringe (two-tone)
        Path2D fringe = new Path2D.Double();
        fringe.moveTo(-42, 70); fringe.curveTo(-44, 20, 44, 20, 42, 70);
        fringe.lineTo(30, 52); fringe.lineTo(12, 64); fringe.lineTo(-8, 50); fringe.lineTo(-28, 62); fringe.closePath();
        g.setColor(pink); g.fill(fringe);
        g.setColor(cyan);
        g.fill(new RoundRectangle2D.Double(-46, 55, 12, 62, 10, 10));   // cyan side lock
        g.setColor(pink);
        g.fill(new RoundRectangle2D.Double(34, 55, 12, 56, 10, 10));
        // visor
        g.setColor(new Color(10, 6, 20));
        g.fill(new RoundRectangle2D.Double(-34, 66, 68, 18, 14, 14));
        g.setColor(new Color(5, 217, 232, (int) (150 + 100 * glow)));
        g.fill(new RoundRectangle2D.Double(-30, 69, 60, 12, 10, 10));
        g.setColor(Color.WHITE);
        g.fill(new Rectangle2D.Double(-22, 72, 16, 2));
        // smile
        g.setColor(new Color(0xC2185B));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(-9, 90, 18, 10, 200, 140, Arc2D.OPEN));
        // earring / neon accent
        g.setColor(Theme.YELLOW);
        g.fill(new Ellipse2D.Double(-40, 88, 6, 6));
    }

    public static void main(String[] a) { }
}
