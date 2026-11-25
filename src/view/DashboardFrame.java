package view;

import model.DetailInventaris;
import model.Admin;
import service.InventarisService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.io.InputStream;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Komponen dasar dashboard untuk frame AdminDashboardFrame dan MahasiswaDashboardFrame.
 */
public class DashboardFrame extends JFrame {
    private final boolean dashboardAdmin;

    // ================= WARNA =================

    private static final Color OLIVE =
            new Color(0x56, 0x63, 0x25);

    private static final Color TITLE_GREEN =
            new Color(0x3A, 0x4A, 0x10);

    private static final Color CREAM =
            new Color(0xF8, 0xFF, 0xE5);

    private static final Color CARD_BG =
            new Color(0xFD, 0xFF, 0xF7);


    // ================= UKURAN =================

    private static final int PAGE_SIZE = 8;
    private static final int CARD_HEIGHT = 140;
    private static final int CARD_GAP = 16;
    private static final int COLUMN_GAP = 40;


    // ================= FONT =================

    private static final boolean JOSEFIN_INSTALLED =
            Arrays.asList(
                    GraphicsEnvironment
                            .getLocalGraphicsEnvironment()
                            .getAvailableFontFamilyNames()
            ).contains("Josefin Sans");

    private static final Font FONT_REGULAR =
            loadFont("/fonts/JosefinSans-Regular.ttf");

    private static final Font FONT_BOLD =
            loadFont("/fonts/JosefinSans-Bold.ttf");


    // ================= DATA =================

    private final InventarisService inventarisService = new InventarisService();
    private final List<CardData> daftarUnit = new ArrayList<>();


    // ================= STATISTIK =================

    private final JLabel lblTersedia = numberLabel("0");
    private final JLabel lblDipinjam = numberLabel("0");
    private final JLabel lblMenunggu = numberLabel("0");


    // ================= PAGINATION =================

    private final JPanel listPanel = new JPanel();

    private final PageButton btnPrev = new PageButton(true);
    private final PageButton btnNext = new PageButton(false);

    private int currentPage = 0;


    // ================= CONSTRUCTOR =================

    public DashboardFrame() {
        this(service.SesiPengguna.getPengguna() instanceof Admin);
    }

    protected DashboardFrame(boolean admin) {

        super(admin ? "EquipMate - Dashboard Admin" : "EquipMate - Dashboard Mahasiswa");
        this.dashboardAdmin = admin;

        setDefaultCloseOperation(EXIT_ON_CLOSE);

        setSize(1280, 800);
        setMinimumSize(new Dimension(1000, 650));

        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());

        root.setBackground(CREAM);

        // Navbar bersama (NavbarPanel.java): mode admin / mahasiswa dipilih otomatis
        root.add(new NavbarPanel(admin), BorderLayout.NORTH);
        root.add(buildBody(), BorderLayout.CENTER);

