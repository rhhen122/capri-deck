package dev.capri.ui;

import javax.swing.*;
import javax.swing.plaf.basic.BasicCheckBoxMenuItemUI;
import javax.swing.plaf.basic.BasicMenuItemUI;
import javax.swing.plaf.basic.BasicMenuUI;
import javax.swing.plaf.basic.BasicPopupMenuUI;
import javax.swing.plaf.basic.BasicSeparatorUI;
import java.awt.*;

/** Right-click menu parts drawn in the Capri neon theme (not the OS-native look). */
public final class NeonMenu {
    private static final Font F = Theme.MONO_BOLD.deriveFont(13f);

    private static void paintRow(Graphics g, AbstractButton b, boolean check, boolean arrow) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        boolean hot = b.getModel().isArmed() || b.isSelected() && arrow || b.getModel().isRollover();
        int w = b.getWidth(), h = b.getHeight();
        g2.setColor(hot ? Theme.PINK : Theme.PANEL);
        g2.fillRect(0, 0, w, h);
        if (hot) { g2.setColor(Theme.CYAN); g2.fillRect(0, 0, 3, h); }
        Color fg = !b.isEnabled() ? Theme.DIM : hot ? Theme.BG : Theme.CYAN;
        g2.setColor(fg);
        g2.setFont(F);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(b.getText().toUpperCase(), 30, (h + fm.getAscent() - fm.getDescent()) / 2);
        if (check) {
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawRect(10, h / 2 - 6, 12, 12);
            if (b.isSelected()) { g2.setColor(hot ? Theme.BG : Theme.OK); g2.fillRect(13, h / 2 - 3, 7, 7); }
        }
        if (arrow) {
            g2.setColor(fg);
            int x = w - 18, y = h / 2;
            g2.fillPolygon(new int[]{x, x, x + 6}, new int[]{y - 5, y + 5, y}, 3);
        }
        g2.dispose();
    }

    private static Dimension rowSize(AbstractButton b) {
        FontMetrics fm = b.getFontMetrics(F);
        return new Dimension(Math.max(230, fm.stringWidth(b.getText()) + 70), 32);
    }

    public static JPopupMenu popup() {
        JPopupMenu m = new JPopupMenu();
        m.setUI(new BasicPopupMenuUI());
        m.setOpaque(true);
        m.setBackground(Theme.PANEL);
        m.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.PINK, 2),
                BorderFactory.createLineBorder(Theme.CYAN, 1)));
        return m;
    }

    public static JMenuItem item(String text, Runnable action) {
        JMenuItem i = new JMenuItem(text) {
            @Override protected void paintComponent(Graphics g) { paintRow(g, this, false, false); }
            @Override public Dimension getPreferredSize() { return rowSize(this); }
        };
        i.setUI(new BasicMenuItemUI());
        i.setBorderPainted(false);
        i.setOpaque(true);
        if (action != null) i.addActionListener(e -> action.run());
        return i;
    }

    public static JCheckBoxMenuItem check(String text, Runnable action) {
        JCheckBoxMenuItem i = new JCheckBoxMenuItem(text) {
            @Override protected void paintComponent(Graphics g) { paintRow(g, this, true, false); }
            @Override public Dimension getPreferredSize() { return rowSize(this); }
        };
        i.setUI(new BasicCheckBoxMenuItemUI());
        i.setBorderPainted(false);
        i.setOpaque(true);
        if (action != null) i.addActionListener(e -> action.run());
        return i;
    }

    public static JMenu submenu(String text) {
        JMenu m = new JMenu(text) {
            @Override protected void paintComponent(Graphics g) { paintRow(g, this, false, true); }
            @Override public Dimension getPreferredSize() { return rowSize(this); }
        };
        m.setUI(new BasicMenuUI());
        m.setBorderPainted(false);
        m.setOpaque(true);
        JPopupMenu pm = m.getPopupMenu();
        pm.setUI(new BasicPopupMenuUI());
        pm.setBackground(Theme.PANEL);
        pm.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.CYAN, 2),
                BorderFactory.createLineBorder(Theme.PINK, 1)));
        return m;
    }

    public static JSeparator separator() {
        JSeparator s = new JSeparator() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.PANEL); g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Theme.DIM); g.drawLine(10, getHeight() / 2, getWidth() - 10, getHeight() / 2);
            }
            @Override public Dimension getPreferredSize() { return new Dimension(100, 9); }
        };
        s.setUI(new BasicSeparatorUI());
        return s;
    }

    private NeonMenu() { }
}
