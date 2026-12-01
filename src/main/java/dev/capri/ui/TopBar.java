package dev.capri.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Custom draggable title bar with neon accent line and window controls. */
public final class TopBar extends JPanel {
    private Point dragStart;

    public TopBar(JFrame frame) { this(frame, "CAPRI DECK  //  SETUP"); }

    public TopBar(JFrame frame, String text) {
        super(new BorderLayout());
        setPreferredSize(new Dimension(0, 36));
        setOpaque(false);

        JLabel title = new JLabel("  " + text);
        title.setFont(Theme.MONO_BOLD);
        title.setForeground(Theme.CYAN);
        add(title, BorderLayout.WEST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 4));
        controls.setOpaque(false);
        controls.add(control(false, Theme.CYAN, () -> frame.setState(Frame.ICONIFIED)));
        controls.add(control(true, Theme.PINK, frame::dispose));
        add(controls, BorderLayout.EAST);

        MouseAdapter drag = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { dragStart = e.getPoint(); }
            @Override public void mouseDragged(MouseEvent e) {
                Point loc = frame.getLocation();
                frame.setLocation(loc.x + e.getX() - dragStart.x, loc.y + e.getY() - dragStart.y);
            }
        };
        addMouseListener(drag);
        addMouseMotionListener(drag);
        title.addMouseListener(drag);
        title.addMouseMotionListener(drag);
    }

    /** Window button drawn as vector shapes (minimise bar or close cross), no font glyphs. */
    private static JButton control(boolean close, Color c, Runnable action) {
        JButton b = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                boolean hot = getModel().isRollover();
                if (hot) { g2.setColor(c); g2.fillRect(0, 0, getWidth(), getHeight()); }
                g2.setColor(hot ? Theme.BG : c);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER));
                int cx = getWidth() / 2, cy = getHeight() / 2, r = 5;
                if (close) {
                    g2.drawLine(cx - r, cy - r, cx + r, cy + r);
                    g2.drawLine(cx - r, cy + r, cx + r, cy - r);
                } else {
                    g2.drawLine(cx - r, cy + 3, cx + r, cy + 3);
                }
                g2.dispose();
            }
        };
        b.setPreferredSize(new Dimension(34, 26));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.addActionListener(e -> action.run());
        return b;
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setPaint(new GradientPaint(0, 0, new Color(0x2A0F4F), getWidth(), 0, Theme.BG));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setPaint(new GradientPaint(0, 0, Theme.PINK, getWidth(), 0, Theme.CYAN));
        g2.fillRect(0, getHeight() - 2, getWidth(), 2);
        g2.dispose();
        super.paintComponent(g);
    }
}
