package view;

import model.Admin;
import model.DetailPengajuan;
import model.KondisiBarang;
import model.Peminjaman;
import service.PengembalianService;
import service.SesiPengguna;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Halaman admin untuk mencatat pengembalian beserta kondisi masing-masing unit. */
public class PengembalianPanel extends JPanel {

    // ===== Warna (disamakan dengan PengajuanAdminPanel) =====
    private static final Color HIJAU        = new Color(0x6C, 0xC3, 0x2B);
    private static final Color MERAH        = new Color(0xFF, 0x4D, 0x4D);
    private static final Color ORANYE       = new Color(0xFF, 0xB7, 0x4D);
    private static final Color TOMBOL_BG    = new Color(0xF6, 0xFF, 0xDD);
    private static final Color FIELD_BG     = new Color(0xF0, 0xF0, 0xF0);
    private static final Color TEKS_GELAP   = new Color(0x22, 0x22, 0x22);
    private static final Color GARIS_CARD   = new Color(0xDB, 0xE0, 0xC2);

    // Warna status batas kembali: latar lembut + teks gelap supaya terbaca
    private static final Color AMAN_BG      = new Color(0xE3, 0xF4, 0xD2);
    private static final Color AMAN_TEKS    = new Color(0x2F, 0x6B, 0x0E);
    private static final Color MEPET_BG     = new Color(0xFF, 0xEE, 0xCF);
    private static final Color MEPET_TEKS   = new Color(0x8A, 0x55, 0x00);
    private static final Color TELAT_BG     = new Color(0xFF, 0xE0, 0xE0);
    private static final Color TELAT_TEKS   = new Color(0xB3, 0x1B, 0x1B);

    private final PengembalianService service = new PengembalianService();
    private final JPanel daftar = new JPanel();
    private final JLabel pesanKosong = new JLabel("Memuat peminjaman aktif...", SwingConstants.CENTER);

