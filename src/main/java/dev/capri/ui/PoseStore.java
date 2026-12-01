package dev.capri.ui;

import dev.capri.core.Config;

import javax.swing.*;
import java.awt.Component;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Stores user-supplied Capri pose images (several frames per pose = animation). */
public final class PoseStore {
    public static final String[] NAMES = {"idle", "talk", "drag", "glitch", "sleep", "perch", "music", "happy"};
    public static final String[] LABELS = {"Hanging out", "Talking", "Getting tossed", "Glitching", "Napping", "Perching on your window", "Listening to your music", "Happy (when clicked)"};

    public static Path dir() { return Config.dir().resolve("poses"); }

    public static Map<String, List<BufferedImage>> load() {
        Map<String, List<BufferedImage>> poses = new HashMap<>();
        for (String pose : NAMES) {
            List<BufferedImage> frames = new ArrayList<>();
            for (int n = 1; n < 100; n++) {
                Path f = dir().resolve(pose + "_" + n + ".png");
                if (!Files.isRegularFile(f)) break;
                try { BufferedImage im = javax.imageio.ImageIO.read(f.toFile()); if (im != null) frames.add(im); }
                catch (Exception ignored) { }
            }
            if (!frames.isEmpty()) poses.put(pose, frames);
        }
        return poses;
    }

    public static int frameCount(String pose) {
        int n = 0;
        while (n < 99 && Files.isRegularFile(dir().resolve(pose + "_" + (n + 1) + ".png"))) n++;
        return n;
    }

