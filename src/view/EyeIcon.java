package view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;

/** Ikon untuk menampilkan atau menyembunyikan isi password field. */
final class EyeIcon extends JComponent {
    private boolean tampil;

    EyeIcon(JPasswordField target) {
        setPreferredSize(new Dimension(32, 32));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                tampil = !tampil;
                target.setEchoChar(tampil ? (char) 0 : '\u2022');
                repaint();
            }
        });
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double cx = getWidth() / 2.0, cy = getHeight() / 2.0;
        g2.setColor(new Color(0x7B, 0x8A, 0x5C));
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Ellipse2D.Double(cx - 10, cy - 6, 20, 12));
        g2.fill(new Ellipse2D.Double(cx - 3, cy - 3, 6, 6));
        if (!tampil) g2.drawLine((int) (cx - 9), (int) (cy + 8), (int) (cx + 9), (int) (cy - 8));
        g2.dispose();
    }
}