    public PengembalianPanel() {
        super(new BorderLayout());
        setBackground(Theme.CREAM);
        add(new NavbarPanel(true), BorderLayout.NORTH);

        JPanel isi = new JPanel(new BorderLayout(0, 18));
        isi.setBackground(Theme.CREAM);
        isi.setBorder(new EmptyBorder(28, 40, 32, 40));

        JLabel judul = new JLabel("Pengembalian Barang");
        judul.setFont(Theme.font(Font.BOLD, 32));
        judul.setForeground(Theme.TITLE_GREEN);
        isi.add(judul, BorderLayout.NORTH);

        daftar.setOpaque(false);
        daftar.setLayout(new BoxLayout(daftar, BoxLayout.Y_AXIS));
        pesanKosong.setFont(Theme.font(Font.PLAIN, 18));
        pesanKosong.setForeground(Theme.TITLE_GREEN);
        pesanKosong.setAlignmentX(Component.LEFT_ALIGNMENT);
        daftar.add(pesanKosong);

        JScrollPane scroll = new JScrollPane(daftar);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.CREAM);
        scroll.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        isi.add(scroll, BorderLayout.CENTER);
        add(isi, BorderLayout.CENTER);
        muatData();
    }

    private void muatData() {
        new SwingWorker<List<Peminjaman>, Void>() {
            @Override protected List<Peminjaman> doInBackground() { return service.getDaftarPeminjamanAktif(); }
            @Override protected void done() {
                try { tampilkan(get()); }
                catch (Exception e) { JOptionPane.showMessageDialog(PengembalianPanel.this,
                        "Daftar peminjaman aktif tidak dapat dimuat. Periksa koneksi database.", "Kesalahan", JOptionPane.ERROR_MESSAGE); }
            }
        }.execute();
    }

    private void tampilkan(List<Peminjaman> peminjaman) {
        daftar.removeAll();
        if (peminjaman.isEmpty()) {
            pesanKosong.setText("Tidak ada peminjaman aktif yang menunggu pengembalian.");
            daftar.add(pesanKosong);
        } else {
            for (Peminjaman p : peminjaman) {
                daftar.add(kartu(p));
                daftar.add(Box.createVerticalStrut(14));
            }
        }
        daftar.revalidate(); daftar.repaint();
    }

    // =====================================================================
    //  CARD PEMINJAMAN
    //    baris 1: nama peminjam + badge ID
    //    baris 2: unit sebagai chip
    //    baris 3: status batas kembali (hijau / oranye / merah)
    //    kanan  : tombol Catat Pengembalian
    // =====================================================================
    private JComponent kartu(Peminjaman p) {
        LocalDate batas = p.getTanggalKembali();
        long sisa = ChronoUnit.DAYS.between(LocalDate.now(), batas);
        Color aksen = sisa < 0 ? MERAH : (sisa <= 2 ? ORANYE : HIJAU);

        RoundedCard card = new RoundedCard(new BorderLayout(20, 0), aksen);
        card.setBorder(new EmptyBorder(16, 28, 16, 22));

        // ---- baris 1: nama + badge ID ----
        JLabel nama = new JLabel(p.getPengajuan().getMahasiswa().getNamaLengkap());
        nama.putClientProperty("html.disable", Boolean.TRUE);
        nama.setFont(Theme.font(Font.BOLD, 22));
        nama.setForeground(Theme.TITLE_GREEN);

        Chip badge = new Chip("ID #" + p.getIdPeminjaman(), Theme.SAGE, Theme.TITLE_GREEN, true);

        JPanel baris1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        baris1.setOpaque(false);
        baris1.add(nama);
        baris1.add(badge);

        // ---- baris 2: chip unit ----
        JPanel baris2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        baris2.setOpaque(false);
        for (DetailPengajuan d : p.getPengajuan().getDaftarDetail()) {
            baris2.add(new Chip(d.getUnit().getNamaUnit(), TOMBOL_BG, Theme.TITLE_GREEN, false));
        }

        // ---- baris 3: status batas kembali ----
        String teksStatus;
        Color bg, fg;
        if (sisa < 0) {
            teksStatus = "Terlambat " + (-sisa) + " hari  ·  batas " + batas;
            bg = TELAT_BG; fg = TELAT_TEKS;
        } else if (sisa == 0) {
            teksStatus = "Jatuh tempo hari ini  ·  batas " + batas;
            bg = MEPET_BG; fg = MEPET_TEKS;
        } else if (sisa <= 2) {
            teksStatus = "Sisa " + sisa + " hari  ·  batas " + batas;
            bg = MEPET_BG; fg = MEPET_TEKS;
        } else {
            teksStatus = "Sisa " + sisa + " hari  ·  batas " + batas;
            bg = AMAN_BG; fg = AMAN_TEKS;
        }
        JPanel baris3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        baris3.setOpaque(false);
        JLabel lblBatas = new JLabel("Batas kembali");
        lblBatas.setFont(Theme.font(Font.PLAIN, 15));
        lblBatas.setForeground(Theme.OLIVE);
        baris3.add(lblBatas);
        baris3.add(new Chip(teksStatus, bg, fg, true));

        JPanel kiri = new JPanel();
        kiri.setOpaque(false);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        for (JPanel b : new JPanel[]{baris1, baris2, baris3}) {
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            kiri.add(b);
        }
        kiri.add(Box.createVerticalStrut(0));
        baris1.setBorder(new EmptyBorder(0, 0, 8, 0));
        baris2.setBorder(new EmptyBorder(0, 0, 10, 0));
        card.add(kiri, BorderLayout.CENTER);

        // ---- tombol ----
        SolidButton btn = new SolidButton("Catat Pengembalian");
        btn.setPreferredSize(new Dimension(210, 46));
        btn.addActionListener(e -> bukaForm(p));
        JPanel timur = new JPanel(new GridBagLayout());
        timur.setOpaque(false);
        timur.add(btn);
        card.add(timur, BorderLayout.EAST);

        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
        return card;
    }

    // =====================================================================
    //  POPUP KONDISI UNIT
    // =====================================================================
    private void bukaForm(Peminjaman p) {
        List<KondisiBarang> pilihan;
        try { pilihan = service.getPilihanKondisi(); }
        catch (RuntimeException e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE); return; }
        if (pilihan.isEmpty()) { JOptionPane.showMessageDialog(this, "Data kondisi barang belum tersedia.", "Kesalahan", JOptionPane.ERROR_MESSAGE); return; }

        Map<Integer, Integer> kondisi = dialogKondisi(p, pilihan);
        if (kondisi == null) return;

        if (!(SesiPengguna.getPengguna() instanceof Admin)) { JOptionPane.showMessageDialog(this, "Sesi admin tidak ditemukan. Silakan login kembali.", "Kesalahan", JOptionPane.ERROR_MESSAGE); return; }
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() { service.catatPengembalian(p.getIdPeminjaman(), (Admin) SesiPengguna.getPengguna(), kondisi); return null; }
            @Override protected void done() {
                try { get(); JOptionPane.showMessageDialog(PengembalianPanel.this, "Pengembalian berhasil dicatat.", "Berhasil", JOptionPane.INFORMATION_MESSAGE); muatData(); }
                catch (Exception e) { Throwable cause = e.getCause() == null ? e : e.getCause(); JOptionPane.showMessageDialog(PengembalianPanel.this,
                        cause.getMessage() == null ? "Pengembalian gagal dicatat." : cause.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE); }
            }
        }.execute();
    }

    /** Menampilkan dialog; mengembalikan map idUnit -> idKondisi, atau null jika dibatalkan. */
    private Map<Integer, Integer> dialogKondisi(Peminjaman p, List<KondisiBarang> pilihan) {
        Window pemilik = SwingUtilities.getWindowAncestor(this);
        Runnable pulihkan = redupkan();

        JDialog dialog = new JDialog(pemilik, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        RoundedPanel isi = new RoundedPanel(new BorderLayout(), Color.WHITE, Theme.TITLE_GREEN, 3, 18);

        // ---- judul + sub judul ----
        JLabel judul = new JLabel("Kondisi Unit Saat Dikembalikan");
        judul.setFont(Theme.font(Font.BOLD, 24));
        judul.setForeground(Theme.TITLE_GREEN);
        JLabel sub = new JLabel(p.getPengajuan().getMahasiswa().getNamaLengkap() + "  ·  ID pinjaman " + p.getIdPeminjaman());
        sub.putClientProperty("html.disable", Boolean.TRUE);
        sub.setFont(Theme.font(Font.PLAIN, 15));
        sub.setForeground(Theme.OLIVE);
        JPanel kepala = new JPanel();
        kepala.setOpaque(false);
        kepala.setLayout(new BoxLayout(kepala, BoxLayout.Y_AXIS));
        judul.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        kepala.add(judul);
        kepala.add(Box.createVerticalStrut(2));
        kepala.add(sub);
        JPanel kepalaWrap = new JPanel(new BorderLayout());
        kepalaWrap.setOpaque(false);
        kepalaWrap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, Theme.TITLE_GREEN),
                new EmptyBorder(16, 24, 12, 24)));
        kepalaWrap.add(kepala, BorderLayout.CENTER);
        isi.add(kepalaWrap, BorderLayout.NORTH);

        // ---- satu baris per unit: nama + kode di kiri, toggle di kanan ----
        JPanel baris = new JPanel();
        baris.setOpaque(false);
        baris.setLayout(new BoxLayout(baris, BoxLayout.Y_AXIS));
        baris.setBorder(new EmptyBorder(14, 24, 6, 24));
        Map<Integer, KondisiToggle> fields = new LinkedHashMap<>();
        for (DetailPengajuan detail : p.getPengajuan().getDaftarDetail()) {
            JLabel nama = new JLabel(detail.getUnit().getNamaUnit());
            nama.putClientProperty("html.disable", Boolean.TRUE);
            nama.setFont(Theme.font(Font.BOLD, 17));
            nama.setForeground(Theme.TITLE_GREEN);
            JLabel kode = new JLabel(detail.getUnit().getKodeInventaris());
            kode.setFont(Theme.font(Font.PLAIN, 14));
            kode.setForeground(Theme.OLIVE);
            JPanel teks = new JPanel();
            teks.setOpaque(false);
            teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
            nama.setAlignmentX(Component.LEFT_ALIGNMENT);
            kode.setAlignmentX(Component.LEFT_ALIGNMENT);
            teks.add(nama);
            teks.add(kode);

            KondisiToggle toggle = new KondisiToggle(pilihan);
            fields.put(detail.getUnit().getIdUnit(), toggle);

            JPanel row = new JPanel(new BorderLayout(24, 0));
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(8, 0, 8, 0));
            row.add(teks, BorderLayout.CENTER);
            JPanel kanan = new JPanel(new GridBagLayout());
            kanan.setOpaque(false);
            kanan.add(toggle);
            row.add(kanan, BorderLayout.EAST);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            baris.add(row);
        }
        JScrollPane scroll = new JScrollPane(baris);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        int tinggiBaris = Math.min(baris.getPreferredSize().height, 300);
        scroll.setPreferredSize(new Dimension(580, tinggiBaris));
        isi.add(scroll, BorderLayout.CENTER);

        // ---- tombol bawah ----
        OutlineButton btnBatal = new OutlineButton("Batal");
        SolidButton btnSimpan = new SolidButton("Simpan Pengembalian");
        btnBatal.setPreferredSize(new Dimension(96, 40));
        btnSimpan.setPreferredSize(new Dimension(210, 40));
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombol.setOpaque(false);
        tombol.add(btnBatal);
        tombol.add(btnSimpan);
        JPanel bawah = new JPanel(new BorderLayout());
        bawah.setOpaque(false);
        bawah.setBorder(new EmptyBorder(10, 24, 18, 14));
        bawah.add(tombol, BorderLayout.EAST);
        isi.add(bawah, BorderLayout.SOUTH);

        Map<Integer, Integer> hasil = new LinkedHashMap<>();
        boolean[] disimpan = {false};
        btnBatal.addActionListener(e -> dialog.dispose());
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        btnSimpan.addActionListener(e -> {
            for (Map.Entry<Integer, KondisiToggle> entry : fields.entrySet()) {
                hasil.put(entry.getKey(), entry.getValue().getTerpilih().getIdKondisi());
            }
            disimpan[0] = true;
            dialog.dispose();
        });

        dialog.setContentPane(isi);
        dialog.pack();
        dialog.setLocationRelativeTo(pemilik);
        dialog.setVisible(true); // blocking sampai ditutup
        pulihkan.run();
        return disimpan[0] ? hasil : null;
    }

    /** Meredupkan halaman di belakang popup (sama seperti di PengajuanAdminPanel). */
    private Runnable redupkan() {
        JRootPane root = SwingUtilities.getRootPane(this);
        if (root == null) return () -> { };
        Component glassLama = root.getGlassPane();
        JComponent redup = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(250, 255, 234, 205));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        redup.addMouseListener(new MouseAdapter() { }); // telan klik di belakang popup
        root.setGlassPane(redup);
        redup.setVisible(true);
        return () -> {
            redup.setVisible(false);
            root.setGlassPane(glassLama);
        };
    }

    // =====================================================================
    //  KOMPONEN UI KECIL
    // =====================================================================

    /** Card putih melengkung dengan garis aksen warna status di sisi kiri dan bayangan tipis. */
    private static class RoundedCard extends JPanel {
        private static final int RADIUS = 20;
        private static final int SHADOW = 3;
        private final Color aksen;

        RoundedCard(LayoutManager lm, Color aksen) {
            super(lm);
            this.aksen = aksen;
            setOpaque(false);
        }

        @Override
        public Insets getInsets() {
            Insets in = super.getInsets();
            return new Insets(in.top, in.left, in.bottom + SHADOW, in.right);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight() - SHADOW;
            // bayangan tipis
            g2.setColor(new Color(0x56, 0x63, 0x25, 28));
            g2.fill(new RoundRectangle2D.Double(1, SHADOW, w - 2, h, RADIUS, RADIUS));
            // badan card
            RoundRectangle2D.Double bentuk = new RoundRectangle2D.Double(0, 0, w, h, RADIUS, RADIUS);
            g2.setColor(Color.WHITE);
            g2.fill(bentuk);
            // garis aksen kiri, dipotong mengikuti lengkung card
            Shape lama = g2.getClip();
            g2.clip(bentuk);
            g2.setColor(aksen);
            g2.fillRect(0, 0, 8, h);
            g2.setClip(lama);
            // garis tepi
            g2.setColor(GARIS_CARD);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new RoundRectangle2D.Double(0.75, 0.75, w - 1.5, h - 1.5, RADIUS, RADIUS));
            g2.dispose();
        }
    }

    /** Label berbentuk pil (nama unit, badge ID, status batas kembali). */
    private static class Chip extends JComponent {
        private final String teks;
        private final Color bg, fg;
        private final boolean tebal;

        Chip(String teks, Color bg, Color fg, boolean tebal) {
            this.teks = teks;
            this.bg = bg;
            this.fg = fg;
            this.tebal = tebal;
            setOpaque(false);
            Font f = Theme.font(tebal ? Font.BOLD : Font.PLAIN, 15);
            setFont(f);
            FontMetrics fm = getFontMetrics(f);
            setPreferredSize(new Dimension(fm.stringWidth(teks) + 26, 30));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));
            if (!tebal) { // chip unit diberi garis tipis supaya terlihat di atas putih
                g2.setColor(GARIS_CARD);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new RoundRectangle2D.Double(0.6, 0.6, w - 1.2, h - 1.2, h, h));
            }
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(fg);
            g2.drawString(teks, (w - fm.stringWidth(teks)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Pilihan kondisi berupa dua segmen (Baik / Rusak); hijau untuk Baik, merah untuk Rusak. */
    private static class KondisiToggle extends JComponent {
        private static final int LEBAR_SEGMEN = 100;
        private static final int TINGGI = 38;
        private final List<KondisiBarang> opsi;
        private int terpilih = 0;

        KondisiToggle(List<KondisiBarang> opsi) {
            this.opsi = opsi;
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(LEBAR_SEGMEN * opsi.size() + 8, TINGGI + 8));
            addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    int i = (e.getX() - 4) / LEBAR_SEGMEN;
                    if (e.getX() >= 4 && i >= 0 && i < KondisiToggle.this.opsi.size()) {
                        terpilih = i;
                        repaint();
                    }
                }
            });
        }

        KondisiBarang getTerpilih() { return opsi.get(terpilih); }

        private static Color warna(KondisiBarang k) {
            return k.getJenisKondisi() != null && k.getJenisKondisi().toLowerCase().contains("rusak") ? MERAH : HIJAU;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            int top = (h - TINGGI) / 2;
            g2.setColor(FIELD_BG);
            g2.fill(new RoundRectangle2D.Double(0, top, w, TINGGI + 0, TINGGI, TINGGI));
            g2.setFont(Theme.font(Font.BOLD, 16));
            FontMetrics fm = g2.getFontMetrics();
            for (int i = 0; i < opsi.size(); i++) {
                int x = 4 + i * LEBAR_SEGMEN;
                boolean aktif = i == terpilih;
                if (aktif) {
                    g2.setColor(warna(opsi.get(i)));
                    g2.fill(new RoundRectangle2D.Double(x, top + 4, LEBAR_SEGMEN, TINGGI - 8, TINGGI, TINGGI));
                }
                g2.setColor(aktif ? Color.WHITE : new Color(0x7A, 0x7A, 0x7A));
                String t = opsi.get(i).getJenisKondisi();
                g2.drawString(t, x + (LEBAR_SEGMEN - fm.stringWidth(t)) / 2,
                        top + (TINGGI - fm.getHeight()) / 2 + fm.getAscent());
            }
            g2.dispose();
        }
    }

    private static class RoundedPanel extends JPanel {
        private final Color fill, stroke;
        private final int strokeW, radius;

        RoundedPanel(LayoutManager lm, Color fill, Color stroke, int strokeW, int radius) {
            super(lm);
            this.fill = fill;
            this.stroke = stroke;
            this.strokeW = strokeW;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), radius, radius));
            g2.dispose();
        }

        @Override
        protected void paintChildren(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.clip(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), radius, radius));
            super.paintChildren(g2);
            g2.dispose();
        }

        @Override
        public void paint(Graphics g) {
            super.paint(g);
            if (stroke == null || strokeW <= 0) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(stroke);
            g2.setStroke(new BasicStroke(strokeW));
            double o = strokeW / 2.0;
            g2.draw(new RoundRectangle2D.Double(o, o, getWidth() - strokeW, getHeight() - strokeW, radius, radius));
            g2.dispose();
        }
    }

    /** Tombol pil hijau tua solid (aksi utama). */
    private static class SolidButton extends JButton {
        SolidButton(String teks) {
            super(teks);
            setFont(Theme.font(Font.BOLD, 16));
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setMargin(new Insets(0, 0, 0, 0));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color warna = !isEnabled() ? new Color(0xB5, 0xBD, 0x9E)
                    : getModel().isPressed() ? Theme.TITLE_GREEN.darker()
                    : getModel().isRollover() ? Theme.TITLE_GREEN : Theme.OLIVE;
            g2.setColor(warna);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Tombol pil krem dengan garis hijau (Batal). */
    private static class OutlineButton extends JButton {
        OutlineButton(String teks) {
            super(teks);
            setFont(Theme.font(Font.BOLD, 15));
            setForeground(Theme.TITLE_GREEN);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setMargin(new Insets(0, 0, 0, 0));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getModel().isRollover() ? new Color(0xE6, 0xEE, 0xCF) : TOMBOL_BG);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            g2.setColor(Theme.TITLE_GREEN);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, getHeight(), getHeight()));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class SlimScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = new Color(0xC9, 0xD4, 0xB6);
            trackColor = Theme.CREAM;
        }

        @Override protected JButton createDecreaseButton(int o) { return nolButton(); }
        @Override protected JButton createIncreaseButton(int o) { return nolButton(); }

        private JButton nolButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(trackColor);
            g.fillRect(r.x, r.y, r.width, r.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(thumbColor);
            g2.fill(new RoundRectangle2D.Double(r.x + 1, r.y + 2, r.width - 2, r.height - 4, 8, 8));
            g2.dispose();
        }
    }
}