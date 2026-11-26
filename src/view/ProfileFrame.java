package view;

import model.User;
import model.DetailRiwayat;
import model.HasilHalaman;
import model.RiwayatMahasiswa;
import service.RiwayatService;
import service.SesiPengguna;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.time.format.DateTimeFormatter;

// Halaman Profile: sapaan pengguna + Riwayat Peminjaman.
// Navbar memakai NavbarPanel yang sudah ada (tidak diduplikasi).
//
// Riwayat pengajuan dimuat berdasarkan sesi mahasiswa aktif.
public class ProfileFrame extends JFrame {

    private static final Color LINE          = new Color(0x2B, 0x2B, 0x2B);
    private static final Color HIJAU         = new Color(0x6C, 0xC3, 0x2B);
    private static final Color MERAH         = new Color(0xFF, 0x4D, 0x4D);
    private static final Color ORANYE        = new Color(0xFF, 0xB7, 0x4D);
    private static final Color UNGU          = new Color(0xE0, 0xA8, 0xF0);
    private static final Color TOMBOL_DETAIL = new Color(0xC9, 0xD4, 0xB6);
    private static final Color TEKS_DETAIL   = new Color(0x7B, 0x8A, 0x5C);
    private static final Color PLACEHOLDER   = new Color(0xF0, 0xF0, 0xF0);
    private static final Color PANAH         = new Color(0xC9, 0xD4, 0xB6);

    private static final String[] KOLOM = {
            "Tanggal Pinjam", "Tanggal Kembali", "Nama Alat", "Jumlah", "Status", "Aksi"
    };
    private static final int KOL_AKSI = 5;
    private static final int ROW_HEIGHT = 96;

    private final List<Riwayat> semuaRiwayat = new ArrayList<>();
    private final RiwayatModel model = new RiwayatModel();
    private final RiwayatService riwayatService = new RiwayatService();
    private final JLabel lblKeadaan = new JLabel(" ");
    private final JLabel lblHalaman = new JLabel("Halaman 1");
    private PanahButton tombolSebelumnya, tombolBerikutnya;
    private int halaman = 1, jumlahHalaman = 1;
    private static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("d/M/uuuu");
    private JTable tabel;

    public ProfileFrame() {
        super("EquipMate - Profile");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CREAM);
        root.add(new NavbarPanel(), BorderLayout.NORTH);   // navbar lama
        root.add(buatKonten(), BorderLayout.CENTER);
        setContentPane(root);

