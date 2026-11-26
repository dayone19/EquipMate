package view;

import model.Admin;
import model.DetailPengajuan;
import model.PengajuanPeminjaman;
import service.PeminjamanService;
import service.PengajuanService;
import service.SesiPengguna;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

// Menampilkan daftar pengajuan peminjaman mahasiswa yang dapat dikelola oleh admin.
// Admin dapat menyetujui, menolak, melihat detail, mencari, dan memfilter pengajuan.
public class PengajuanAdminPanel extends JPanel {

    // ===== Warna =====
    private static final Color LINE          = new Color(0x2B, 0x2B, 0x2B);
    private static final Color HIJAU         = new Color(0x6C, 0xC3, 0x2B);
    private static final Color MERAH         = new Color(0xFF, 0x4D, 0x4D);
    private static final Color ORANYE        = new Color(0xFF, 0xB7, 0x4D);
    private static final Color UNGU          = new Color(0xE0, 0xA8, 0xF0);
    private static final Color TOMBOL_DETAIL = new Color(0xC9, 0xD4, 0xB6);
    private static final Color TEKS_DETAIL   = new Color(0x7B, 0x8A, 0x5C);
    private static final Color FIELD_BG      = new Color(0xF0, 0xF0, 0xF0);
    private static final Color HINT          = new Color(0x9A, 0x9A, 0x9A);
    private static final Color TOMBOL_BG     = new Color(0xF6, 0xFF, 0xDD);
    private static final Color TEKS_GELAP    = new Color(0x22, 0x22, 0x22);

    // Menentukan nama kolom yang ditampilkan pada tabel pengajuan.
    private static final String[] KOLOM = {
            "Tanggal Pengajuan", "Nama Peminjam", "Nama Alat",
            "Tanggal Pinjam", "Tanggal Kembali", "Status", "Aksi"
    };
    private static final int KOL_AKSI = 6;
    private static final int ROW_HEIGHT = 88;

    // Menentukan ukuran dan jarak tombol pada kolom Aksi.
    // Nilai ini digunakan untuk menggambar tombol sekaligus mendeteksi klik.
    private static final int BTN_W = 70, BTN_H = 32, BTN_GAP = 8, DETAIL_W = 124;

    // Konstanta status digunakan agar penulisan dan pemeriksaan status konsisten.
    private static final String SEMUA_STATUS = "Semua status";
    private static final String ST_MENUNGGU = "Menunggu";
    private static final String ST_DISETUJUI = "Disetujui";
    private static final String ST_DITOLAK = "Ditolak";
    private static final String ST_DIPINJAM = "Sedang dipinjam";
    private static final List<String> PILIHAN_STATUS =
            Arrays.asList(SEMUA_STATUS, ST_MENUNGGU, ST_DISETUJUI, ST_DITOLAK, ST_DIPINJAM);

    // Menyimpan seluruh data pengajuan, model tabel, dan service untuk proses bisnis.
    private final List<Pengajuan> semua = new ArrayList<>();
    private final PengajuanModel model = new PengajuanModel();
    private final PengajuanService pengajuanService = new PengajuanService();
    private final PeminjamanService peminjamanService = new PeminjamanService();
    private JTable tabel;
    private String filterStatus = SEMUA_STATUS;
    private String kataKunci = "";

    public PengajuanAdminPanel() {
        super(new BorderLayout());
        setBackground(Theme.CREAM);

        add(new NavbarPanel(true), BorderLayout.NORTH); // Menampilkan navbar dalam mode admin.
        add(buatKonten(), BorderLayout.CENTER);
        refreshData(); // Memuat data pengajuan ketika halaman pertama kali dibuka.
    }

    // =====================================================================
    //  PENGAMBILAN DATA DARI DATABASE
    // =====================================================================

