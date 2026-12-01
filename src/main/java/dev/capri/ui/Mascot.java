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
    private Runnable resetAction = () -> { };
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
    private final java.util.Map<String, int[]> timings = new java.util.HashMap<>();
    private int lastSig = Integer.MIN_VALUE;
    private volatile long happyUntil;

    public Mascot(Config cfg) {
        this.cfg = cfg;
        dev.capri.core.Brain.init(cfg);
        dev.capri.core.Commands.notifier = m -> SwingUtilities.invokeLater(() -> say(m));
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
        resetAction = () -> {
            Rectangle r = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            setLocation(r.x + r.width - W - 16, r.y + r.height - H);
            perching = false; music = false; dragging = false;
            bubble = ""; shown = 0;
            lastActive = System.currentTimeMillis();
            happyUntil = 0; glitchUntil = 0;
            loadArt();
            getContentPane().repaint();
        };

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
                    // One scale for the whole animation (its biggest frame), so frames of different sizes don't
                    // resize; leave room for the 70px the sprite area is shifted down by, so her feet aren't cut off.
                    int refW = Math.max(refSize[0], img.getWidth()), refH = Math.max(refSize[1], img.getHeight());
                    double sc = Math.min((double) w / refW, (double) (h - 70) / refH);
                    int dw = (int) (img.getWidth() * sc), dh = (int) (img.getHeight() * sc);
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    int bobY = dragging ? 0 : (int) (Math.sin(t) * 3);
                    g2.drawImage(img, (w - dw) / 2, h - 70 - dh + bobY, dw, dh, null);
                } else drawHint(g2, w, h);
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

        JPopupMenu menu = NeonMenu.popup();
        JMenu art = NeonMenu.submenu("Capri art");
        for (int i = 0; i < POSE_NAMES.length; i++) {
            final String pose = POSE_NAMES[i];
            art.add(NeonMenu.item("Set " + POSE_LABELS[i] + "...", () -> choosePose(pose, POSE_LABELS[java.util.Arrays.asList(POSE_NAMES).indexOf(pose)])));
        }
        art.add(NeonMenu.separator());
        art.add(NeonMenu.item("Remove all my art", this::resetArt));
        JCheckBoxMenuItem[] perchItem = new JCheckBoxMenuItem[1], musicItem = new JCheckBoxMenuItem[1], mute = new JCheckBoxMenuItem[1];
        perchItem[0] = NeonMenu.check("Perch on a window", () -> { perching = perchItem[0].isSelected(); lastActive = System.currentTimeMillis(); });
        musicItem[0] = NeonMenu.check("Listening to music", () -> { music = musicItem[0].isSelected(); lastActive = System.currentTimeMillis(); });
        mute[0] = NeonMenu.check("Mute blips", () -> dev.capri.voice.Blip.setMuted(mute[0].isSelected()));
        menu.add(NeonMenu.item("Open console", this::openConsole));
        menu.add(NeonMenu.item("Reset Capri", () -> resetAction.run()));
        menu.add(art);
        menu.add(perchItem[0]);
        menu.add(musicItem[0]);
        menu.add(mute[0]);
        menu.add(NeonMenu.item(cfg.hasAi() ? "Change AI / settings..." : "Connect an AI...", () -> { dispose(); new SetupWizard(cfg, false).setVisible(true); }));
        menu.add(NeonMenu.separator());
        menu.add(NeonMenu.item("Quit Capri", () -> System.exit(0)));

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
            int sig = (int) (Math.sin(t) * 3) * 1000 + peekFrameKey(now) + (shown << 8) + (dragging ? 1 : 0) + (int) (talkPhase * 31);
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
        var broken = PoseStore.brokenPoses(loaded);
        if (!broken.isEmpty()) say("Some art looks glitchy (" + String.join(", ", broken)
                + ") because it was saved by an older version. Re-add those poses from right-click > Capri art.");
        timings.clear();
        for (String n : PoseStore.NAMES) timings.put(n, PoseStore.timing(n));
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
    private volatile int curFrameKey;
    private volatile int[] refSize = {1, 1};

    /** Cheap signature of which animation frame is current, so we repaint exactly when it changes. */
    private int peekFrameKey(long now) {
        String pose = dragging ? "drag" : now < happyUntil ? "happy" : shown < bubble.length() ? "talk"
                : music ? "music" : perching ? "perch" : now - lastActive > 90000 ? "sleep" : now < glitchUntil ? "glitch" : "idle";
        if (!poses.containsKey(pose)) pose = "idle";
        var f = poses.get(pose);
        return f == null ? 0 : pose.hashCode() * 131 + frameIndex(pose, f.size(), now);
    }

    /** Picks the frame for the current time, using each frame's own duration when known (else ~6 fps). */
    private int frameIndex(String pose, int n, long now) {
        int[] ms = timings.get(pose);
        if (ms == null || ms.length != n) return (int) ((now / 160) % n);
        long total = 0;
        for (int v : ms) total += v;
        long t = now % Math.max(1, total);
        for (int i = 0; i < n; i++) { if (t < ms[i]) return i; t -= ms[i]; }
        return n - 1;
    }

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
        if (!poses.containsKey(pose)) pose = "idle";
        var frames = poses.get(pose);
        if (frames == null || frames.isEmpty()) return null;
        int idx = frameIndex(pose, frames.size(), now);
        curFrameKey = pose.hashCode() * 131 + idx;
        int mw = 0, mh = 0;
        for (var f : frames) { mw = Math.max(mw, f.getWidth()); mh = Math.max(mh, f.getHeight()); }
        refSize = new int[]{mw, mh};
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
        say("Art removed. Add some new images from the Capri art menu!");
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

    /** Capri ships with no artwork: until the user adds some, show a hint. */
    static void drawHint(Graphics2D g, int w, int h) {
        g.setFont(Theme.MONO_BOLD.deriveFont(13f));
        g.setColor(Theme.PINK);
        String[] l = {"No art yet!", "Right-click me >", "Capri art"};
        for (int i = 0; i < l.length; i++) g.drawString(l[i], 20, h - 90 + i * 18);
    }

    public static void main(String[] a) { }
}
