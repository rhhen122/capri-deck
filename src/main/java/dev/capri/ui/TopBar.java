package dev.capri.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Custom draggable title bar with neon accent line and window controls. */
public final class TopBar extends JPanel {
    private Point dragStart;

    public TopBar(JFrame frame) {
        super(new BorderLayout());
        setPreferredSize(new Dimension(0, 36));
        setOpaque(false);

        JLabel title = new JLabel("  \u25E2\u25E4 CAPRI DECK  //  SETUP");
        title.setFont(Theme.MONO_BOLD);
        title.setForeground(Theme.CYAN);
        add(title, BorderLayout.WEST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 4));
        controls.setOpaque(false);
        controls.add(control("\u2013", Theme.CYAN, () -> frame.setState(Frame.ICONIFIED)));
        controls.add(control("\u2715", Theme.PINK, frame::dispose));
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

    private static JButton control(String glyph, Color c, Runnable action) {
        JButton b = new JButton(glyph) {
            @Override protected void paintComponent(Graphics g) {
                if (getModel().isRollover()) {
                    g.setColor(c);
                    g.fillRect(0, 0, getWidth(), getHeight());
                    setForeground(Theme.BG);
                } else setForeground(c);
                super.paintComponent(g);
            }
        };
        b.setFont(Theme.MONO_BOLD);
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