    // Mengambil daftar pengajuan melalui PengajuanService menggunakan SwingWorker
    // agar proses database tidak menghambat respons tampilan aplikasi.
    private void muatDataDatabase() {
        new SwingWorker<List<Pengajuan>, Void>() {
            @Override
            protected List<Pengajuan> doInBackground() {
                List<Pengajuan> rows = new ArrayList<>();
                DateTimeFormatter fmt = DateTimeFormatter.ofPattern("d/M/uuuu");

                for (PengajuanPeminjaman p : pengajuanService.getDaftarPengajuan()) {
                    List<String> namaUnit = new ArrayList<>();
                    BufferedImage gambar = p.getDaftarDetail().isEmpty() ? null
                            : GambarInventaris.decode(p.getDaftarDetail().get(0).getUnit().getGambar());

                    // Mengambil nama setiap unit yang tercatat dalam detail pengajuan.
                    for (DetailPengajuan detail : p.getDaftarDetail()) {
                        if (detail.getUnit() != null) {
                            namaUnit.add(detail.getUnit().getNamaUnit());
                        }
                    }

                    rows.add(new Pengajuan(
                            p.getIdPengajuan(),
                            p.getTanggalPengajuan().format(fmt),
                            p.getMahasiswa().getNamaLengkap(),
                            namaUnit.isEmpty() ? "-" : String.join(", ", namaUnit),
                            p.getTanggalRencanaPinjam().format(fmt),
                            p.getTanggalRencanaKembali().format(fmt),
                            "Disetujui".equalsIgnoreCase(p.getStatus().getNamaStatus())
                                    && "Dipinjam".equalsIgnoreCase(p.getStatusPeminjaman())
                                    ? ST_DIPINJAM : p.getStatus().getNamaStatus(),
                            p.getAlasanPengajuan(),
                            p.getAlasanPenolakan(),
                            gambar
                    ));
                }
                return rows;
            }

            @Override
            protected void done() {
                try {
                    semua.clear();
                    semua.addAll(get());
                    terapkanFilter();
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(
                            PengajuanAdminPanel.this,
                            "Daftar pengajuan tidak dapat dimuat. Periksa koneksi database.",
                            "Kesalahan",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        }.execute();
    }

    // =====================================================================
    //  LAYOUT HALAMAN
    // =====================================================================

    // Menyusun komponen utama halaman, yaitu bagian pencarian, filter,
    // tombol refresh, dan tabel daftar pengajuan.
    private JComponent buatKonten() {
        JPanel konten = new JPanel(new BorderLayout());
        konten.setOpaque(false);
        konten.setBorder(new EmptyBorder(26, 24, 24, 24));

        // Menyusun kolom pencarian dan filter status pada bagian atas halaman.
        JPanel baris = new JPanel(new BorderLayout());
        baris.setOpaque(false);
        baris.setBorder(new EmptyBorder(0, 16, 0, 16));
        baris.setPreferredSize(new Dimension(0, 56));

        JPanel kiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        kiri.setOpaque(false);
        kiri.add(buatSearchBar());
        kiri.add(Box.createHorizontalStrut(18));
        kiri.add(buatFilterStatus());
        baris.add(kiri, BorderLayout.WEST);

        // Tombol refresh digunakan untuk memuat ulang data dari database.
        RefreshButton refresh = new RefreshButton();
        refresh.setPreferredSize(new Dimension(130, 40));
        refresh.addActionListener(e -> refreshData());

        JPanel kanan = new JPanel(new GridBagLayout());
        kanan.setOpaque(false);
        kanan.add(refresh);
        baris.add(kanan, BorderLayout.EAST);

        konten.add(baris, BorderLayout.NORTH);

        // Menempatkan tabel di bagian tengah halaman.
        JPanel wrapTabel = new JPanel(new BorderLayout());
        wrapTabel.setOpaque(false);
        wrapTabel.setBorder(new EmptyBorder(26, 0, 0, 0));
        wrapTabel.add(buatTabel(), BorderLayout.CENTER);
        konten.add(wrapTabel, BorderLayout.CENTER);

        return konten;
    }

    // Membuat kolom pencarian yang memfilter data berdasarkan nama alat.
    private JComponent buatSearchBar() {
        RoundedPanel bar = new RoundedPanel(
                new BorderLayout(10, 0), Theme.CREAM, Theme.OLIVE, 2, 16
        );
        bar.setBorder(new EmptyBorder(0, 14, 0, 14));
        bar.setPreferredSize(new Dimension(540, 56));

        HintField field = new HintField("Cari nama alat...", Theme.font(Font.PLAIN, 20));

        // DocumentListener mendeteksi perubahan teks secara langsung.
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                ubah();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                ubah();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                ubah();
            }

            private void ubah() {
                kataKunci = field.getText().trim().toLowerCase();
                terapkanFilter();
            }
        });

        bar.add(new MagnifierIcon(), BorderLayout.WEST);
        bar.add(field, BorderLayout.CENTER);
        return bar;
    }

    // Membuat dropdown untuk memilih status pengajuan yang ingin ditampilkan.
    private JComponent buatFilterStatus() {
        DropdownField dd = new DropdownField(
                PILIHAN_STATUS,
                SEMUA_STATUS,
                Theme.CREAM,
                Theme.OLIVE,
                Theme.font(Font.PLAIN, 19),
                16,
                pilihan -> {
                    filterStatus = pilihan;
                    terapkanFilter();
                }
        );

        dd.setValue(SEMUA_STATUS);
        dd.setPreferredSize(new Dimension(280, 56));
        return dd;
    }

    // Membuat tabel pengajuan beserta pengaturan tampilan dan interaksi tombolnya.
    private JComponent buatTabel() {
        tabel = new JTable(model) {

            // Menggambar garis tambahan pada baris kosong agar tampilan grid tetap penuh.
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

        // Mengatur tampilan dasar tabel.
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
        tabel.setDefaultRenderer(Object.class, new PengajuanRenderer());

        // Mengatur lebar setiap kolom agar informasi mudah dibaca.
        int[] lebar = {170, 200, 290, 125, 130, 150, 160};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }

        // Mengatur tampilan bagian header tabel.
        JTableHeader header = tabel.getTableHeader();
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);
        header.setPreferredSize(new Dimension(0, 64));
        header.setDefaultRenderer(new HeaderRenderer());

        // Menentukan tindakan berdasarkan baris dan kolom yang diklik pengguna.
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                int col = tabel.columnAtPoint(e.getPoint());

                if (row < 0) return;

                Pengajuan p = model.get(row);

                if (col != KOL_AKSI) {
                    // Klik di luar kolom Aksi akan membuka detail pengajuan.
                    // Admin dapat membaca alasan peminjaman sebelum mengambil keputusan.
                    tampilkanDetail(p);
                    return;
                }

