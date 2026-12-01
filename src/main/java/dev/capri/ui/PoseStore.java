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
            for (File f : files) {
                imgs.addAll(readAll(f, 99 - imgs.size()));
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
                    int fw = sheet.getWidth() / frames;
                    for (int i = 0; i < frames; i++) imgs.add(sheet.getSubimage(i * fw, 0, fw, sheet.getHeight()));
                }
            }
            for (int n = 1; n < 100; n++) Files.deleteIfExists(dir().resolve(pose + "_" + n + ".png"));
            for (int i = 0; i < imgs.size(); i++)
                javax.imageio.ImageIO.write(imgs.get(i), "png", dir().resolve(pose + "_" + (i + 1) + ".png").toFile());
            return imgs.size();
        } catch (Exception e) {
            return 0;
        }
    }

    /** Reads every frame of an image (animated WebP gives all its frames; other formats give one). */
    static List<BufferedImage> readAll(File f, int max) {
        List<BufferedImage> out = new ArrayList<>();
        try (javax.imageio.stream.ImageInputStream in = javax.imageio.ImageIO.createImageInputStream(f)) {
            java.util.Iterator<javax.imageio.ImageReader> it = javax.imageio.ImageIO.getImageReaders(in);
            if (!it.hasNext()) return out;
            javax.imageio.ImageReader r = it.next();
            try {
                r.setInput(in);
                boolean multi = f.getName().toLowerCase().endsWith(".webp");
                int n = multi ? r.getNumImages(true) : 1;
                for (int i = 0; i < n && out.size() < max; i++) out.add(r.read(i));
            } finally { r.dispose(); }
        } catch (Exception ignored) { }
        return out;
    }

    public static void resetAll() {
        try {
            for (String pose : NAMES)
                for (int n = 1; n < 100; n++) Files.deleteIfExists(dir().resolve(pose + "_" + n + ".png"));
            Files.deleteIfExists(Config.dir().resolve("capri.png"));
        } catch (Exception ignored) { }
    }

    private PoseStore() { }
}