        setContentPane(root);
        muatInventaris();
    }


    // ================= ISI HALAMAN =================

    private JScrollPane buildBody() {

        ScrollablePanel content = new ScrollablePanel();

        content.setLayout(
                new BoxLayout(content, BoxLayout.Y_AXIS)
        );

        content.setBackground(CREAM);

        content.setBorder(
                new EmptyBorder(30, 48, 30, 48)
        );


        // ===== STATISTIK =====

        JPanel stats = new JPanel(
                new GridLayout(1, 3, 30, 0)
        );

        stats.setOpaque(false);

        fixHeight(stats, 100);

        stats.add(statCard(lblTersedia, "Tersedia"));
        stats.add(statCard(lblDipinjam, "Dipinjam"));
        stats.add(statCard(lblMenunggu, "Diajukan"));

        content.add(stats);

        content.add(Box.createVerticalStrut(12));


        // ===== JUDUL DAFTAR =====

        JLabel heading = new JLabel(dashboardAdmin ? "Ringkasan unit inventaris kampus:" : "Unit inventaris yang dapat dipinjam:");

        heading.setFont(font(Font.BOLD, 26));

        heading.setForeground(TITLE_GREEN);

        heading.setAlignmentX(Component.LEFT_ALIGNMENT);

        content.add(heading);

        content.add(Box.createVerticalStrut(12));


        // ===== DAFTAR ALAT =====

        listPanel.setLayout(
                new GridLayout(0, 2, COLUMN_GAP, CARD_GAP)
        );

        listPanel.setOpaque(false);

        fixHeight(
                listPanel,
                4 * CARD_HEIGHT + 3 * CARD_GAP
        );

        content.add(listPanel);

        content.add(Box.createVerticalStrut(20));


        // ===== PAGINATION =====

        JPanel pager = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 0)
        );

        pager.setOpaque(false);

        fixHeight(pager, 42);

        pager.add(btnPrev);
        pager.add(btnNext);

        content.add(pager);


        // Event pagination

        btnPrev.addActionListener(
                e -> showPage(currentPage - 1)
        );

        btnNext.addActionListener(
                e -> showPage(currentPage + 1)
        );

        showPage(0);


        // ===== SCROLL =====

        JScrollPane scroll = new JScrollPane(content);

        scroll.setBorder(
                BorderFactory.createEmptyBorder()
        );

        scroll.getViewport().setBackground(CREAM);

        scroll.setHorizontalScrollBarPolicy(
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );

        scroll.getVerticalScrollBar().setUnitIncrement(20);

        return scroll;
    }


    // ================= TAMPILKAN HALAMAN =================

    private void showPage(int page) {

        int totalPages = Math.max(1, (int) Math.ceil(daftarUnit.size() / (double) PAGE_SIZE));

        currentPage = Math.max(
                0,
                Math.min(page, totalPages - 1)
        );


        listPanel.removeAll();

        int start = currentPage * PAGE_SIZE;

        int end = Math.min(
                start + PAGE_SIZE,
                daftarUnit.size()
        );


        for (int i = start; i < end; i++) {
            listPanel.add(loanCard(daftarUnit.get(i)));
        }


        btnPrev.setEnabled(currentPage > 0);

        btnNext.setEnabled(
                currentPage < totalPages - 1
        );


        listPanel.revalidate();
        listPanel.repaint();
    }

    private void muatInventaris() {
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                int tersedia = inventarisService.hitungTersedia();
                int dipinjam = inventarisService.hitungDipinjam();
                int menunggu = inventarisService.hitungMenunggu();
                List<DetailInventaris> units = inventarisService.getDaftarUnit();
                // key: kode inventaris, value: {nama, kelas, estimasiPengembalian}
                Map<String, String[]> pinjam = inventarisService.getPeminjamAktif();

                SwingUtilities.invokeLater(() -> {
                    lblTersedia.setText(String.valueOf(tersedia));
                    lblDipinjam.setText(String.valueOf(dipinjam));
                    lblMenunggu.setText(String.valueOf(menunggu));
                    daftarUnit.clear();

                    for (DetailInventaris unit : units) {
                        String status = unit.getStatusBarang().getStatusBarang();
                        if ("Dihapus".equalsIgnoreCase(status)) continue;

                        String nama = unit.getNamaUnit() == null || unit.getNamaUnit().isBlank()
                                ? unit.getBarang().getNama() : unit.getNamaUnit();

                        boolean tampilPinjam = "Dipinjam".equalsIgnoreCase(status)
                                || "Diajukan".equalsIgnoreCase(status);
                        String[] info = tampilPinjam ? pinjam.get(unit.getKodeInventaris()) : null;

                        CardData d = new CardData();
                        d.nama = nama;
                        d.status = status;
                        d.kode = unit.getKodeInventaris();
                        d.kondisi = unit.getKondisi().getJenisKondisi();
                        d.gambar = GambarInventaris.decode(unit.getGambar());
                        if (info != null) {
                            d.peminjam = info[0] + " (" + info[1] + ")";
                            d.estimasi = info[2];
                        }
                        daftarUnit.add(d);
                    }
                    showPage(0);
                });
                return null;
            }

            @Override protected void done() {
                try { get(); }
                catch (Exception e) {
                    JOptionPane.showMessageDialog(DashboardFrame.this,
                            "Data inventaris tidak dapat dimuat. Periksa koneksi database.",
                            "Kesalahan", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }


    // ================= CARD STATISTIK =================

    private RoundedCard statCard(
            JLabel number,
            String caption
    ) {

        RoundedCard card = new RoundedCard(14);

        card.setLayout(
                new BoxLayout(card, BoxLayout.X_AXIS)
        );


        JLabel cap = new JLabel(caption);

        cap.setFont(font(Font.BOLD, 27));

        cap.setForeground(TITLE_GREEN);


        card.add(Box.createHorizontalGlue());

        card.add(number);

        card.add(Box.createHorizontalStrut(10));

        card.add(cap);

        card.add(Box.createHorizontalGlue());

        return card;
    }


    // ================= CARD UNIT =================

    private RoundedCard loanCard(CardData d) {

        RoundedCard card = new RoundedCard(12);

        card.setLayout(null);


        final BufferedImage gambar = d.gambar;

        JComponent foto = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                if (gambar != null) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    double s = Math.min(88d / gambar.getWidth(), 88d / gambar.getHeight());
                    int w = (int) (gambar.getWidth() * s), h = (int) (gambar.getHeight() * s);
                    g2.drawImage(gambar, 8 + (88 - w) / 2, (CARD_HEIGHT - h) / 2, w, h, null);
                    g2.dispose();
                } else {
                    g.setColor(new Color(0xC9, 0xD4, 0xB6));
                    g.fillRoundRect(8, (CARD_HEIGHT - 88) / 2, 88, 88, 12, 12);
                }
            }
        };
        foto.setBounds(0, 0, 104, CARD_HEIGHT);
        card.add(foto);


        // Baris 1: nama unit + badge status di sebelahnya
        JLabel nama = cardText(d.nama, Font.BOLD, 19, 112, 10);
        int namaW = Math.min(nama.getPreferredSize().width, 260);
        nama.setBounds(112, 10, namaW, 28);
        card.add(nama);

        StatusBadge badge = new StatusBadge(d.status);
        badge.setBounds(112 + namaW + 10, 14, badge.getPreferredSize().width, 22);
        card.add(badge);


        // Baris berikutnya: kode, peminjam, kondisi, estimasi pengembalian
        int y = 42;
        final int step = 22;

        card.add(cardText("Kode: " + d.kode, Font.PLAIN, 15, 112, y));
        y += step;

        if (d.peminjam != null) {
            card.add(cardText("Peminjam: " + d.peminjam, Font.PLAIN, 15, 112, y));
            y += step;
        }

        card.add(cardText("Kondisi: " + d.kondisi, Font.PLAIN, 15, 112, y));
        y += step;

        if (d.estimasi != null) {
            card.add(cardText("Estimasi pengembalian: " + d.estimasi, Font.PLAIN, 15, 112, y));
        }


        fixHeight(card, CARD_HEIGHT);

        return card;
    }


    // ================= TEKS CARD =================

    private JLabel cardText(
            String text,
            int style,
            int size,
            int x,
            int y
    ) {

        JLabel label = new JLabel(text);

        label.setFont(font(style, size));

        label.setForeground(TITLE_GREEN);

        label.setBounds(x, y, 1000, 30);

        return label;
    }


    // ================= ANGKA STATISTIK =================

    private static JLabel numberLabel(String text) {

        JLabel label = new JLabel(text);

        label.setFont(font(Font.BOLD, 40));

        label.setForeground(TITLE_GREEN);

        label.setAlignmentX(Component.CENTER_ALIGNMENT);

        return label;
    }


    // ================= UKURAN COMPONENT =================

    private static void fixHeight(
            JComponent component,
            int height
    ) {

        component.setPreferredSize(
                new Dimension(100, height)
        );

        component.setMinimumSize(
                new Dimension(0, height)
        );

        component.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, height)
        );

        component.setAlignmentX(Component.LEFT_ALIGNMENT);
    }


    // ================= FONT =================

    private static Font loadFont(String path) {

        try (
                InputStream in =
                        DashboardFrame.class.getResourceAsStream(path)
        ) {

            if (in == null) return null;

            Font f = Font.createFont(
                    Font.TRUETYPE_FONT,
                    in
            );

            GraphicsEnvironment
                    .getLocalGraphicsEnvironment()
                    .registerFont(f);

            return f;

        } catch (Exception e) {

            return null;
        }
    }


    private static Font font(int style, int size) {

        Font base = (style == Font.BOLD)
                ? FONT_BOLD
                : FONT_REGULAR;

        if (base != null) {

            return base.deriveFont((float) size);
        }

        String family = JOSEFIN_INSTALLED
                ? "Josefin Sans"
                : Font.SANS_SERIF;

        return new Font(family, style, size);
    }


    // ================= DATA CARD =================

    private static class CardData {
        String nama, status, kode, kondisi;
        String peminjam;   // null kalau tersedia
        String estimasi;   // null kalau tersedia
        BufferedImage gambar;
    }


    // ================= BADGE STATUS =================

    private static class StatusBadge extends JComponent {

        private final String text;
        private final Color bg;

        StatusBadge(String text) {
            this.text = text == null ? "" : text;
            if ("Tersedia".equalsIgnoreCase(text))      bg = new Color(0x5E, 0x8C, 0x31);
            else if ("Dipinjam".equalsIgnoreCase(text)) bg = new Color(0xC0, 0x78, 0x2A);
            else if ("Diajukan".equalsIgnoreCase(text)) bg = new Color(0x4A, 0x7F, 0xA8);
            else                                        bg = new Color(0x88, 0x88, 0x88);
            setFont(font(Font.BOLD, 13));
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(text) + 20, 22);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());

            g2.setColor(Color.WHITE);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(text)) / 2;
            int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(text, x, y);
            g2.dispose();
        }
    }


    // ================= CUSTOM ROUNDED CARD =================

    private static class RoundedCard extends JPanel {

        private final int radius;

        RoundedCard(int radius) {

            this.radius = radius;

            setOpaque(false);
        }


        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );


            RoundRectangle2D shape =
                    new RoundRectangle2D.Double(
                            1,
                            1,
                            getWidth() - 3,
                            getHeight() - 3,
                            radius * 2,
                            radius * 2
                    );


            g2.setColor(CARD_BG);

            g2.fill(shape);


            g2.setColor(OLIVE);

            g2.setStroke(new BasicStroke(1.6f));

            g2.draw(shape);

            g2.dispose();

            super.paintComponent(g);
        }
    }


    // ================= TOMBOL PAGINATION =================

    private static class PageButton extends JButton {

        private final boolean left;


        PageButton(boolean left) {

            this.left = left;

            setPreferredSize(new Dimension(42, 42));

            setContentAreaFilled(false);

            setBorderPainted(false);

            setFocusPainted(false);

            setOpaque(false);

            setRolloverEnabled(true);

            setCursor(
                    Cursor.getPredefinedCursor(
                            Cursor.HAND_CURSOR
                    )
            );
        }


        @Override
        public void setEnabled(boolean enabled) {

            super.setEnabled(enabled);

            setCursor(
                    Cursor.getPredefinedCursor(
                            enabled
                                    ? Cursor.HAND_CURSOR
                                    : Cursor.DEFAULT_CURSOR
                    )
            );
        }


        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setRenderingHint(
                    RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE
            );


            int s = Math.min(getWidth(), getHeight());

            Color circle;


            if (!isEnabled()) {

                circle = new Color(0xE2, 0xE6, 0xD4);

            } else if (getModel().isRollover()) {

                circle = new Color(0xB8, 0xBF, 0xA2);

            } else {

                circle = new Color(0xCD, 0xD2, 0xBF);
            }


            g2.setColor(circle);

            g2.fill(
                    new Ellipse2D.Double(
                            0, 0, s, s
                    )
            );


            // Tanda panah

            double cx = s / 2.0;

            double cy = s / 2.0;

            double dx = s * 0.07;

            double dy = s * 0.15;

            double dir = left ? 1 : -1;


            Path2D.Double chevron = new Path2D.Double();

            chevron.moveTo(
                    cx + dir * dx,
                    cy - dy
            );

            chevron.lineTo(
                    cx - dir * dx,
                    cy
            );

            chevron.lineTo(
                    cx + dir * dx,
                    cy + dy
            );


            g2.setColor(Color.WHITE);

            g2.setStroke(
                    new BasicStroke(
                            s * 0.075f,
                            BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND
                    )
            );

            g2.draw(chevron);

            g2.dispose();
        }
    }


    // ================= SCROLLABLE PANEL =================

    private static class ScrollablePanel
            extends JPanel implements Scrollable {


        @Override
        public Dimension getPreferredScrollableViewportSize() {

            return getPreferredSize();
        }


        @Override
        public int getScrollableUnitIncrement(
                Rectangle visibleRect,
                int orientation,
                int direction
        ) {

            return 20;
        }


        @Override
        public int getScrollableBlockIncrement(
                Rectangle visibleRect,
                int orientation,
                int direction
        ) {

            return 100;
        }


        @Override
        public boolean getScrollableTracksViewportWidth() {

            return true;
        }


        @Override
        public boolean getScrollableTracksViewportHeight() {

            return false;
        }
    }
}