    /** Asks the user for one or more images and saves them as the pose's frames. Returns frames saved (-1 = cancelled). */
    public static int choose(Component parent, String pose) {
        String label = LABELS[Arrays.asList(NAMES).indexOf(pose)];
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Choose image(s) for: " + label + " (select several for an animation)");
        fc.setMultiSelectionEnabled(true);
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Images (png, jpg, gif, webp)", "png", "jpg", "jpeg", "gif", "webp"));
        if (fc.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) return -1;
        File[] files = fc.getSelectedFiles();
        Arrays.sort(files);
        try {
            Files.createDirectories(dir());
            List<BufferedImage> imgs = new ArrayList<>();
            List<Integer> times = new ArrayList<>();
            for (File f : files) {
                Anim an = readAnim(f, 99 - imgs.size());
                imgs.addAll(an.frames());
                times.addAll(an.ms());
            }
            if (imgs.isEmpty()) return 0;
            // A single very wide image is probably a sprite sheet: offer to cut it into equal frames.
            if (imgs.size() == 1 && imgs.get(0).getWidth() >= imgs.get(0).getHeight() * 2) {
                BufferedImage sheet = imgs.get(0);
                String in = JOptionPane.showInputDialog(parent,
                        "This looks like a sprite sheet (" + sheet.getWidth() + "x" + sheet.getHeight() + ").\n"
                        + "How many frames are in it? (1 = use as a single image)", "Split sprite sheet", JOptionPane.QUESTION_MESSAGE);
                if (in == null) return -1;
                int frames;
                try { frames = Integer.parseInt(in.trim()); } catch (NumberFormatException e) { frames = 1; }
                if (frames > 1 && frames <= 99) {
                    imgs.clear();
                    times.clear();
                    int fw = sheet.getWidth() / frames;
                    for (int i = 0; i < frames; i++) { imgs.add(sheet.getSubimage(i * fw, 0, fw, sheet.getHeight())); times.add(160); }
                }
            }
            for (int n = 1; n < 100; n++) Files.deleteIfExists(dir().resolve(pose + "_" + n + ".png"));
            for (int i = 0; i < imgs.size(); i++)
                javax.imageio.ImageIO.write(imgs.get(i), "png", dir().resolve(pose + "_" + (i + 1) + ".png").toFile());
            Path ms = dir().resolve(pose + ".ms");
            if (times.stream().allMatch(x -> x == 160) || times.size() != imgs.size()) Files.deleteIfExists(ms);
            else Files.writeString(ms, times.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
            return imgs.size();
        } catch (Exception e) {
            return 0;
        }
    }

    /** Poses whose saved frames differ in size: they were imported by an old version as raw partial WebP frames. */
    public static List<String> brokenPoses(Map<String, List<BufferedImage>> loaded) {
        List<String> bad = new ArrayList<>();
        for (int i = 0; i < NAMES.length; i++) {
            List<BufferedImage> f = loaded.get(NAMES[i]);
            if (f == null || f.size() < 2) continue;
            for (BufferedImage b : f)
                if (b.getWidth() != f.get(0).getWidth() || b.getHeight() != f.get(0).getHeight()) { bad.add(LABELS[i]); break; }
        }
        return bad;
    }

    /** Frames plus per-frame durations in ms. */
    record Anim(List<BufferedImage> frames, List<Integer> ms) { }

    static List<BufferedImage> readAll(File f, int max) { return readAnim(f, max).frames(); }

    /**
     * Reads every frame of an image. Animated WebP stores most frames as small partial rectangles,
     * so those are composited onto the full canvas (honouring offsets, blend and dispose modes) and
     * keep their own frame timing. Other formats give a single frame.
     */
    static Anim readAnim(File f, int max) {
        List<BufferedImage> out = new ArrayList<>();
        List<Integer> ms = new ArrayList<>();
        try (javax.imageio.stream.ImageInputStream in = javax.imageio.ImageIO.createImageInputStream(f)) {
            java.util.Iterator<javax.imageio.ImageReader> it = javax.imageio.ImageIO.getImageReaders(in);
            if (!it.hasNext()) return new Anim(out, ms);
            javax.imageio.ImageReader r = it.next();
            try {
                r.setInput(in);
                if (!f.getName().toLowerCase().endsWith(".webp")) {
                    out.add(r.read(0)); ms.add(160);
                    return new Anim(out, ms);
                }
                int n = r.getNumImages(true);
                int[][] meta = webpFrames(f);          // {x, y, w, h, durationMs, flags} per ANMF chunk, [0] = {canvasW, canvasH}
                if (meta == null || meta.length - 1 != n) {   // still image, or layout we can't trust: use frames as-is
                    for (int i = 0; i < n && out.size() < max; i++) { out.add(r.read(i)); ms.add(160); }
                    return new Anim(out, ms);
                }
                int cw = meta[0][0], ch = meta[0][1];
                BufferedImage canvas = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_ARGB);
                for (int i = 0; i < n && out.size() < max; i++) {
                    int[] m = meta[i + 1];
                    BufferedImage fr = r.read(i);
                    java.awt.Graphics2D g = canvas.createGraphics();
                    boolean noBlend = (m[5] & 2) != 0, disposeBg = (m[5] & 1) != 0;
                    g.setComposite(noBlend ? java.awt.AlphaComposite.Src : java.awt.AlphaComposite.SrcOver);
                    g.drawImage(fr, m[0], m[1], null);
                    g.dispose();
                    BufferedImage snap = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_ARGB);
                    java.awt.Graphics2D sg = snap.createGraphics();
                    sg.drawImage(canvas, 0, 0, null);
                    sg.dispose();
                    out.add(snap);
                    ms.add(Math.max(40, m[4] <= 10 ? 100 : m[4]));
                    if (disposeBg) {
                        java.awt.Graphics2D cg = canvas.createGraphics();
                        cg.setComposite(java.awt.AlphaComposite.Clear);
                        cg.fillRect(m[0], m[1], m[2], m[3]);
                        cg.dispose();
                    }
                }
            } finally { r.dispose(); }
        } catch (Exception ignored) { }
        return new Anim(out, ms);
    }

    /** Parses a WebP's RIFF chunks. Returns null if it isn't an animated WebP. */
    private static int[][] webpFrames(File f) {
        try {
            byte[] d = Files.readAllBytes(f.toPath());
            if (d.length < 30 || d[0] != 'R' || d[8] != 'W') return null;
            int cw = 0, ch = 0;
            List<int[]> fr = new ArrayList<>();
            int pos = 12;
            while (pos + 8 <= d.length) {
                String id = new String(d, pos, 4, java.nio.charset.StandardCharsets.ISO_8859_1);
                int sz = le(d, pos + 4, 4);
                int body = pos + 8;
                if (id.equals("VP8X")) { cw = le(d, body + 4, 3) + 1; ch = le(d, body + 7, 3) + 1; }
                else if (id.equals("ANMF")) {
                    fr.add(new int[]{le(d, body, 3) * 2, le(d, body + 3, 3) * 2, le(d, body + 6, 3) + 1,
                            le(d, body + 9, 3) + 1, le(d, body + 12, 3), d[body + 15] & 0xff});
                }
                pos = body + sz + (sz & 1);
            }
            if (fr.isEmpty() || cw == 0) return null;
            int[][] res = new int[fr.size() + 1][];
            res[0] = new int[]{cw, ch};
            for (int i = 0; i < fr.size(); i++) res[i + 1] = fr.get(i);
            return res;
        } catch (Exception e) { return null; }
    }

    private static int le(byte[] d, int o, int n) {
        int v = 0;
        for (int i = n - 1; i >= 0; i--) v = (v << 8) | (d[o + i] & 0xff);
        return v;
    }

    /** Per-frame durations (ms) saved next to the frames; empty means "use the default speed". */
    public static int[] timing(String pose) {
        try {
            Path f = dir().resolve(pose + ".ms");
            if (!Files.isRegularFile(f)) return new int[0];
            return Arrays.stream(Files.readString(f).trim().split(",")).mapToInt(x -> Integer.parseInt(x.trim())).toArray();
        } catch (Exception e) { return new int[0]; }
    }

    /** True once the user has supplied at least an idle image (Capri has no built-in art). */
    public static boolean hasArt() {
        return frameCount("idle") > 0 || Files.isRegularFile(Config.dir().resolve("capri.png"));
    }

    public static void resetAll() {
        try {
            for (String pose : NAMES)
            {
                for (int n = 1; n < 100; n++) Files.deleteIfExists(dir().resolve(pose + "_" + n + ".png"));
                Files.deleteIfExists(dir().resolve(pose + ".ms"));
            }
            Files.deleteIfExists(Config.dir().resolve("capri.png"));
        } catch (Exception ignored) { }
    }

    private PoseStore() { }
}
