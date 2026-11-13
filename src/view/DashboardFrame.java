
package view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.io.InputStream;
import java.util.Arrays;

public class DashboardFrame extends JFrame {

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
    private static final int CARD_HEIGHT = 128;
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


    // ================= DATA DUMMY =================

    private final String[][] dummyPinjaman = {
            {"Laptop ASUS", "KOM C 2025", "8 November 2026"},
            {"Kamera Canon", "KOM A 2026", "7 November 2026"},
            {"Proyektor Epson", "KOM B 2024", "6 November 2026"},
            {"Proyektor Epson", "KOM B 2024", "6 November 2026"},
            {"Mikrofon Wireless", "KOM A 2025", "9 November 2026"},
            {"Tripod Kamera", "KOM B 2025", "10 November 2026"},
            {"Laptop Lenovo", "KOM C 2024", "11 November 2026"},
            {"Speaker Portable", "KOM A 2024", "12 November 2026"},
            {"Keyboard Logitech", "KOM C 2025", "13 November 2026"}
    };


    // ================= STATISTIK =================

    private final JLabel lblTersedia = numberLabel("25");
    private final JLabel lblDipinjam = numberLabel("7");
    private final JLabel lblMenunggu = numberLabel("3");


    // ================= PAGINATION =================

    private final JPanel listPanel = new JPanel();

    private final PageButton btnPrev = new PageButton(true);
    private final PageButton btnNext = new PageButton(false);

    private int currentPage = 0;


    // ================= CONSTRUCTOR =================

    public DashboardFrame() {

        super("EquipMate - Beranda");

        setDefaultCloseOperation(EXIT_ON_CLOSE);

        setSize(1280, 800);
        setMinimumSize(new Dimension(1000, 650));

        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());

        root.setBackground(CREAM);

        root.add(new NavbarPanel(), BorderLayout.NORTH);
        root.add(buildBody(), BorderLayout.CENTER);

        setContentPane(root);
    }


    // ================= NAVBAR =================

    private class NavbarPanel extends JPanel {

        NavbarPanel() {

            setLayout(new BorderLayout());

            setBackground(OLIVE);

            setBorder(new EmptyBorder(12, 36, 12, 28));

            setPreferredSize(new Dimension(100, 76));

            // Logo
            JLabel logo = new JLabel("EquipMate");

            logo.setFont(font(Font.BOLD, 36));
            logo.setForeground(CREAM);

            add(logo, BorderLayout.WEST);


            // Menu navigasi
            JPanel menu = new JPanel(
                    new FlowLayout(FlowLayout.RIGHT, 30, 5)
            );

            menu.setOpaque(false);

            String[] menus = {
                    "Beranda",
                    "Panduan",
                    "Daftar Alat"
            };

            for (String item : menus) {

                JLabel label = new JLabel(item);

                label.setFont(font(Font.PLAIN, 23));
                label.setForeground(CREAM);

                label.setCursor(
                        Cursor.getPredefinedCursor(
                                Cursor.HAND_CURSOR
                        )
                );

                menu.add(label);
            }


            // Ikon profil
            ProfileIcon profile = new ProfileIcon();

            menu.add(profile);

            add(menu, BorderLayout.EAST);
        }
    }


    // ================= IKON PROFIL =================

    private static class ProfileIcon extends JPanel {

        ProfileIcon() {

            setPreferredSize(new Dimension(48, 48));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {

            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            // Lingkaran luar
            g2.setColor(new Color(0xE5, 0xEB, 0xD4));

            g2.fill(new Ellipse2D.Double(
                    1, 1, 46, 46
            ));

            // Kepala
            g2.setColor(OLIVE);

            g2.fill(new Ellipse2D.Double(
                    17, 9, 14, 14
            ));

            // Badan
            g2.fill(new Ellipse2D.Double(
                    11, 25, 26, 20
            ));

            g2.dispose();
        }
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
        stats.add(statCard(lblMenunggu, "Menunggu"));

        content.add(stats);

        content.add(Box.createVerticalStrut(12));


        // ===== JUDUL DAFTAR =====

        JLabel heading = new JLabel(
                "Daftar alat yang sedang dipinjam:"
        );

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

        int totalPages = Math.max(
                1,
                (int) Math.ceil(
                        dummyPinjaman.length / (double) PAGE_SIZE
                )
        );

        currentPage = Math.max(
                0,
                Math.min(page, totalPages - 1)
        );


        listPanel.removeAll();

        int start = currentPage * PAGE_SIZE;

        int end = Math.min(
                start + PAGE_SIZE,
                dummyPinjaman.length
        );


        for (int i = start; i < end; i++) {

            listPanel.add(
                    loanCard(
                            dummyPinjaman[i][0],
                            dummyPinjaman[i][1],
                            dummyPinjaman[i][2]
                    )
            );
        }


        btnPrev.setEnabled(currentPage > 0);

        btnNext.setEnabled(
                currentPage < totalPages - 1
        );


        listPanel.revalidate();
        listPanel.repaint();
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


    // ================= CARD PEMINJAMAN =================

    private RoundedCard loanCard(
            String alat,
            String peminjam,
            String batas
    ) {

        RoundedCard card = new RoundedCard(12);

        card.setLayout(null);


        card.add(
                cardText(
                        alat,
                        Font.BOLD,
                        19,
                        17,
                        12
                )
        );


        card.add(
                cardText(
                        "Peminjam: " + peminjam,
                        Font.PLAIN,
                        16,
                        17,
                        48
                )
        );


        card.add(
                cardText(
                        "Batas pengembalian: " + batas,
                        Font.PLAIN,
                        16,
                        17,
                        80
                )
        );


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


    // ================= MAIN =================

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            new DashboardFrame().setVisible(true);

        });
    }
}