        setSize(1280, 800);
        setLocationRelativeTo(null);
        muatHalaman();
    }

    // =====================================================================
    //  Data sesi mahasiswa
    // =====================================================================
    private void muatHalaman() {
        lblKeadaan.setText("Memuat riwayat...");
        tombolSebelumnya.setEnabled(false);
        tombolBerikutnya.setEnabled(false);
        new SwingWorker<HasilHalaman<RiwayatMahasiswa>, Void>() {
            @Override protected HasilHalaman<RiwayatMahasiswa> doInBackground() {
                return riwayatService.getRiwayatSaya(halaman);
            }
            @Override protected void done() {
                try {
                    HasilHalaman<RiwayatMahasiswa> hasil = get();
                    semuaRiwayat.clear();
                    for (RiwayatMahasiswa r : hasil.getData()) semuaRiwayat.add(dariModel(r));
                    model.setData(semuaRiwayat);
                    jumlahHalaman = hasil.getJumlahHalaman(RiwayatService.UKURAN_HALAMAN);
                    lblHalaman.setText("Halaman " + halaman + " dari " + jumlahHalaman);
                    lblKeadaan.setText(hasil.getData().isEmpty() ? "Belum ada pengajuan." : " ");
                } catch (Exception e) {
                    Throwable t = e;
                    while (t.getCause() != null) t = t.getCause();
                    if (t instanceof IllegalStateException) {
                        JOptionPane.showMessageDialog(ProfileFrame.this, "Sesi tidak valid. Silakan login kembali.", "Sesi berakhir", JOptionPane.WARNING_MESSAGE);
                        SesiPengguna.akhiri();
                        new LoginFrame().setVisible(true);
                        dispose();
                    } else if (t instanceof IllegalArgumentException || t instanceof IllegalStateException) {
                        lblKeadaan.setText("Riwayat gagal dimuat: " + t.getMessage());
                    } else lblKeadaan.setText("Riwayat gagal dimuat. Periksa koneksi database.");
                } finally {
                    tombolSebelumnya.setEnabled(halaman > 1);
                    tombolBerikutnya.setEnabled(halaman < jumlahHalaman);
                }
            }
        }.execute();
    }

    private static Riwayat dariModel(RiwayatMahasiswa r) {
        List<String> nama = new ArrayList<>(), kode = new ArrayList<>(), kondisi = new ArrayList<>();
        for (DetailRiwayat d : r.getUnit()) {
            nama.add(d.getNama()); kode.add(d.getKode());
            kondisi.add(d.getKode() + ": " + (d.getKondisi() == null ? "-" : d.getKondisi()));
        }
        BufferedImage gambar = r.getUnit().isEmpty() ? null : GambarInventaris.decode(r.getUnit().get(0).getGambar());
        return new Riwayat(tanggal(r.getTanggalPinjam()), tanggal(r.getTanggalKembali()),
                nama.isEmpty() ? "-" : String.join(", ", nama), String.join(", ", kode),
                kondisi.isEmpty() ? "-" : String.join("; ", kondisi), r.getUnit().size(),
                r.getStatus(), SesiPengguna.getPengguna().getNamaLengkap(), r.getAlasanPenolakan(), gambar);
    }

    private static String tanggal(java.time.LocalDate d) { return d == null ? "-" : FORMAT_TANGGAL.format(d); }

    // Dipanggil saat tombol "Lihat detail" diklik untuk menampilkan popup detail peminjaman.
    protected void lihatDetail(Riwayat r) {
        tampilkanDetail(r);
    }

    protected void halamanSebelumnya() { if (halaman > 1) { halaman--; muatHalaman(); } }
    protected void halamanBerikutnya() { if (halaman < jumlahHalaman) { halaman++; muatHalaman(); } }

    // =====================================================================
    //  LAYOUT
    // =====================================================================
    private JComponent buatKonten() {
        JPanel konten = new JPanel(new BorderLayout());
        konten.setOpaque(false);
        konten.setBorder(new EmptyBorder(16, 24, 14, 24));

        // --- sapaan ---
        User user = SesiPengguna.getPengguna();
        String nama = user != null ? user.getNamaLengkap() : "Mahasiswa";
        String peran = user != null
                ? (user.getTipeAkun() + " - " + user.getJabatan()).toUpperCase()
                : "MAHASISWA";

        JPanel atas = new JPanel();
        atas.setOpaque(false);
        atas.setLayout(new BoxLayout(atas, BoxLayout.Y_AXIS));
        atas.setBorder(new EmptyBorder(0, 6, 12, 0));

        JLabel hi = new JLabel("Hi, " + nama + "!");
        hi.putClientProperty("html.disable", Boolean.TRUE);
        hi.setFont(Theme.font(Font.BOLD, 40));
        hi.setForeground(Theme.TITLE_GREEN);
        hi.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblPeran = new JLabel(peran);
        lblPeran.putClientProperty("html.disable", Boolean.TRUE);
        lblPeran.setFont(Theme.font(Font.PLAIN, 20));
        lblPeran.setForeground(Theme.TITLE_GREEN);
        lblPeran.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel riwayat = new JLabel("Riwayat Peminjaman:");
        riwayat.setFont(Theme.font(Font.PLAIN, 20));
        riwayat.setForeground(Theme.TITLE_GREEN);
        riwayat.setAlignmentX(Component.LEFT_ALIGNMENT);

        atas.add(hi);
        atas.add(Box.createVerticalStrut(2));
        atas.add(lblPeran);
        atas.add(Box.createVerticalStrut(8));
        atas.add(riwayat);
        lblKeadaan.setForeground(Theme.TITLE_GREEN);
        atas.add(lblKeadaan);
        konten.add(atas, BorderLayout.NORTH);

        konten.add(buatTabel(), BorderLayout.CENTER);
        konten.add(buatPanah(), BorderLayout.SOUTH);
        return konten;
    }

    private JComponent buatPanah() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 8, 0, 0));
        tombolSebelumnya = new PanahButton(true);
        tombolBerikutnya = new PanahButton(false);
        tombolSebelumnya.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { if (tombolSebelumnya.isEnabled()) halamanSebelumnya(); } });
        tombolBerikutnya.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { if (tombolBerikutnya.isEnabled()) halamanBerikutnya(); } });
        p.add(tombolSebelumnya);
        p.add(lblHalaman);
        p.add(tombolBerikutnya);
        return p;
    }

    private JComponent buatTabel() {
        tabel = new JTable(model) {
            // gambar baris kosong supaya grid tetap penuh seperti desain
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int rh = getRowHeight();
                int mulai = getRowCount() * rh;
                g.setColor(getGridColor());
                for (int i = getRowCount(); i * rh < getHeight(); i++) {
                    int y = (i + 1) * rh - 1;
                    g.drawLine(0, y, getWidth(), y);
                }
                int x = 0;
                TableColumnModel cm = getColumnModel();
                for (int c = 0; c < cm.getColumnCount() - 1; c++) {
                    x += cm.getColumn(c).getWidth();
                    g.drawLine(x - 1, mulai, x - 1, getHeight());
                }
                g.setColor(getBackground());
                g.fillRect(getWidth() - 1, 0, 1, getHeight());
            }
        };
        tabel.setRowHeight(ROW_HEIGHT);
        tabel.setBackground(Theme.CREAM);
        tabel.setOpaque(true);
        tabel.setGridColor(LINE);
        tabel.setShowGrid(true);
        tabel.setIntercellSpacing(new Dimension(1, 1));
        tabel.setRowSelectionAllowed(false);
        tabel.setFocusable(false);
        tabel.setFillsViewportHeight(true);
        tabel.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabel.setDefaultRenderer(Object.class, new RiwayatRenderer());

        int[] lebar = {240, 200, 520, 150, 190, 170};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }

        JTableHeader header = tabel.getTableHeader();
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);
        header.setPreferredSize(new Dimension(0, 60));
        header.setDefaultRenderer(new HeaderRenderer());

        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                int col = tabel.columnAtPoint(e.getPoint());
                if (row >= 0 && col == KOL_AKSI) lihatDetail(model.get(row));
            }
        });
        tabel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                int col = tabel.columnAtPoint(e.getPoint());
                tabel.setCursor(Cursor.getPredefinedCursor(
                        row >= 0 && col == KOL_AKSI ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        });

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(null);
        scroll.setColumnHeaderView(header);
        scroll.setOpaque(false);
        scroll.getViewport().setBackground(Theme.CREAM);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        RoundedPanel kotak = new RoundedPanel(new BorderLayout(), Theme.CREAM, Theme.OLIVE, 2, 22);
        kotak.setBorder(new EmptyBorder(2, 2, 2, 2));
        kotak.add(scroll, BorderLayout.CENTER);
        return kotak;
    }

    // =====================================================================
    //  POPUP DETAIL PEMINJAMAN
    //  Disetujui / Menunggu / Dipinjam -> tanpa alasan. Ditolak -> + Alasan penolakan.
    // =====================================================================
    private void tampilkanDetail(Riwayat r) {
        JRootPane root = getRootPane();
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

        JDialog dialog = new JDialog(this, true);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        RoundedPanel isi = new RoundedPanel(new BorderLayout(), Color.WHITE, Theme.TITLE_GREEN, 3, 18);
        isi.setBorder(new EmptyBorder(22, 30, 20, 30));

        // --- header (tengah): judul, placeholder gambar, nama alat ---
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));

        JLabel judul = new JLabel("Detail peminjaman");
        judul.setFont(Theme.font(Font.BOLD, 28));
        judul.setForeground(Theme.TITLE_GREEN);
        judul.setAlignmentX(Component.CENTER_ALIGNMENT);

        JComponent gambar = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(PLACEHOLDER);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 6, 6));
                GambarInventaris.gambar(g2, r.gambar, 4, 4, getWidth() - 8, getHeight() - 8);
                g2.dispose();
            }
        };
        Dimension ukuranGambar = new Dimension(150, 100);
        gambar.setPreferredSize(ukuranGambar);
        gambar.setMaximumSize(ukuranGambar);
        gambar.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel namaAlat = new JLabel(r.namaAlat);
        namaAlat.putClientProperty("html.disable", Boolean.TRUE);
        namaAlat.setFont(Theme.font(Font.BOLD, 20));
        namaAlat.setForeground(Theme.TITLE_GREEN);
        namaAlat.setAlignmentX(Component.CENTER_ALIGNMENT);

        head.add(judul);
        head.add(Box.createVerticalStrut(12));
        head.add(gambar);
        head.add(Box.createVerticalStrut(12));
        head.add(namaAlat);
        head.add(Box.createVerticalStrut(14));
        isi.add(head, BorderLayout.NORTH);

        // --- form (rata kiri, read-only) ---
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        tambahBaris(form, "Nama", r.namaPeminjam, false);
        tambahBaris(form, "Unit dan kondisi", r.kode + " — " + r.kondisi, true);
        tambahBaris(form, "Tanggal Pinjam", r.tglPinjam, false);
        tambahBaris(form, "Tanggal Kembali", r.tglKembali, false);
        tambahBaris(form, "Status", "Dipinjam".equals(r.status) ? "Sedang dipinjam" : r.status, false);
        if ("Ditolak".equals(r.status)) {
            String alasan = r.alasanPenolakan != null && !r.alasanPenolakan.trim().isEmpty()
                    ? r.alasanPenolakan : "-";
            tambahBaris(form, "Alasan penolakan", alasan, true);
        }
        isi.add(form, BorderLayout.CENTER);

        // --- tombol Kembali ---
        JButton kembali = new JButton("Kembali") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? new Color(0xE6, 0xEE, 0xCF) : new Color(0xF6, 0xFF, 0xDD));
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
                g2.setColor(Theme.TITLE_GREEN);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, getHeight(), getHeight()));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        kembali.setFont(Theme.font(Font.BOLD, 15));
        kembali.setForeground(Theme.TITLE_GREEN);
        kembali.setContentAreaFilled(false);
        kembali.setBorderPainted(false);
        kembali.setFocusPainted(false);
        kembali.setOpaque(false);
        kembali.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        kembali.setPreferredSize(new Dimension(100, 40));
        kembali.addActionListener(e -> dialog.dispose());

        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bawah.setOpaque(false);
        bawah.setBorder(new EmptyBorder(14, 0, 0, 0));
        bawah.add(kembali);
        isi.add(bawah, BorderLayout.SOUTH);

        dialog.setContentPane(isi);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setSize(460, dialog.getHeight());
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true); // blocking sampai ditutup

        redup.setVisible(false);
        root.setGlassPane(glassLama);
    }

    // Satu baris form read-only: label tebal + kotak abu-abu berisi teks.
    private void tambahBaris(JPanel form, String label, String nilai, boolean banyakBaris) {
        JLabel l = new JLabel(label);
        l.setFont(Theme.font(Font.BOLD, 16));
        l.setForeground(Theme.TITLE_GREEN);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(new EmptyBorder(0, 2, 5, 0));
        form.add(l);

        RoundedPanel kotak = new RoundedPanel(new BorderLayout(), PLACEHOLDER, null, 0, 8);
        kotak.setBorder(new EmptyBorder(banyakBaris ? 10 : 0, 12, banyakBaris ? 10 : 0, 12));
        kotak.setAlignmentX(Component.LEFT_ALIGNMENT);
        int tinggi = banyakBaris ? 76 : 40;
        kotak.setPreferredSize(new Dimension(0, tinggi));
        kotak.setMaximumSize(new Dimension(Integer.MAX_VALUE, tinggi));

        if (banyakBaris) {
            JTextArea area = new JTextArea(nilai);
            area.setEditable(false);
            area.setFocusable(false);
            area.setOpaque(false);
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setBorder(null);
            area.setFont(Theme.font(Font.PLAIN, 15));
            area.setForeground(new Color(0x22, 0x22, 0x22));
            kotak.add(area, BorderLayout.CENTER);
        } else {
            JLabel isi = new JLabel(nilai);
            isi.putClientProperty("html.disable", Boolean.TRUE);
            isi.setFont(Theme.font(Font.PLAIN, 15));
            isi.setForeground(new Color(0x22, 0x22, 0x22));
            kotak.add(isi, BorderLayout.CENTER);
        }
        form.add(kotak);
        form.add(Box.createVerticalStrut(10));
    }

    private static Color warnaStatus(String status) {
        switch (status) {
            case "Disetujui":
            case "Selesai":   return HIJAU;
            case "Ditolak":   return MERAH;
            case "Menunggu":  return ORANYE;
            default:          return UNGU; // Dipinjam
        }
    }

    // =====================================================================
    //  MODEL
    // =====================================================================
    // Satu baris pengajuan beserta unit-unitnya.
    protected static class Riwayat {
        final String tglPinjam, tglKembali, namaAlat, kode, kondisi, status, namaPeminjam, alasanPenolakan;
        final int jumlah;
        final BufferedImage gambar;

        Riwayat(String tglPinjam, String tglKembali, String namaAlat, String kode,
                String kondisi, int jumlah, String status, String namaPeminjam, String alasanPenolakan, BufferedImage gambar) {
            this.namaPeminjam = namaPeminjam;
            this.alasanPenolakan = alasanPenolakan;
            this.tglPinjam = tglPinjam;
            this.tglKembali = tglKembali;
            this.namaAlat = namaAlat;
            this.kode = kode;
            this.kondisi = kondisi;
            this.jumlah = jumlah;
            this.status = status;
            this.gambar = gambar;
        }
    }

    private static class RiwayatModel extends AbstractTableModel {
        private List<Riwayat> data = new ArrayList<>();

        void setData(List<Riwayat> baru) {
            data = new ArrayList<>(baru);
            fireTableDataChanged();
        }

        Riwayat get(int row) { return data.get(row); }

        @Override public int getRowCount() { return data.size(); }
        @Override public int getColumnCount() { return KOLOM.length; }
        @Override public String getColumnName(int c) { return KOLOM[c]; }
        @Override public Object getValueAt(int r, int c) { return data.get(r); }
        @Override public boolean isCellEditable(int r, int c) { return false; }
    }

    // =====================================================================
    //  RENDERER
    // =====================================================================
    private static class HeaderRenderer implements TableCellRenderer {
        private final JLabel label = new JLabel("", SwingConstants.CENTER);

        HeaderRenderer() {
            label.setOpaque(true);
            label.setBackground(Theme.CREAM);
            label.setForeground(Theme.TITLE_GREEN);
            label.setFont(Theme.font(Font.BOLD, 19));
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int row, int col) {
            label.setText(String.valueOf(v));
            int kanan = col == t.getColumnCount() - 1 ? 0 : 1;
            label.setBorder(BorderFactory.createMatteBorder(0, 0, 1, kanan, LINE));
            return label;
        }
    }

    private static class RiwayatRenderer implements TableCellRenderer {
        private final JLabel label = new JLabel("", SwingConstants.CENTER);
        private final NamaAlatCell namaCell = new NamaAlatCell();
        private final Pill pill = new Pill();

        RiwayatRenderer() {
            label.setOpaque(false);
            label.putClientProperty("html.disable", Boolean.TRUE);
            label.setForeground(Theme.TITLE_GREEN);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int row, int col) {
            Riwayat r = (Riwayat) v;
            switch (col) {
                case 0: return teks(r.tglPinjam, 24);
                case 1: return teks(r.tglKembali, 24);
                case 2:
                    namaCell.set(r);
                    return namaCell;
                case 3: return teks(r.jumlah + " unit", 22);
                case 4:
                    pill.set(r.status, warnaStatus(r.status), Color.WHITE, 120, 16);
                    return pill;
                default:
                    pill.set("Lihat detail", TOMBOL_DETAIL, TEKS_DETAIL, 116, 18);
                    return pill;
            }
        }

        private JLabel teks(String t, int size) {
            label.setText(t);
            label.setFont(Theme.font(Font.PLAIN, size));
            return label;
        }
    }

    // Sel "Nama Alat": placeholder gambar (ukuran tetap) + nama + kode + kondisi.
    private static class NamaAlatCell extends JPanel {
        private final JLabel nama = new JLabel();
        private final JLabel kode = new JLabel();
        private final JLabel kondisi = new JLabel();
        private BufferedImage gambarData;

        NamaAlatCell() {
            super(new BorderLayout(12, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(0, 20, 0, 6));

            JComponent gambar = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(PLACEHOLDER);
                    g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 6, 6));
                    GambarInventaris.gambar(g2, gambarData, 3, 3, getWidth() - 6, getHeight() - 6);
                    g2.dispose();
                }
            };
            gambar.setPreferredSize(new Dimension(96, 64));
            JPanel wrapGambar = new JPanel(new GridBagLayout());
            wrapGambar.setOpaque(false);
            wrapGambar.add(gambar);
            add(wrapGambar, BorderLayout.WEST);

            nama.setFont(Theme.font(Font.BOLD, 18));
            kode.setFont(Theme.font(Font.PLAIN, 12));
            kondisi.setFont(Theme.font(Font.PLAIN, 12));
            for (JLabel l : new JLabel[]{nama, kode, kondisi}) {
                l.setForeground(Theme.TITLE_GREEN);
                l.putClientProperty("html.disable", Boolean.TRUE);
                l.setAlignmentX(Component.LEFT_ALIGNMENT);
            }

            JPanel teks = new JPanel();
            teks.setOpaque(false);
            teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
            teks.add(Box.createVerticalGlue());
            teks.add(nama);
            teks.add(Box.createVerticalStrut(4));
            teks.add(kode);
            teks.add(kondisi);
            teks.add(Box.createVerticalGlue());
            add(teks, BorderLayout.CENTER);
        }

        void set(Riwayat r) {
            gambarData = r.gambar;
            repaint();
            nama.setText(r.namaAlat);
            kode.setText("Kode: " + r.kode);
            kondisi.setText("Kondisi: " + r.kondisi);
        }
    }

    // Pil berwarna (badge status & tombol Lihat detail).
    private static class Pill extends JComponent {
        private String teks = "";
        private Color bg = Color.GRAY, fg = Color.WHITE;
        private int lebarMin, fontSize = 16;

        void set(String teks, Color bg, Color fg, int lebarMin, int fontSize) {
            this.teks = teks;
            this.bg = bg;
            this.fg = fg;
            this.lebarMin = lebarMin;
            this.fontSize = fontSize;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(Theme.font(Font.PLAIN, fontSize));
            FontMetrics fm = g2.getFontMetrics();
            int w = Math.min(Math.max(lebarMin, fm.stringWidth(teks) + 36), getWidth() - 8);
            int h = Math.min(getHeight() - 4, fontSize + 20);
            int x = (getWidth() - w) / 2, y = (getHeight() - h) / 2;
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(x, y, w, h, 12, 12));
            g2.setColor(fg);
            g2.drawString(teks, x + (w - fm.stringWidth(teks)) / 2, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    // =====================================================================
    //  KOMPONEN KECIL
    // =====================================================================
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
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(stroke);
            g2.setStroke(new BasicStroke(strokeW));
            double o = strokeW / 2.0;
            g2.draw(new RoundRectangle2D.Double(o, o, getWidth() - strokeW, getHeight() - strokeW, radius, radius));
            g2.dispose();
        }
    }

    // Tombol panah bulat untuk pagination.
    private static class PanahButton extends JComponent {
        private final boolean kiri;

        PanahButton(boolean kiri) {
            this.kiri = kiri;
            setPreferredSize(new Dimension(46, 46));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int s = Math.min(getWidth(), getHeight());
            g2.setColor(isEnabled() ? PANAH : Theme.SAGE);
            g2.fill(new Ellipse2D.Double(0, 0, s, s));
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double cx = s / 2.0, cy = s / 2.0, a = s * 0.13;
            Path2D p = new Path2D.Double();
            if (kiri) {
                p.moveTo(cx + a * 0.6, cy - a * 1.4);
                p.lineTo(cx - a * 0.8, cy);
                p.lineTo(cx + a * 0.6, cy + a * 1.4);
            } else {
                p.moveTo(cx - a * 0.6, cy - a * 1.4);
                p.lineTo(cx + a * 0.8, cy);
                p.lineTo(cx - a * 0.6, cy + a * 1.4);
            }
            g2.draw(p);
            g2.dispose();
        }
    }
}
