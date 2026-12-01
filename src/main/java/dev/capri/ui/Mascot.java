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
    private volatile boolean listening;
    private volatile int shown;            // characters revealed so far (typewriter)
    private volatile double talkPhase;
    /** Pose name -> animation frames. Poses: idle, talk, drag, happy. */
    private final java.util.Map<String, java.util.List<java.awt.image.BufferedImage>> poses = new java.util.HashMap<>();
    private static final String[] POSE_NAMES = PoseStore.NAMES;
    private static final String[] POSE_LABELS = PoseStore.LABELS;
    private volatile long lastActive = System.currentTimeMillis();
    private volatile long glitchUntil;
    private long nextGlitch = System.currentTimeMillis() + 30000;
    private volatile boolean perching, music;
    private volatile boolean dragging;
    private int lastSig = Integer.MIN_VALUE;
    private volatile long happyUntil;

    public Mascot(Config cfg) {
        this.cfg = cfg;
        setAlwaysOnTop(true);
        setBackground(new Color(0, 0, 0, 0));
        // macOS: a transparent window re-computes its drop shadow on every repaint, which flashes violently.
        getRootPane().putClientProperty("Window.shadow", Boolean.FALSE);
        getRootPane().putClientProperty("apple.awt.windowShadow", Boolean.FALSE);
        getRootPane().setOpaque(false);
        getLayeredPane().setOpaque(false);
        setSize(W, H);
        Rectangle b = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setLocation(b.x + b.width - W - 16, b.y + b.height - H);

        loadArt();

        JPanel canvas = new JPanel() {
            private java.awt.image.BufferedImage buf;
            @Override public boolean isOpaque() { return false; }
            @Override protected void paintComponent(Graphics g) {
                // Compose the whole frame off-screen, then push it to the window in ONE blit
                // (Src composite), so a half-drawn frame is never visible.
                int w = getWidth(), h = getHeight();
                if (w <= 0 || h <= 0) return;
                if (buf == null || buf.getWidth() != w || buf.getHeight() != h)
                    buf = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D g2 = buf.createGraphics();
                g2.setComposite(AlphaComposite.Clear);
                g2.fillRect(0, 0, w, h);
                g2.setComposite(AlphaComposite.SrcOver);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                paintBubble(g2, w);
                g2.translate(0, 70 - (shown < bubble.length() ? Math.abs(Math.sin(talkPhase * 0.9)) * 9 : 0));
                java.awt.image.BufferedImage img = currentFrame();
                if (img != null) {
                    double sc = Math.min((double) w / img.getWidth(), (double) h / img.getHeight());
                    int dw = (int) (img.getWidth() * sc), dh = (int) (img.getHeight() * sc);
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    int bobY = dragging ? 0 : (int) (Math.sin(t) * 3);
                    g2.drawImage(img, (w - dw) / 2, h - dh + bobY, dw, dh, null);
                } else draw(g2, w, h, t);
                g2.dispose();
                Graphics2D out = (Graphics2D) g.create();
                out.setComposite(AlphaComposite.Src);
                out.drawImage(buf, 0, 0, null);
                out.dispose();
            }
        };
        canvas.setOpaque(false);
        canvas.setBackground(new Color(0, 0, 0, 0));
        setContentPane(canvas);

        JPopupMenu menu = new JPopupMenu();
        JMenuItem open = new JMenuItem("Open console");
        open.addActionListener(e -> openConsole());
        JMenu art = new JMenu("Capri art");
        for (int i = 0; i < POSE_NAMES.length; i++) {
            final String pose = POSE_NAMES[i];
            JMenuItem it = new JMenuItem("Set " + POSE_LABELS[i] + " images...");
            it.addActionListener(e -> choosePose(pose, POSE_LABELS[java.util.Arrays.asList(POSE_NAMES).indexOf(pose)]));
            art.add(it);
        }
        art.addSeparator();
        JMenuItem resetArt = new JMenuItem("Reset all art to default");
        resetArt.addActionListener(e -> resetArt());
        art.add(resetArt);
        JCheckBoxMenuItem perchItem = new JCheckBoxMenuItem("Perch on a window (pose)");
        perchItem.addActionListener(e -> { perching = perchItem.isSelected(); lastActive = System.currentTimeMillis(); });
        JCheckBoxMenuItem musicItem = new JCheckBoxMenuItem("Listening to music (pose)");
        musicItem.addActionListener(e -> { music = musicItem.isSelected(); lastActive = System.currentTimeMillis(); });
        menu.add(perchItem);
        menu.add(musicItem);
        JCheckBoxMenuItem mute = new JCheckBoxMenuItem("Mute blips");
        mute.addActionListener(e -> dev.capri.voice.Blip.setMuted(mute.isSelected()));
        JMenuItem quit = new JMenuItem("Quit Capri");
        quit.addActionListener(e -> System.exit(0));
        menu.add(open);
        menu.add(art);
        menu.add(mute);
        menu.add(quit);

        MouseAdapter m = new MouseAdapter() {
            Point start; boolean dragged;
            @Override public void mousePressed(MouseEvent e) {
                if (e.isPopupTrigger()) { menu.show(canvas, e.getX(), e.getY()); return; }
                start = e.getPoint(); dragged = false; lastActive = System.currentTimeMillis();
            }
            @Override public void mouseDragged(MouseEvent e) {
                if (start == null) return;
                dragged = true;
                dragging = true;
                Point l = getLocation();
                setLocation(l.x + e.getX() - start.x, l.y + e.getY() - start.y);
            }
            @Override public void mouseReleased(MouseEvent e) {
                dragging = false;
                if (e.isPopupTrigger()) menu.show(canvas, e.getX(), e.getY());
                else if (!dragged && SwingUtilities.isLeftMouseButton(e)) { happyUntil = System.currentTimeMillis() + 1500; openConsole(); }
            }
        };
        canvas.addMouseListener(m);
        canvas.addMouseMotionListener(m);
        canvas.setToolTipText("Click: console  |  Right-click: menu  |  Drag: move");

        SwingUtilities.invokeLater(() -> say(cfg.hasAi()
                ? "Hey! Capri online, linked to " + cfg.provider.label + ". Click me to talk, or say Hey Capri."
                : "Hey! Capri online. Click me to talk, or say Hey Capri."));
        startListening();

        new Timer(40, e -> {
            t += 0.04;
            long now = System.currentTimeMillis();
            if (now > nextGlitch) { glitchUntil = now + 1400; nextGlitch = now + 25000 + (long) (Math.random() * 35000); }
            String bt = bubble;
            if (shown < bt.length()) {
                shown++;
                char c = bt.charAt(shown - 1);
                if (shown % 2 == 1) dev.capri.voice.Blip.play(c);
                talkPhase += 1;
                if (shown >= bt.length()) bubbleUntil = System.currentTimeMillis() + 2500 + bt.length() * 40L;
            }
            int sig = (int) (Math.sin(t) * 3) * 1000 + (int) ((now / 160) % 97) + (shown << 8) + (dragging ? 1 : 0) + (int) (talkPhase * 31);
            if (sig != lastSig || now < glitchUntil + 200) { lastSig = sig; canvas.repaint(); }
        }).start();
    }

    private void openConsole() {
        if (console == null || !console.isDisplayable()) {
            console = new DeckWindow(cfg, this::say);
            console.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        }
        console.setVisible(true);
        console.toFront();
    }

    private void loadArt() {
        var loaded = PoseStore.load();
        poses.clear();
        poses.putAll(loaded);
        if (!poses.containsKey("idle")) {
            try {
                java.nio.file.Path legacy = Config.dir().resolve("capri.png");
                if (java.nio.file.Files.isRegularFile(legacy)) {
                    var im = javax.imageio.ImageIO.read(legacy.toFile());
                    if (im != null) poses.put("idle", java.util.List.of(im));
                }
            } catch (Exception ignored) { }
        }
    }

    /** Current pose by state: drag > happy > talk > idle; missing poses fall back to idle, then the built-in drawing. */
    private java.awt.image.BufferedImage currentFrame() {
        long now = System.currentTimeMillis();
        boolean talking = shown < bubble.length();
        if (talking) lastActive = now;
        String pose = dragging ? "drag"
                : now < happyUntil ? "happy"
                : talking ? "talk"
                : music ? "music"
                : perching ? "perch"
                : now - lastActive > 90000 ? "sleep"
                : now < glitchUntil ? "glitch" : "idle";
        var frames = poses.get(pose);
        if (frames == null) frames = poses.get("idle");
        if (frames == null || frames.isEmpty()) return null;
        int idx = (int) ((System.currentTimeMillis() / 160) % frames.size());   // ~6 fps flipbook
        return frames.get(idx);
    }

    private void choosePose(String pose, String label) {
        int n = PoseStore.choose(this, pose);
        if (n < 0) return;
        loadArt();
        if (n == 0) say("I couldn't read those images.");
        else say(n == 1 ? "Ooh, new look for " + label.toLowerCase() + "!" : n + " frames loaded. Watch me move!");
    }

    private void resetArt() {
        PoseStore.resetAll();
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
        shown = 0;
        bubbleUntil = Long.MAX_VALUE; // set when typing finishes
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
        int left = shown;
        for (String l : lines) {
            if (left <= 0) break;
            g.drawString(l.length() <= left ? l : l.substring(0, left), 16, y);
            left -= l.length() + 1;
            y += fm.getHeight();
        }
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
