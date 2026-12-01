package dev.capri.ui;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;

/** Neon cyberpunk palette + shared component factories. */
public final class Theme {
    public static final Color BG = new Color(0x0A0614);
    public static final Color PANEL = new Color(0x140B26);
    public static final Color PINK = new Color(0xFF2A6D);
    public static final Color CYAN = new Color(0x05D9E8);
    public static final Color YELLOW = new Color(0xF9F871);
    public static final Color DIM = new Color(0x7A6F9B);
    public static final Color OK = new Color(0x39FF14);

    public static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 14);
    public static final Font MONO_BOLD = MONO.deriveFont(Font.BOLD);
    public static final Font TITLE = new Font(Font.MONOSPACED, Font.BOLD, 28);

    public static void install() {
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.background", BG);
        UIManager.put("OptionPane.messageForeground", CYAN);
    }

    public static JLabel label(String text, Color c, Font f) {
        JLabel l = new JLabel(text);
        l.setForeground(c);
        l.setFont(f);
        return l;
    }

    public static Border neon(Color c) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(c, 1),
                BorderFactory.createEmptyBorder(8, 12, 8, 12));
    }

    public static JButton button(String text, Color c) {
        JButton b = new JButton(text.toUpperCase()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = getModel().isRollover() ? c : PANEL;
                if (!isEnabled()) fill = PANEL;
                g2.setColor(fill);
                int cut = 10;
                Polygon poly = new Polygon(
                        new int[]{0, getWidth() - cut - 1, getWidth() - 1, getWidth() - 1, cut, 0},
                        new int[]{0, 0, cut, getHeight() - 1, getHeight() - 1, getHeight() - cut - 1}, 6);
                g2.fillPolygon(poly);
                g2.setColor(isEnabled() ? c : DIM);
                g2.drawPolygon(poly);
                g2.dispose();
                setForeground(!isEnabled() ? DIM : getModel().isRollover() ? BG : c);
                super.paintComponent(g);
            }
        };
        b.setFont(MONO_BOLD);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setBorder(BorderFactory.createEmptyBorder(10, 22, 10, 22));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Dark background with faint neon grid and scanlines. */
    public static class GridPanel extends JPanel {
        public GridPanel(LayoutManager lm) { super(lm); setBackground(BG); }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setPaint(new GradientPaint(0, 0, new Color(0x1B0B3A), 0, getHeight(), BG));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(new Color(5, 217, 232, 18));
            for (int x = 0; x < getWidth(); x += 32) g2.drawLine(x, 0, x, getHeight());
            for (int y = 0; y < getHeight(); y += 32) g2.drawLine(0, y, getWidth(), y);
            g2.setColor(new Color(0, 0, 0, 40));
            for (int y = 0; y < getHeight(); y += 3) g2.drawLine(0, y, getWidth(), y);
            g2.dispose();
        }
    }

    private Theme() { }
}