                // Memeriksa tombol mana yang diklik berdasarkan posisi mouse.
                switch (tombolDi(e.getPoint(), row, col, p)) {
                    case 1:
                        setujui(p);
                        break;
                    case 2:
                        bukaDialogTolak(p);
                        break;
                    case 3:
                        tampilkanDetail(p);
                        break;
                    default:
                        break;
                }
            }
        });

        // Mengubah kursor menjadi ikon tangan ketika berada di area yang dapat diklik.
        tabel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                int col = tabel.columnAtPoint(e.getPoint());

                boolean bisaKlik = row >= 0 && (col != KOL_AKSI
                        || tombolDi(e.getPoint(), row, col, model.get(row)) != 0);

                tabel.setCursor(Cursor.getPredefinedCursor(
                        bisaKlik ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR
                ));
            }
        });

        // Membungkus tabel dengan scroll pane agar data dapat digulir.
        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(null);
        scroll.setColumnHeaderView(header);
        scroll.setOpaque(false);
        scroll.getViewport().setBackground(Theme.CREAM);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));

        RoundedPanel kotak = new RoundedPanel(
                new BorderLayout(), Theme.CREAM, Theme.OLIVE, 2, 22
        );
        kotak.setBorder(new EmptyBorder(2, 2, 2, 2));
        kotak.add(scroll, BorderLayout.CENTER);

        return kotak;
    }

    // Menentukan tombol yang berada pada posisi klik mouse.
    // Nilai 0 = bukan tombol, 1 = Setuju, 2 = Tolak, 3 = Lihat detail.
    private int tombolDi(Point p, int row, int col, Pengajuan data) {
        Rectangle r = tabel.getCellRect(row, col, false);
        int px = p.x - r.x;
        int py = p.y - r.y;

        if (ST_MENUNGGU.equals(data.status)) {
            if (rectSetuju(r.width, r.height).contains(px, py)) return 1;
            if (rectTolak(r.width, r.height).contains(px, py)) return 2;
            return 0;
        }

        return rectDetail(r.width, r.height).contains(px, py) ? 3 : 0;
    }

    // Menghitung posisi tombol Setuju di tengah kolom Aksi.
    private static Rectangle rectSetuju(int w, int h) {
        return new Rectangle(
                w / 2 - BTN_GAP / 2 - BTN_W,
                (h - BTN_H) / 2,
                BTN_W,
                BTN_H
        );
    }

    // Menghitung posisi tombol Tolak di sebelah tombol Setuju.
    private static Rectangle rectTolak(int w, int h) {
        return new Rectangle(
                w / 2 + BTN_GAP / 2,
                (h - BTN_H) / 2,
                BTN_W,
                BTN_H
        );
    }

    // Menghitung posisi tombol Lihat detail di tengah kolom Aksi.
    private static Rectangle rectDetail(int w, int h) {
        return new Rectangle(
                (w - DETAIL_W) / 2,
                (h - BTN_H) / 2,
                DETAIL_W,
                BTN_H
        );
    }

    // =====================================================================
    //  FILTER, REFRESH, DAN PERSETUJUAN
    // =====================================================================

    // Menyaring data berdasarkan status dan kata kunci pencarian.
    // Hasil penyaringan kemudian dikirim ke model tabel.
    private void terapkanFilter() {
        List<Pengajuan> hasil = new ArrayList<>();

        for (Pengajuan p : semua) {
            if (!SEMUA_STATUS.equals(filterStatus) && !p.status.equals(filterStatus)) {
                continue;
            }

            if (!kataKunci.isEmpty() && !p.namaAlat.toLowerCase().contains(kataKunci)) {
                continue;
            }

            hasil.add(p);
        }

        model.setData(hasil);
    }

    // Memuat ulang daftar pengajuan dari database.
    private void refreshData() {
        muatDataDatabase();
    }

    // Meminta konfirmasi admin sebelum pengajuan disetujui.
    private void setujui(Pengajuan p) {
        int pilihan = JOptionPane.showConfirmDialog(
                SwingUtilities.getWindowAncestor(this),
                "Setujui pengajuan " + p.namaAlat + " dari " + p.namaPeminjam + "?",
                "Setujui Pengajuan",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (pilihan != JOptionPane.YES_OPTION) return;

        prosesKeputusan(p, null, true, null);
    }

    // Menjalankan proses persetujuan atau penolakan melalui PeminjamanService.
    // SwingWorker digunakan agar proses database berjalan di luar Event Dispatch Thread.
    private void prosesKeputusan(Pengajuan p, String alasan, boolean setuju, JLabel errorLabel) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                Admin admin = adminAktif();

                if (setuju) {
                    peminjamanService.setujui(p.id, admin);
                } else {
                    peminjamanService.tolak(p.id, admin, alasan);
                }

                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    refreshData();
                } catch (Exception ex) {
                    String pesan = pesanGalat(ex);

                    if (errorLabel != null) {
                        errorLabel.setText(pesan);
                    } else {
                        JOptionPane.showMessageDialog(
                                PengajuanAdminPanel.this,
                                pesan,
                                "Pengajuan gagal diproses",
                                JOptionPane.ERROR_MESSAGE
                        );
                    }
                }
            }
        }.execute();
    }

    // Memastikan pengguna yang sedang login benar-benar memiliki hak akses sebagai admin.
    private static Admin adminAktif() {
        if (!(SesiPengguna.getPengguna() instanceof Admin)) {
            throw new IllegalArgumentException(
                    "Sesi admin tidak ditemukan. Silakan login kembali."
            );
        }

        return (Admin) SesiPengguna.getPengguna();
    }

    // Mengambil pesan kesalahan utama dari exception yang mungkin dibungkus oleh SwingWorker.
    private static String pesanGalat(Exception e) {
        Throwable cause = e.getCause() == null ? e : e.getCause();

        while (cause.getCause() != null
                && cause instanceof java.util.concurrent.ExecutionException) {
            cause = cause.getCause();
        }

        String pesan = cause.getMessage();

        return pesan == null || pesan.isBlank()
                ? "Terjadi kesalahan saat memproses pengajuan."
                : pesan;
    }

    // =====================================================================
    //  LAPISAN REDUP DI BELAKANG POPUP
    // =====================================================================

    // Meredupkan tampilan window ketika popup dibuka.
    // Runnable yang dikembalikan digunakan untuk mengembalikan tampilan semula.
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

        // Mencegah klik diteruskan ke komponen di belakang popup.
        redup.addMouseListener(new MouseAdapter() { });

        root.setGlassPane(redup);
        redup.setVisible(true);

        return () -> {
            redup.setVisible(false);
            root.setGlassPane(glassLama);
        };
    }

    // =====================================================================
    //  POPUP ALASAN PENOLAKAN
    // =====================================================================

    // Menampilkan dialog untuk mengisi alasan penolakan pengajuan.
    private void bukaDialogTolak(Pengajuan p) {
        Window pemilik = SwingUtilities.getWindowAncestor(this);
        Runnable pulihkan = redupkan();

        JDialog dialog = new JDialog(pemilik, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        RoundedPanel isi = new RoundedPanel(
                new BorderLayout(), Color.WHITE, Theme.TITLE_GREEN, 3, 14
        );

        JLabel judul = new JLabel("Alasan Penolakan");
        judul.setFont(Theme.font(Font.BOLD, 26));
        judul.setForeground(Theme.TITLE_GREEN);
        judul.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, Theme.TITLE_GREEN),
                new EmptyBorder(12, 16, 10, 16)
        ));
        isi.add(judul, BorderLayout.NORTH);

        // Area teks untuk memasukkan alasan penolakan.
        HintTextArea area = new HintTextArea("ketik alasan...");
        area.setFont(Theme.font(Font.PLAIN, 18));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setForeground(TEKS_GELAP);
        area.setCaretColor(Theme.TITLE_GREEN);
        area.setBorder(null);
        area.setOpaque(false);

        JPanel wrapArea = new JPanel(new BorderLayout());
        wrapArea.setOpaque(false);
        wrapArea.setBorder(new EmptyBorder(12, 16, 0, 16));
        wrapArea.add(area, BorderLayout.CENTER);
        isi.add(wrapArea, BorderLayout.CENTER);

        // Label untuk menampilkan pesan validasi atau kesalahan proses.
        JLabel lblError = new JLabel(" ");
        lblError.setFont(Theme.font(Font.PLAIN, 14));
        lblError.setForeground(new Color(0xD3, 0x2F, 0x2F));

        OutlineButton btnBatal = new OutlineButton("Batal");
        OutlineButton btnTolak = new OutlineButton("Tolak");
        btnBatal.setPreferredSize(new Dimension(88, 36));
        btnTolak.setPreferredSize(new Dimension(88, 36));

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        tombol.setOpaque(false);
        tombol.add(btnBatal);
        tombol.add(btnTolak);

        JPanel bawah = new JPanel(new BorderLayout());
        bawah.setOpaque(false);
        bawah.setBorder(new EmptyBorder(8, 16, 14, 12));
        bawah.add(lblError, BorderLayout.WEST);
        bawah.add(tombol, BorderLayout.EAST);
        isi.add(bawah, BorderLayout.SOUTH);

        // Tombol Batal dan tombol Escape digunakan untuk menutup dialog.
        btnBatal.addActionListener(e -> dialog.dispose());

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        // Memvalidasi alasan sebelum menjalankan proses penolakan.
        btnTolak.addActionListener(e -> {
            String alasan = area.getText().trim();

            if (alasan.isEmpty()) {
                lblError.setText("Alasan penolakan wajib diisi.");
                return;
            }

            btnTolak.setEnabled(false);

            // Menyimpan keputusan penolakan melalui service.
            new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() {
                    Admin admin = adminAktif();
                    peminjamanService.tolak(p.id, admin, alasan);
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        dialog.dispose();
                        refreshData();
                    } catch (Exception ex) {
                        btnTolak.setEnabled(true);
                        lblError.setText(pesanGalat(ex));
                    }
                }
            }.execute();
        });

        dialog.setContentPane(isi);
        dialog.setSize(440, 340);

        // Mengatur posisi popup di bagian kanan bawah window utama.
        if (pemilik != null) {
            int x = pemilik.getX() + pemilik.getWidth() - dialog.getWidth() - 24;
            int y = pemilik.getY() + pemilik.getHeight() - dialog.getHeight() - 60;

            dialog.setLocation(
                    Math.max(pemilik.getX(), x),
                    Math.max(pemilik.getY(), y)
            );
        } else {
            dialog.setLocationRelativeTo(null);
        }

        dialog.setVisible(true); // Menunggu sampai dialog ditutup.

        pulihkan.run(); // Mengembalikan tampilan window setelah popup ditutup.
    }

    // =====================================================================
    //  POPUP DETAIL PEMINJAMAN
    // =====================================================================

    // Menampilkan informasi lengkap pengajuan dalam bentuk popup baca-saja.
    private void tampilkanDetail(Pengajuan p) {
        Window pemilik = SwingUtilities.getWindowAncestor(this);
        Runnable pulihkan = redupkan();

        JDialog dialog = new JDialog(pemilik, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        RoundedPanel isi = new RoundedPanel(
                new BorderLayout(), Color.WHITE, Theme.TITLE_GREEN, 3, 18
        );
        isi.setBorder(new EmptyBorder(20, 28, 18, 28));

        // Judul popup detail.
        JLabel judul = new JLabel("Detail peminjaman");
        judul.setFont(Theme.font(Font.BOLD, 28));
        judul.setForeground(Theme.TITLE_GREEN);
        judul.setBorder(new EmptyBorder(0, 0, 14, 0));
        isi.add(judul, BorderLayout.NORTH);

        // Kolom kiri menampilkan placeholder gambar, nama alat, dan status pengajuan.
        JPanel kiri = new JPanel();
        kiri.setOpaque(false);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        kiri.setPreferredSize(new Dimension(210, 0));

        JComponent gambar = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );
                g2.setColor(FIELD_BG);
                g2.fill(new RoundRectangle2D.Double(
                        0, 0, getWidth(), getHeight(), 8, 8
                ));
                GambarInventaris.gambar(g2, p.gambar, 4, 4, getWidth() - 8, getHeight() - 8);
                g2.dispose();
            }
        };

        Dimension ukuranGambar = new Dimension(210, 130);
        gambar.setPreferredSize(ukuranGambar);
        gambar.setMaximumSize(ukuranGambar);
        gambar.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel namaAlat = new JLabel(p.namaAlat, SwingConstants.CENTER);
        namaAlat.putClientProperty("html.disable", Boolean.TRUE);
        namaAlat.setFont(Theme.font(Font.BOLD, 17));
        namaAlat.setForeground(Theme.TITLE_GREEN);
        namaAlat.setToolTipText(p.namaAlat);
        namaAlat.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Menampilkan status pengajuan menggunakan komponen StatusPill.
        StatusPill status = new StatusPill();
        status.set(p.status);

        Dimension ukuranStatus = new Dimension(210, 36);
        status.setPreferredSize(ukuranStatus);
        status.setMaximumSize(ukuranStatus);
        status.setAlignmentX(Component.CENTER_ALIGNMENT);

        kiri.add(gambar);
        kiri.add(Box.createVerticalStrut(10));
        kiri.add(namaAlat);
        kiri.add(Box.createVerticalStrut(10));
        kiri.add(status);

        // Kolom kanan menampilkan data peminjam dan informasi tanggal.
        JPanel kanan = new JPanel();
        kanan.setOpaque(false);
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.Y_AXIS));

        kanan.add(kolomDetail("Nama", kotakBaca(p.namaPeminjam, false)));
        kanan.add(Box.createVerticalStrut(8));

        // Tanggal pinjam dan tanggal kembali ditampilkan berdampingan.
        JPanel tanggal = new JPanel(new GridLayout(1, 2, 14, 0));
        tanggal.setOpaque(false);
        tanggal.setAlignmentX(Component.LEFT_ALIGNMENT);
        tanggal.add(kolomDetail("Tanggal Pinjam", kotakBaca(p.tglPinjam, false)));
        tanggal.add(kolomDetail("Tanggal Kembali", kotakBaca(p.tglKembali, false)));
        tanggal.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));

        kanan.add(tanggal);
        kanan.add(Box.createVerticalStrut(8));

        // Menampilkan alasan peminjaman. Tanda "-" digunakan jika alasan tidak tersedia.
        String alasanPinjam = p.alasanPeminjaman != null
                && !p.alasanPeminjaman.trim().isEmpty()
                ? p.alasanPeminjaman : "-";

        kanan.add(kolomDetail(
                "Alasan Peminjaman",
                kotakBaca(alasanPinjam, true)
        ));

        // Alasan penolakan hanya ditampilkan jika status pengajuan adalah Ditolak.
        if (ST_DITOLAK.equals(p.status)) {
            String alasan = p.alasan != null && !p.alasan.trim().isEmpty()
                    ? p.alasan : "-";

            kanan.add(Box.createVerticalStrut(8));
            kanan.add(kolomDetail(
                    "Alasan penolakan",
                    kotakBaca(alasan, true)
            ));
        }

        // Menggabungkan kolom kiri dan kanan dalam satu panel.
        JPanel tengah = new JPanel(new BorderLayout(24, 0));
        tengah.setOpaque(false);
        tengah.add(kiri, BorderLayout.WEST);
        tengah.add(kanan, BorderLayout.CENTER);
        isi.add(tengah, BorderLayout.CENTER);

        // Tombol Kembali menutup popup detail.
        OutlineButton kembali = new OutlineButton("Kembali");
        kembali.addActionListener(e -> dialog.dispose());

        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bawah.setOpaque(false);
        bawah.setBorder(new EmptyBorder(12, 0, 0, 0));
        bawah.add(kembali);
        isi.add(bawah, BorderLayout.SOUTH);

        dialog.setContentPane(isi);

        // Tombol Escape juga dapat digunakan untuk menutup popup.
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        dialog.pack();
        dialog.setSize(780, dialog.getHeight());
        dialog.setLocationRelativeTo(pemilik);
        dialog.setVisible(true); // Menunggu sampai popup ditutup.

        pulihkan.run(); // Mengembalikan tampilan window seperti semula.
    }

    // Membuat komponen detail yang terdiri dari label dan kotak informasi.
    private JComponent kolomDetail(String label, JComponent kotak) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JLabel l = new JLabel(label);
        l.setFont(Theme.font(Font.BOLD, 16));
        l.setForeground(Theme.TITLE_GREEN);
        l.setBorder(new EmptyBorder(0, 2, 5, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);

        kotak.setAlignmentX(Component.LEFT_ALIGNMENT);

        p.add(l);
        p.add(kotak);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(
                Integer.MAX_VALUE,
                p.getPreferredSize().height
        ));

        return p;
    }

    // Membuat kotak informasi baca-saja untuk teks satu baris atau beberapa baris.
    private JComponent kotakBaca(String nilai, boolean banyakBaris) {
        RoundedPanel kotak = new RoundedPanel(
                new BorderLayout(), FIELD_BG, null, 0, 8
        );

        kotak.setBorder(new EmptyBorder(
                banyakBaris ? 8 : 0,
                12,
                banyakBaris ? 8 : 0,
                12
        ));

        int tinggi = banyakBaris ? 64 : 40;
        kotak.setPreferredSize(new Dimension(0, tinggi));
        kotak.setMaximumSize(new Dimension(Integer.MAX_VALUE, tinggi));

        if (banyakBaris) {
            // JTextArea digunakan agar teks panjang dapat ditampilkan dalam beberapa baris.
            JTextArea area = new JTextArea(nilai);
            area.setEditable(false);
            area.setFocusable(false);
            area.setOpaque(false);
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setBorder(null);
            area.setFont(Theme.font(Font.PLAIN, 15));
            area.setForeground(TEKS_GELAP);

            kotak.add(area, BorderLayout.CENTER);
        } else {
            // JLabel digunakan untuk informasi yang cukup ditampilkan dalam satu baris.
            JLabel isi = new JLabel(nilai);
            isi.putClientProperty("html.disable", Boolean.TRUE);
            isi.setFont(Theme.font(Font.PLAIN, 15));
            isi.setForeground(TEKS_GELAP);

            kotak.add(isi, BorderLayout.CENTER);
        }

        return kotak;
    }

    // =====================================================================
    //  MODEL DATA
    // =====================================================================

    // Menyimpan informasi pengajuan yang digunakan untuk mengisi tabel dan popup detail.
    private static class Pengajuan {
        final int id;
        final String tglPengajuan, namaPeminjam, namaAlat, tglPinjam, tglKembali, alasanPeminjaman;
        final BufferedImage gambar;
        String status, alasan;

        Pengajuan(int id, String tglPengajuan, String namaPeminjam, String namaAlat,
                  String tglPinjam, String tglKembali, String status,
                  String alasanPeminjaman, String alasan, BufferedImage gambar) {
            this.id = id;
            this.tglPengajuan = tglPengajuan;
            this.namaPeminjam = namaPeminjam;
            this.namaAlat = namaAlat;
            this.tglPinjam = tglPinjam;
            this.tglKembali = tglKembali;
            this.status = status;
            this.alasanPeminjaman = alasanPeminjaman;
            this.alasan = alasan;
            this.gambar = gambar;
        }
    }

    // AbstractTableModel menghubungkan data pengajuan dengan tampilan JTable.
    private static class PengajuanModel extends AbstractTableModel {
        private List<Pengajuan> data = new ArrayList<>();

        // Mengganti data tabel dan memberi tahu JTable bahwa isi tabel berubah.
        void setData(List<Pengajuan> baru) {
            data = new ArrayList<>(baru);
            fireTableDataChanged();
        }

        // Mengambil data pengajuan berdasarkan indeks baris.
        Pengajuan get(int row) {
            return data.get(row);
        }

        @Override
        public int getRowCount() {
            return data.size();
        }

        @Override
        public int getColumnCount() {
            return KOLOM.length;
        }

        @Override
        public String getColumnName(int c) {
            return KOLOM[c];
        }

        @Override
        public Object getValueAt(int r, int c) {
            return data.get(r);
        }

        // Sel tabel dibuat tidak dapat diedit langsung oleh pengguna.
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    }

    // Menentukan warna indikator berdasarkan status pengajuan.
    private static Color warnaStatus(String status) {
        switch (status) {
            case ST_DISETUJUI:
                return HIJAU;
            case ST_DITOLAK:
                return MERAH;
            case ST_MENUNGGU:
                return ORANYE;
            default:
                return UNGU; // Warna untuk status Sedang dipinjam.
        }
    }

    // =====================================================================
    //  RENDERER TABEL
    // =====================================================================

    // Mengatur tampilan judul kolom pada bagian header tabel.
    private static class HeaderRenderer implements TableCellRenderer {
        private final JLabel label = new JLabel("", SwingConstants.CENTER);

        HeaderRenderer() {
            label.setOpaque(true);
            label.setBackground(Theme.CREAM);
            label.setForeground(Theme.TITLE_GREEN);
            label.setFont(Theme.font(Font.BOLD, 15));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean s, boolean f, int row, int col
        ) {
            label.setText(String.valueOf(v));

            int kanan = col == t.getColumnCount() - 1 ? 0 : 1;
            label.setBorder(BorderFactory.createMatteBorder(0, 0, 1, kanan, LINE));

            return label;
        }
    }

    // Menentukan komponen yang digunakan untuk menampilkan isi setiap kolom tabel.
    private static class PengajuanRenderer implements TableCellRenderer {
        private final JLabel label = new JLabel("", SwingConstants.CENTER);
        private final NamaAlatCell namaCell = new NamaAlatCell();
        private final StatusPill statusPill = new StatusPill();
        private final AksiCell aksi = new AksiCell();

        PengajuanRenderer() {
            label.setOpaque(false);
            label.putClientProperty("html.disable", Boolean.TRUE);
            label.setForeground(Theme.TITLE_GREEN);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean s, boolean f, int row, int col
        ) {
            Pengajuan p = (Pengajuan) v;

            switch (col) {
                case 0:
                    return teks(p.tglPengajuan, 16);
                case 1:
                    return teks(p.namaPeminjam, 14);
                case 2:
                    namaCell.set(p.namaAlat, p.gambar);
                    return namaCell;
                case 3:
                    return teks(p.tglPinjam, 16);
                case 4:
                    return teks(p.tglKembali, 16);
                case 5:
                    statusPill.set(p.status);
                    return statusPill;
                default:
                    aksi.menunggu = ST_MENUNGGU.equals(p.status);
                    return aksi;
            }
        }

        // Mengatur teks dan ukuran font untuk kolom yang menggunakan JLabel.
        private JLabel teks(String t, int size) {
            label.setText(t);
            label.setFont(Theme.font(Font.PLAIN, size));
            return label;
        }
    }

    // Menampilkan nama alat dengan placeholder gambar pada kolom Nama Alat.
    private static class NamaAlatCell extends JPanel {
        private final JLabel nama = new JLabel();
        private BufferedImage gambarData;

        NamaAlatCell() {
            super(new BorderLayout(10, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(0, 10, 0, 4));

            JComponent gambar = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(
                            RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON
                    );
                    g2.setColor(FIELD_BG);
                    g2.fill(new RoundRectangle2D.Double(
                            0, 0, getWidth(), getHeight(), 6, 6
                    ));
                    GambarInventaris.gambar(g2, gambarData, 2, 2, getWidth() - 4, getHeight() - 4);
                    g2.dispose();
                }
            };

            gambar.setPreferredSize(new Dimension(64, 48));

            JPanel wrapGambar = new JPanel(new GridBagLayout());
            wrapGambar.setOpaque(false);
            wrapGambar.add(gambar);

            add(wrapGambar, BorderLayout.WEST);

            nama.setFont(Theme.font(Font.BOLD, 15));
            nama.setForeground(Theme.TITLE_GREEN);
            nama.putClientProperty("html.disable", Boolean.TRUE);

            add(nama, BorderLayout.CENTER);
        }

        // Memperbarui nama alat yang ditampilkan pada sel tabel.
        void set(String namaAlat, BufferedImage gambar) {
            nama.setText(namaAlat);
            gambarData = gambar;
            repaint();
        }
    }

    // Menggambar indikator status berbentuk pil dengan warna sesuai status pengajuan.
    private static class StatusPill extends JComponent {
        private String teks = "";

        void set(String teks) {
            this.teks = teks;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON
            );

            g2.setFont(Theme.font(Font.PLAIN, 15));
            FontMetrics fm = g2.getFontMetrics();

            int w = Math.min(
                    Math.max(110, fm.stringWidth(teks) + 32),
                    getWidth() - 6
            );
            int h = Math.min(getHeight() - 4, 34);
            int x = (getWidth() - w) / 2;
            int y = (getHeight() - h) / 2;

            // Menggambar latar indikator berdasarkan status.
            g2.setColor(warnaStatus(teks));
            g2.fill(new RoundRectangle2D.Double(x, y, w, h, h, h));

            // Menggambar teks status di tengah indikator.
            g2.setColor(Color.WHITE);
            g2.drawString(
                    teks,
                    x + (w - fm.stringWidth(teks)) / 2,
                    y + (h - fm.getHeight()) / 2 + fm.getAscent()
            );

            g2.dispose();
        }
    }

    // Menggambar tombol Setuju dan Tolak untuk status Menunggu,
    // atau tombol Lihat detail untuk status lainnya.
    private static class AksiCell extends JComponent {
        boolean menunggu;

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON
            );

            if (menunggu) {
                gambarPil(
                        g2, rectSetuju(getWidth(), getHeight()),
                        "Setuju", HIJAU, Color.WHITE, 14, true
                );
                gambarPil(
                        g2, rectTolak(getWidth(), getHeight()),
                        "Tolak", MERAH, Color.WHITE, 14, true
                );
            } else {
                gambarPil(
                        g2, rectDetail(getWidth(), getHeight()),
                        "Lihat detail", TOMBOL_DETAIL, TEKS_DETAIL, 16, false
                );
            }

            g2.dispose();
        }

        // Menggambar tombol berbentuk pil sesuai ukuran, teks, dan warna yang diberikan.
        private static void gambarPil(
                Graphics2D g2, Rectangle r, String teks, Color bg, Color fg,
                int ukuranFont, boolean tebal
        ) {
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(
                    r.x, r.y, r.width, r.height, 12, 12
            ));

            g2.setFont(Theme.font(tebal ? Font.BOLD : Font.PLAIN, ukuranFont));
            FontMetrics fm = g2.getFontMetrics();

            g2.setColor(fg);
            g2.drawString(
                    teks,
                    r.x + (r.width - fm.stringWidth(teks)) / 2,
                    r.y + (r.height - fm.getHeight()) / 2 + fm.getAscent()
            );
        }
    }

    // =====================================================================
    //  KOMPONEN UI KECIL
    // =====================================================================

    // Panel dengan sudut membulat yang dapat memiliki warna isi dan garis tepi.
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

        // Menggambar latar panel berbentuk persegi panjang dengan sudut membulat.
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Double(
                    0, 0, getWidth(), getHeight(), radius, radius
            ));
            g2.dispose();
        }

        // Membatasi gambar komponen anak agar mengikuti bentuk sudut panel.
        @Override
        protected void paintChildren(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.clip(new RoundRectangle2D.Double(
                    0, 0, getWidth(), getHeight(), radius, radius
            ));
            super.paintChildren(g2);
            g2.dispose();
        }

        // Menggambar garis tepi panel setelah seluruh komponen selesai digambar.
        @Override
        public void paint(Graphics g) {
            super.paint(g);

            if (stroke == null || strokeW <= 0) return;

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
            g2.setColor(stroke);
            g2.setStroke(new BasicStroke(strokeW));

            double o = strokeW / 2.0;

            g2.draw(new RoundRectangle2D.Double(
                    o,
                    o,
                    getWidth() - strokeW,
                    getHeight() - strokeW,
                    radius,
                    radius
            ));

            g2.dispose();
        }
    }

    // JTextField dengan teks petunjuk yang muncul ketika kolom masih kosong.
    private static class HintField extends JTextField {
        private final String hint;

        HintField(String hint, Font font) {
            this.hint = hint;
            setOpaque(false);
            setBorder(null);
            setFont(font);
            setForeground(Theme.TITLE_GREEN);
            setCaretColor(Theme.TITLE_GREEN);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            if (!getText().isEmpty()) return;

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON
            );
            g2.setColor(HINT);
            g2.setFont(getFont());

            FontMetrics fm = g2.getFontMetrics();

            g2.drawString(
                    hint,
                    getInsets().left,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent()
            );

            g2.dispose();
        }
    }

    // JTextArea dengan teks petunjuk yang muncul selama area belum diisi.
    private static class HintTextArea extends JTextArea {
        private final String hint;

        HintTextArea(String hint) {
            this.hint = hint;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            if (!getText().isEmpty()) return;

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON
            );
            g2.setColor(HINT);
            g2.setFont(getFont());

            g2.drawString(
                    hint,
                    getInsets().left,
                    getInsets().top + g2.getFontMetrics().getAscent()
            );

            g2.dispose();
        }
    }

    // Menggambar ikon kaca pembesar pada kolom pencarian.
    private static class MagnifierIcon extends JComponent {
        MagnifierIcon() {
            setPreferredSize(new Dimension(34, 34));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
            g2.setColor(new Color(0xB4, 0xBE, 0xA0));
            g2.setStroke(new BasicStroke(
                    2.4f,
                    BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND
            ));

            int cx = getWidth() / 2 - 2;
            int cy = getHeight() / 2 - 2;

            g2.draw(new Ellipse2D.Double(cx - 10, cy - 10, 20, 20));
            g2.drawLine(cx + 8, cy + 8, cx + 15, cy + 15);

            g2.dispose();
        }
    }

    // Dropdown khusus yang dibuat sendiri agar tampilannya sesuai desain aplikasi.
    private static class DropdownField extends JComponent {
        private final List<String> opsi;
        private final String placeholder;
        private final Color fill, stroke;
        private final int radius;
        private final Consumer<String> onPilih;
        private String nilai;

        DropdownField(
                List<String> opsi, String placeholder, Color fill, Color stroke,
                Font font, int radius, Consumer<String> onPilih
        ) {
            this.opsi = opsi;
            this.placeholder = placeholder;
            this.fill = fill;
            this.stroke = stroke;
            this.radius = radius;
            this.onPilih = onPilih;

            setFont(font);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            // Menampilkan daftar pilihan ketika dropdown diklik.
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    tampilkanPilihan();
                }
            });
        }

        // Mengubah nilai yang dipilih dan memperbarui tampilan dropdown.
        void setValue(String v) {
            nilai = v;
            repaint();
        }

        // Membuat menu pilihan berdasarkan daftar status yang tersedia.
        private void tampilkanPilihan() {
            JPopupMenu menu = new JPopupMenu();
            menu.setBackground(Color.WHITE);
            menu.setBorder(BorderFactory.createLineBorder(Theme.OLIVE));

            for (String o : opsi) {
                JMenuItem item = new JMenuItem(o);
                item.setFont(getFont());
                item.setForeground(Theme.TITLE_GREEN);
                item.setBackground(Color.WHITE);
                item.setBorder(new EmptyBorder(8, 14, 8, 14));

                // Memperbarui nilai dropdown dan menjalankan aksi ketika pilihan diklik.
                item.addActionListener(e -> {
                    setValue(o);

                    if (onPilih != null) {
                        onPilih.accept(o);
                    }
                });

                menu.add(item);
            }

            menu.setPopupSize(
                    Math.max(getWidth(), menu.getPreferredSize().width),
                    menu.getPreferredSize().height
            );

            menu.show(this, 0, getHeight() + 2);
        }

        // Menggambar latar, garis tepi, teks pilihan, dan ikon panah dropdown.
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON
            );

            int w = getWidth();
            int h = getHeight();

            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, radius, radius));

            if (stroke != null) {
                g2.setColor(stroke);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new RoundRectangle2D.Double(
                        1, 1, w - 2, h - 2, radius, radius
                ));
            }

            g2.setFont(getFont());

            FontMetrics fm = g2.getFontMetrics();

            g2.setColor(nilai == null ? HINT : Theme.TITLE_GREEN);
            g2.drawString(
                    nilai == null ? placeholder : nilai,
                    16,
                    (h - fm.getHeight()) / 2 + fm.getAscent()
            );

            // Menggambar ikon panah ke bawah sebagai penanda dropdown.
            g2.setColor(Theme.TITLE_GREEN);
            g2.setStroke(new BasicStroke(
                    2.4f,
                    BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND
            ));

            int ax = w - 26;
            int ay = h / 2 - 2;

            g2.drawLine(ax, ay, ax + 6, ay + 6);
            g2.drawLine(ax + 6, ay + 6, ax + 12, ay);

            g2.dispose();
        }
    }

    // Tombol Refresh dengan ikon panah melingkar yang digambar secara manual.
    private static class RefreshButton extends JButton {
        RefreshButton() {
            super("Refresh");

            setFont(Theme.font(Font.BOLD, 17));
            setForeground(Theme.TITLE_GREEN);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON
            );

            int w = getWidth();
            int h = getHeight();

            // Mengubah warna latar ketika tombol sedang diarahkan oleh kursor.
            g2.setColor(
                    getModel().isRollover()
                            ? new Color(0xBC, 0xC9, 0xA3)
                            : TOMBOL_DETAIL
            );

            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 12, 12));

            g2.setColor(Theme.OLIVE);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new RoundRectangle2D.Double(1, 1, w - 2, h - 2, 12, 12));

            // Mengatur posisi teks Refresh dan ikon agar berada di tengah tombol.
            g2.setFont(getFont());

            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth("Refresh");
            int total = tw + 10 + 16;
            int tx = (w - total) / 2;

            g2.setColor(Theme.TITLE_GREEN);
            g2.drawString(
                    "Refresh",
                    tx,
                    (h - fm.getHeight()) / 2 + fm.getAscent()
            );

            // Menggambar ikon panah melingkar sebagai simbol pemuatan ulang.
            double cx = tx + tw + 10 + 8;
            double cy = h / 2.0;

            g2.setStroke(new BasicStroke(
                    2f,
                    BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND
            ));

            g2.draw(new Arc2D.Double(
                    cx - 7, cy - 7, 14, 14, 40, 280, Arc2D.OPEN
            ));

            Path2D kepala = new Path2D.Double();
            kepala.moveTo(cx + 4, cy - 10);
            kepala.lineTo(cx + 8, cy - 4);
            kepala.lineTo(cx + 1, cy - 4);
            kepala.closePath();

            g2.fill(kepala);
            g2.dispose();
        }
    }

    // Tombol dengan latar krem dan garis tepi hijau untuk popup.
    private static class OutlineButton extends JButton {
        OutlineButton(String teks) {
            super(teks);

            setFont(Theme.font(Font.BOLD, 15));
            setForeground(Theme.TITLE_GREEN);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setMargin(new Insets(0, 0, 0, 0)); // Mencegah teks tombol terpotong.
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(110, 40));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            // Warna latar berubah ketika kursor berada di atas tombol.
            g2.setColor(
                    getModel().isRollover()
                            ? new Color(0xE6, 0xEE, 0xCF)
                            : TOMBOL_BG
            );

            g2.fill(new RoundRectangle2D.Double(
                    0, 0, getWidth(), getHeight(), getHeight(), getHeight()
            ));

            g2.setColor(Theme.TITLE_GREEN);
            g2.setStroke(new BasicStroke(2f));

            g2.draw(new RoundRectangle2D.Double(
                    1, 1, getWidth() - 2, getHeight() - 2,
                    getHeight(), getHeight()
            ));

            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Mengatur tampilan scrollbar agar lebih tipis dan sesuai tema aplikasi.
    private static class SlimScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = new Color(0xC9, 0xD4, 0xB6);
            trackColor = Theme.CREAM;
        }

        // Menghilangkan tombol panah pada bagian atas dan bawah scrollbar.
        @Override
        protected JButton createDecreaseButton(int o) {
            return nolButton();
        }

        @Override
        protected JButton createIncreaseButton(int o) {
            return nolButton();
        }

        private JButton nolButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }

        // Menggambar area jalur scrollbar.
        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(trackColor);
            g.fillRect(r.x, r.y, r.width, r.height);
        }

        // Menggambar bagian scrollbar yang dapat digeser.
        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
            g2.setColor(thumbColor);

            g2.fill(new RoundRectangle2D.Double(
                    r.x + 1,
                    r.y + 2,
                    r.width - 2,
                    r.height - 4,
                    8,
                    8
            ));

            g2.dispose();
        }
    }
}
