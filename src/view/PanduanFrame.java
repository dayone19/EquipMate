package view;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

public class PanduanFrame extends JFrame {

    public PanduanFrame() {
        super("EquipMate - Panduan");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 800);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.add(new NavbarPanel(), BorderLayout.NORTH);
        root.add(new GuidePanel(), BorderLayout.CENTER);
        setContentPane(root);
    }

    // ================= Background Panduan =================
    private static class GuidePanel extends JPanel {

        // ukuran kanvas desain (bagian di bawah navbar)
        private static final double DESIGN_W = 1505;
        private static final double DESIGN_H = 753;

        private static final double R = 52; // jari-jari lingkaran langkah

        private static final Color ICON = new Color(0xF7, 0xFA, 0xEC);
        private static final Color ARROW = Color.BLACK;

        private static final String[] LABELS = {
                "Login", "Pilih Alat", "Isi Formulir",
                "Verifikasi Staff TU", "Ambil Alat", "Kembalikan Alat"
        };

        // jarak tiap panduan pada kanvas desain
        private static final double[][] CENTERS = {
                {202, 296}, {711, 296}, {1205, 296},
                {1205, 597}, {711, 597}, {202, 597}
        };

        GuidePanel() {
            setOpaque(true);
            setBackground(Theme.CREAM);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            double s = Math.min(getWidth() / DESIGN_W, getHeight() / DESIGN_H);
            double ox = (getWidth() - DESIGN_W * s) / 2;
            double oy = (getHeight() - DESIGN_H * s) / 2;
            g2.translate(ox, oy);
            g2.scale(s, s);

            drawTitle(g2);
            drawArrows(g2);
            for (int i = 0; i < CENTERS.length; i++) {
                drawStep(g2, i);
            }
            g2.dispose();
        }

        // ---------- judul ----------
        private void drawTitle(Graphics2D g2) {
            g2.setColor(Theme.OLIVE);
            drawCentered(g2, "Panduan Peminjaman Peralatan", Theme.font(Font.BOLD, 52), 726, 79);
            g2.setColor(Theme.TITLE_GREEN);
            drawCentered(g2, "Ikuti langkah berikut untuk meminjam peralatan kampus.",
                    Theme.font(Font.PLAIN, 24), 734, 128);
        }

        // ---------- panah ----------
        private void drawArrows(Graphics2D g2) {
            g2.setColor(ARROW);
            g2.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));

            arrowH(g2, 254, 659, 299);    // 1 -> 2
            arrowH(g2, 763, 1153, 299);   // 2 -> 3

            // 3 -> 4 (melengkung ke bawah di sisi kanan)
            double xr = 1373, r = 34, top = 295, bottom = 599;
            Path2D.Double p = new Path2D.Double();
            p.moveTo(1257, top);
            p.lineTo(xr - r, top);
            p.quadTo(xr, top, xr, top + r);
            p.lineTo(xr, bottom - r);
            p.quadTo(xr, bottom, xr - r, bottom);
            p.lineTo(1257 + 12, bottom);
            g2.draw(p);
            head(g2, 1257, bottom, -1);

            arrowH(g2, 1153, 763, 596);   // 4 -> 5
            arrowH(g2, 659, 254, 596);    // 5 -> 6
        }

        private void arrowH(Graphics2D g2, double x1, double x2, double y) {
            int dir = x2 > x1 ? 1 : -1;
            g2.draw(new Line2D.Double(x1, y, x2 - dir * 12, y));
            head(g2, x2, y, dir);
        }

        private void head(Graphics2D g2, double tipX, double y, int dir) {
            Path2D.Double p = new Path2D.Double();
            p.moveTo(tipX, y);
            p.lineTo(tipX - dir * 15, y - 8);
            p.lineTo(tipX - dir * 15, y + 8);
            p.closePath();
            g2.fill(p);
        }

        // ---------- satu langkah: lingkaran + ikon + badge nomor + label ----------
        private void drawStep(Graphics2D g2, int i) {
            double cx = CENTERS[i][0], cy = CENTERS[i][1];

            // lingkaran
            g2.setColor(Theme.SAGE);
            g2.fill(new Ellipse2D.Double(cx - R, cy - R, 2 * R, 2 * R));

            // ikon (koordinat lokal: (0,0) = pusat lingkaran)
            Graphics2D ig = (Graphics2D) g2.create();
            ig.translate(cx, cy);
            switch (i) {
                case 0: iconPerson(ig); break;
                case 1: iconBoxFast(ig); break;
                case 2: iconDocuments(ig); break;
                case 3: iconShield(ig); break;
                case 4: iconBoxCheck(ig); break;
                default: iconCalendar(ig); break;
            }
            ig.dispose();

            // badge nomor
            double by = cy - 81;
            g2.setColor(Theme.CREAM);
            g2.fill(new Ellipse2D.Double(cx - 29, by - 29, 58, 58));
            g2.setColor(Theme.OLIVE);
            g2.fill(new Ellipse2D.Double(cx - 27, by - 27, 54, 54));
            g2.setColor(Color.WHITE);
            drawCentered(g2, String.valueOf(i + 1), Theme.font(Font.BOLD, 28), cx, by);

            // label
            g2.setColor(Theme.TITLE_GREEN);
            drawCentered(g2, LABELS[i], Theme.font(Font.BOLD, 24), cx, cy + 79);
        }

        // ---------- ikon-ikon ----------
        private void iconPerson(Graphics2D g) {
            g.setColor(ICON);
            g.fill(new Ellipse2D.Double(-19, -32, 38, 38));
            Shape old = g.getClip();
            g.clip(new Ellipse2D.Double(-R, -R, 2 * R, 2 * R));
            g.fill(new Ellipse2D.Double(-34, 12, 68, 70));
            g.setClip(old);
        }

        private void iconBoxFast(Graphics2D g) {
            g.setColor(ICON);
            g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(-34, -12, -16, -12));
            g.draw(new Line2D.Double(-34, -2, -10, -2));
            g.draw(new Line2D.Double(-34, 8, -20, 8));
            cube(g, 9, 0, 25);
        }

        private void iconDocuments(Graphics2D g) {
            g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            RoundRectangle2D back = new RoundRectangle2D.Double(-24, -28, 32, 42, 8, 8);
            RoundRectangle2D front = new RoundRectangle2D.Double(-8, -14, 32, 42, 8, 8);
            g.setColor(ICON);
            g.draw(back);
            g.setColor(Theme.SAGE);
            g.fill(front);
            g.setColor(ICON);
            g.draw(front);
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(-1, -2, 17, -2));
            g.draw(new Line2D.Double(-1, 8, 17, 8));
            g.draw(new Line2D.Double(-1, 18, 10, 18));
        }

        private void iconShield(Graphics2D g) {
            // cincin tipis di dalam lingkaran
            g.setColor(ICON);
            g.setStroke(new BasicStroke(3f));
            g.draw(new Ellipse2D.Double(-R + 5, -R + 5, 2 * (R - 5), 2 * (R - 5)));

            // segi enam (perisai)
            Path2D.Double hex = new Path2D.Double();
            double rr = 31;
            for (int k = 0; k < 6; k++) {
                double a = Math.toRadians(-90 + 60 * k);
                double x = rr * Math.cos(a), y = rr * Math.sin(a);
                if (k == 0) hex.moveTo(x, y); else hex.lineTo(x, y);
            }
            hex.closePath();
            g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.fill(hex);
            g.draw(hex);

            // centang
            g.setColor(Theme.SAGE);
            g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D.Double check = new Path2D.Double();
            check.moveTo(-13, 2);
            check.lineTo(-4, 11);
            check.lineTo(14, -9);
            g.draw(check);
        }

        private void iconBoxCheck(Graphics2D g) {
            cube(g, -3, 6, 25);

            // lencana centang di kanan atas
            g.setColor(Theme.SAGE);
            g.fill(new Ellipse2D.Double(19 - 14, -19 - 14, 28, 28));
            g.setColor(ICON);
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Ellipse2D.Double(19 - 13, -19 - 13, 26, 26));
            Path2D.Double check = new Path2D.Double();
            check.moveTo(13, -19);
            check.lineTo(18, -14);
            check.lineTo(26, -24);
            g.draw(check);
        }

        private void iconCalendar(Graphics2D g) {
            g.setColor(ICON);
            g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new RoundRectangle2D.Double(-28, -22, 52, 46, 8, 8));
            g.draw(new Line2D.Double(-28, -11, 24, -11));
            g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(-14, -30, -14, -18));
            g.draw(new Line2D.Double(10, -30, 10, -18));

            // kotak-kotak tanggal
            double[] xs = {-22, -12, -2, 8, 18};
            double[] ys = {-4, 6, 16};
            for (int r = 0; r < ys.length; r++) {
                for (int c = 0; c < xs.length; c++) {
                    if (r == 1 && c == 4) continue;           // tertutup jam
                    if (r == 2 && c >= 3) continue;
                    g.fill(new Rectangle2D.Double(xs[c], ys[r], 6, 6));
                }
            }

            // jam di kanan bawah
            g.setColor(Theme.SAGE);
            g.fill(new Ellipse2D.Double(18 - 15, 17 - 15, 30, 30));
            g.setColor(ICON);
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Ellipse2D.Double(18 - 13, 17 - 13, 26, 26));
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(18, 17, 18, 9));
            g.draw(new Line2D.Double(18, 17, 24, 20));
        }

        /** Kotak (kubus isometrik) berwarna krem dengan garis lipatan. */
        private void cube(Graphics2D g, double cx, double cy, double a) {
            double w = a * 0.87;
            Path2D.Double hex = new Path2D.Double();
            hex.moveTo(cx, cy - a);
            hex.lineTo(cx + w, cy - a / 2);
            hex.lineTo(cx + w, cy + a / 2);
            hex.lineTo(cx, cy + a);
            hex.lineTo(cx - w, cy + a / 2);
            hex.lineTo(cx - w, cy - a / 2);
            hex.closePath();

            g.setColor(ICON);
            g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.fill(hex);
            g.draw(hex);

            g.setColor(Theme.SAGE);
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(cx, cy, cx - w, cy - a / 2));
            g.draw(new Line2D.Double(cx, cy, cx + w, cy - a / 2));
            g.draw(new Line2D.Double(cx, cy, cx, cy + a));
        }

        // ---------- util teks ----------
        /** Gambar teks dengan titik tengah (cx, cy). */
        private void drawCentered(Graphics2D g2, String text, Font font, double cx, double cy) {
            g2.setFont(font);
            java.awt.font.FontRenderContext frc = g2.getFontRenderContext();
            double w = font.getStringBounds(text, frc).getWidth();
            java.awt.font.LineMetrics lm = font.getLineMetrics(text, frc);
            float baseline = (float) (cy + (lm.getAscent() - lm.getDescent()) / 2);
            g2.drawString(text, (float) (cx - w / 2), baseline);
        }
    }

    // ================= MAIN SEMENTARA (kalau mau liat design nya, klik segitiga hijau di sebelah line 303) =================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new PanduanFrame().setVisible(true));
    }
}