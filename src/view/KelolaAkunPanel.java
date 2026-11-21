package view;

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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * Halaman admin "Kelola Akun Mahasiswa".
 * Navbar memakai NavbarPanel yang sudah ada.
 *
 * Data masih DUMMY: baris-baris di muatDataDummy() disalin dari tabel `users`
 * (equipmate_baru, id_role = mahasiswa). Tambah / Edit / Hapus baru mengubah daftar di memori.
 * Cari tanda "TODO" untuk titik sambung ke database.
 */
public class KelolaAkunPanel extends JPanel {

    // ===== Warna (di luar Theme) =====
    private static final Color LINE         = new Color(0x2B, 0x2B, 0x2B);
    private static final Color HIJAU        = new Color(0x6C, 0xC3, 0x2B);
    private static final Color MERAH        = new Color(0xFF, 0x52, 0x52);
    private static final Color FIELD_BG     = new Color(0xF0, 0xF0, 0xF0);
    private static final Color HINT         = new Color(0x9A, 0x9A, 0x9A);
    private static final Color TOMBOL_BG    = new Color(0xF6, 0xFF, 0xDD);
    private static final Color INFO_BG      = new Color(0xE3, 0xEB, 0xCB);
    private static final Color TEKS_GELAP   = new Color(0x22, 0x22, 0x22);

    private static final String[] KOLOM = {
            "NIM", "Nama Lengkap", "Kelas", "Tahun Masuk", "Jabatan", "Status", "Aksi"
    };
    private static final int KOL_AKSI = 6;
    private static final int AKSI_GAP = 28;   // jarak tombol bulat dari tengah sel
    private static final int AKSI_R = 19;     // radius tombol bulat

    private static final String SEMUA_KELAS = "Semua Kelas";

    // ===== Pemetaan id -> nama =====
    // PERHATIAN: id_jabatan 1 = Sekretaris sesuai data Farah (251402001).
    // id 2 dan 3 BELUM DIPASTIKAN dari tabel `jabatan` -> cek: SELECT * FROM jabatan;
    // id_status 1 = Aktif, 2 = Nonaktif juga perkiraan -> cek: SELECT * FROM status;
    private static final String[] JABATAN_NAMA = {null, "Sekretaris", "Ketua Kelas", "Wakil"};
    private static final String[] STATUS_NAMA = {null, "Aktif", "Nonaktif"};
    private static final List<String> JABATAN_PILIHAN = Arrays.asList("Ketua Kelas", "Wakil", "Sekretaris");
    private static final List<String> STATUS_PILIHAN = Arrays.asList("Aktif", "Nonaktif");

    private final List<Akun> semuaAkun = new ArrayList<>();
    private final AkunModel model = new AkunModel();
    private JTable tabel;
    private String filterKelas = SEMUA_KELAS;
    private String kataKunci = "";

    public KelolaAkunPanel() {
        super(new BorderLayout());
        setBackground(Theme.CREAM);

        muatDataDummy();

        add(new NavbarPanel(true), BorderLayout.NORTH); // navbar admin
        add(buatKonten(), BorderLayout.CENTER);

        terapkanFilter();
    }

    // =====================================================================
    //  DATA DUMMY (disalin dari tabel users, hanya mahasiswa / id_role = 2)
    //  TODO: ganti dengan query SELECT ... FROM users WHERE id_role = <id mahasiswa>
    // =====================================================================
    private void muatDataDummy() {
        //                           nim          nama                     kelas    tahun jab status
        semuaAkun.add(new Akun("251402001", "Farah Alfaris Pane",     "Kom A", 2025, 1, 1));
        semuaAkun.add(new Akun("251402002", "Salvario Damenico",      "Kom A", 2025, 2, 1));
        semuaAkun.add(new Akun("251402003", "Ahmad Rizky Pratama",    "Kom A", 2025, 3, 1));
        semuaAkun.add(new Akun("251402004", "Zerlina Adelide Aqila",  "Kom B", 2025, 1, 1));
        semuaAkun.add(new Akun("251402005", "David Morgan Neuron",    "Kom B", 2025, 2, 1));
        semuaAkun.add(new Akun("251402006", "Muhammad Fadhil",        "Kom B", 2025, 3, 1));
        semuaAkun.add(new Akun("251402007", "Deyoan Salsabila",       "Kom C", 2025, 1, 1));
        semuaAkun.add(new Akun("251402008", "Nabila Putri Ananda",    "Kom C", 2025, 2, 1));
        semuaAkun.add(new Akun("251402009", "Muhammad Arkan",         "Kom C", 2025, 3, 1));
        semuaAkun.add(new Akun("261402001", "Andi Saputra",           "Kom A", 2026, 1, 1));
        semuaAkun.add(new Akun("261402002", "Budi Santoso",           "Kom A", 2026, 2, 1));
        semuaAkun.add(new Akun("261402003", "Citra Amelia",           "Kom A", 2026, 3, 1));
        semuaAkun.add(new Akun("261402004", "Dinda Maharani",         "Kom B", 2026, 1, 1));
        semuaAkun.add(new Akun("261402005", "Fajar Ramadhan",         "Kom B", 2026, 2, 1));
        semuaAkun.add(new Akun("261402006", "Gita Permata",           "Kom B", 2026, 3, 1));
        semuaAkun.add(new Akun("261402007", "Hana Safitri",           "Kom C", 2026, 1, 1));
        semuaAkun.add(new Akun("261402008", "Indra Kurniawan",        "Kom C", 2026, 2, 1));
        semuaAkun.add(new Akun("261402009", "Jihan Aulia",            "Kom C", 2026, 3, 1));
    }

    // =====================================================================
    //  LAYOUT HALAMAN
    // =====================================================================
    private JComponent buatKonten() {
        JPanel konten = new JPanel(new BorderLayout());
        konten.setOpaque(false);
        konten.setBorder(new EmptyBorder(24, 24, 20, 24));

        // --- judul + subjudul + baris pencarian ---
        JPanel atas = new JPanel();
        atas.setOpaque(false);
        atas.setLayout(new BoxLayout(atas, BoxLayout.Y_AXIS));
        atas.setBorder(new EmptyBorder(0, 40, 0, 16));

        JLabel judul = new JLabel("Kelola Akun Mahasiswa");
        judul.setFont(Theme.font(Font.BOLD, 44));
        judul.setForeground(Theme.TITLE_GREEN);
        judul.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Admin dapat mendaftarkan akun mahasiswa di EquipMate.");
        sub.setFont(Theme.font(Font.PLAIN, 22));
        sub.setForeground(Theme.TITLE_GREEN);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel baris = new JPanel(new BorderLayout());
        baris.setOpaque(false);
        baris.setAlignmentX(Component.LEFT_ALIGNMENT);
        baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        baris.setPreferredSize(new Dimension(0, 56));

        JPanel kiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        kiri.setOpaque(false);
        kiri.add(buatSearchBar());
        kiri.add(Box.createHorizontalStrut(14));
        kiri.add(buatFilterKelas());
        baris.add(kiri, BorderLayout.WEST);

        FilledButton btnTambah = new FilledButton("+ Tambah Akun");
        btnTambah.setPreferredSize(new Dimension(200, 42));
        btnTambah.addActionListener(e -> bukaFormAkun(null));
        JPanel kanan = new JPanel(new BorderLayout());
        kanan.setOpaque(false);
        kanan.add(btnTambah, BorderLayout.SOUTH);
        baris.add(kanan, BorderLayout.EAST);

        atas.add(judul);
        atas.add(sub);
        atas.add(Box.createVerticalStrut(26));
        atas.add(baris);
        konten.add(atas, BorderLayout.NORTH);

        // --- tabel ---
        JPanel wrapTabel = new JPanel(new BorderLayout());
        wrapTabel.setOpaque(false);
        wrapTabel.setBorder(new EmptyBorder(22, 0, 14, 0));
        wrapTabel.add(buatTabel(), BorderLayout.CENTER);
        konten.add(wrapTabel, BorderLayout.CENTER);

        konten.add(buatInfo(), BorderLayout.SOUTH);
        return konten;
    }

    private JComponent buatSearchBar() {
        RoundedPanel bar = new RoundedPanel(new BorderLayout(10, 0), Theme.CREAM, Theme.OLIVE, 2, 16);
        bar.setBorder(new EmptyBorder(0, 14, 0, 14));
        bar.setPreferredSize(new Dimension(520, 56));

        HintField field = new HintField("Cari NIM atau Nama Lengkap...", Theme.font(Font.PLAIN, 20));
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { ubah(); }
            @Override public void removeUpdate(DocumentEvent e)  { ubah(); }
            @Override public void changedUpdate(DocumentEvent e) { ubah(); }
            private void ubah() {
                kataKunci = field.getText().trim().toLowerCase();
                terapkanFilter();
            }
        });
        bar.add(new MagnifierIcon(), BorderLayout.WEST);
        bar.add(field, BorderLayout.CENTER);
        return bar;
    }

    private JComponent buatFilterKelas() {
        List<String> opsi = new ArrayList<>();
        opsi.add(SEMUA_KELAS);
        opsi.addAll(daftarKelas());
        DropdownField dd = new DropdownField(opsi, SEMUA_KELAS, Theme.CREAM, Theme.OLIVE,
                Theme.font(Font.PLAIN, 19), 16, pilihan -> {
            filterKelas = pilihan;
            terapkanFilter();
        });
        dd.setValue(SEMUA_KELAS);
        dd.setPreferredSize(new Dimension(200, 56));
        return dd;
    }

    private JComponent buatInfo() {
        RoundedPanel info = new RoundedPanel(new BorderLayout(12, 0), INFO_BG, null, 0, 14);
        info.setBorder(new EmptyBorder(0, 18, 0, 18));
        info.setPreferredSize(new Dimension(0, 48));

        JComponent ikon = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int s = 24, y = (getHeight() - s) / 2;
                g2.setColor(Theme.OLIVE);
                g2.fill(new Ellipse2D.Double(0, y, s, s));
                g2.setColor(Color.WHITE);
                g2.fillOval(s / 2 - 2, y + 5, 4, 4);
                g2.fillRoundRect(s / 2 - 2, y + 11, 4, 8, 3, 3);
                g2.dispose();
            }
        };
        ikon.setPreferredSize(new Dimension(24, 24));

        JLabel teks = new JLabel("Setiap kelas hanya memiliki 3 akun pengurus mahasiswa: Ketua Kelas, Wakil, dan Sekretaris.");
        teks.setFont(Theme.font(Font.PLAIN, 15));
        teks.setForeground(Theme.TITLE_GREEN);

        info.add(ikon, BorderLayout.WEST);
        info.add(teks, BorderLayout.CENTER);
        return info;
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
        tabel.setRowHeight(64);
        tabel.setBackground(Theme.CREAM);
        tabel.setOpaque(true);
        tabel.setGridColor(LINE);
        tabel.setShowGrid(true);
        tabel.setIntercellSpacing(new Dimension(1, 1));
        tabel.setRowSelectionAllowed(false);
        tabel.setFocusable(false);
        tabel.setFillsViewportHeight(true);
        tabel.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabel.setDefaultRenderer(Object.class, new AkunRenderer());

        int[] lebar = {150, 290, 100, 130, 160, 130, 170};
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
                if (row < 0 || col != KOL_AKSI) return;
                int tombol = tombolAksiDi(e.getPoint(), row, col);
                Akun a = model.get(row);
                if (tombol == 1) bukaFormAkun(a);
                else if (tombol == 2) hapusAkun(a);
            }
        });
        tabel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                int col = tabel.columnAtPoint(e.getPoint());
                boolean bisaKlik = row >= 0 && col == KOL_AKSI && tombolAksiDi(e.getPoint(), row, col) != 0;
                tabel.setCursor(Cursor.getPredefinedCursor(bisaKlik ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        });

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(null);
        scroll.setColumnHeaderView(header);
        scroll.setOpaque(false);
        scroll.getViewport().setBackground(Theme.CREAM);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));

        RoundedPanel kotak = new RoundedPanel(new BorderLayout(), Theme.CREAM, Theme.OLIVE, 2, 22);
        kotak.setBorder(new EmptyBorder(2, 2, 2, 2));
        kotak.add(scroll, BorderLayout.CENTER);
        return kotak;
    }

    /** 0 = bukan tombol, 1 = Edit, 2 = Hapus. */
    private int tombolAksiDi(Point p, int row, int col) {
        Rectangle r = tabel.getCellRect(row, col, false);
        double px = p.x - r.x, py = p.y - r.y;
        double cx = r.width / 2.0, cy = r.height / 2.0;
        if (Math.hypot(px - (cx - AKSI_GAP), py - cy) <= AKSI_R + 2) return 1;
        if (Math.hypot(px - (cx + AKSI_GAP), py - cy) <= AKSI_R + 2) return 2;
        return 0;
    }

    // =====================================================================
    //  FILTER, HAPUS
    // =====================================================================
    private List<String> daftarKelas() {
        return new ArrayList<>(new TreeSet<>(kelasDariData()));
    }

    private List<String> kelasDariData() {
        List<String> k = new ArrayList<>();
        for (Akun a : semuaAkun) k.add(a.kelas);
        return k;
    }

    private void terapkanFilter() {
        List<Akun> hasil = new ArrayList<>();
        for (Akun a : semuaAkun) {
            if (!SEMUA_KELAS.equals(filterKelas) && !a.kelas.equals(filterKelas)) continue;
            if (!kataKunci.isEmpty()
                    && !a.nim.toLowerCase().contains(kataKunci)
                    && !a.nama.toLowerCase().contains(kataKunci)) continue;
            hasil.add(a);
        }
        model.setData(hasil);
    }

    private void hapusAkun(Akun a) {
        int pilihan = JOptionPane.showConfirmDialog(SwingUtilities.getWindowAncestor(this),
                "Hapus akun " + a.nama + " (" + a.nim + ")?", "Hapus Akun",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (pilihan != JOptionPane.YES_OPTION) return;
        // TODO: hapus dari database (DELETE FROM users WHERE nim = ?) lewat service/DAO
        semuaAkun.remove(a);
        terapkanFilter();
    }

    // =====================================================================
    //  POPUP TAMBAH / EDIT AKUN
    // =====================================================================
    private void bukaFormAkun(Akun lama) {
        final boolean edit = lama != null;
        Window pemilik = SwingUtilities.getWindowAncestor(this);
        JRootPane root = SwingUtilities.getRootPane(this);

        Component glassLama = root != null ? root.getGlassPane() : null;
        JComponent redup = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(250, 255, 234, 205));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        redup.addMouseListener(new MouseAdapter() { });
        if (root != null) {
            root.setGlassPane(redup);
            redup.setVisible(true);
        }

        JDialog dialog = new JDialog(pemilik, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        RoundedPanel isi = new RoundedPanel(new BorderLayout(), Color.WHITE, Theme.TITLE_GREEN, 3, 18);
        isi.setBorder(new EmptyBorder(22, 30, 20, 30));

        JLabel judul = new JLabel(edit ? "Edit Akun Mahasiswa" : "Tambah Akun Mahasiswa");
        judul.setFont(Theme.font(Font.BOLD, 28));
        judul.setForeground(Theme.TITLE_GREEN);
        judul.setBorder(new EmptyBorder(0, 0, 14, 0));
        isi.add(judul, BorderLayout.NORTH);

        Font f = Theme.font(Font.PLAIN, 16);
        HintField fNim = new HintField("Masukkan NIM", f);
        HintField fNama = new HintField("Masukkan nama lengkap", f);
        DropdownField dKelas = new DropdownField(daftarKelas(), "Pilih Kelas", FIELD_BG, null, f, 10, null);
        HintField fTahun = new HintField("Contoh: 2024", f);
        HintPasswordField fSandi = new HintPasswordField(
                edit ? "Kosongkan jika tidak diubah" : "Minimal 6 karakter", f);
        DropdownField dJabatan = new DropdownField(JABATAN_PILIHAN, "Pilih Jabatan", FIELD_BG, null, f, 10, null);
        DropdownField dStatus = new DropdownField(STATUS_PILIHAN, "Pilih Status", FIELD_BG, null, f, 10, null);

        if (edit) {
            fNim.setText(lama.nim);
            fNama.setText(lama.nama);
            dKelas.setValue(lama.kelas);
            fTahun.setText(String.valueOf(lama.tahun));
            dJabatan.setValue(JABATAN_NAMA[lama.idJabatan]);
            dStatus.setValue(STATUS_NAMA[lama.idStatus]);
        }

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        barisForm(form, "NIM", kotakField(fNim, null));
        barisForm(form, "Nama Lengkap", kotakField(fNama, null));
        barisForm(form, "Kelas", ukuranField(dKelas));
        barisForm(form, "Tahun Masuk", kotakField(fTahun, null));
        barisForm(form, "Kata Sandi", kotakField(fSandi, new EyeIcon(fSandi)));
        barisForm(form, "Jabatan", ukuranField(dJabatan));
        if (edit) barisForm(form, "Status", ukuranField(dStatus));

        JLabel lblError = new JLabel(" ");
        lblError.setFont(Theme.font(Font.PLAIN, 14));
        lblError.setForeground(new Color(0xD3, 0x2F, 0x2F));
        lblError.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblError.setBorder(new EmptyBorder(2, 2, 0, 0));
        form.add(lblError);
        isi.add(form, BorderLayout.CENTER);

        OutlineButton btnBatal = new OutlineButton("Batal");
        OutlineButton btnSimpan = new OutlineButton("Simpan");
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombol.setOpaque(false);
        tombol.setBorder(new EmptyBorder(10, 0, 0, 0));
        tombol.add(btnBatal);
        tombol.add(btnSimpan);
        isi.add(tombol, BorderLayout.SOUTH);

        btnBatal.addActionListener(e -> dialog.dispose());
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);

        btnSimpan.addActionListener(e -> {
            String nim = fNim.getText().trim();
            String nama = fNama.getText().trim();
            String kelas = dKelas.getValue();
            String tahunTxt = fTahun.getText().trim();
            String sandi = new String(fSandi.getPassword());
            String jabatan = dJabatan.getValue();

            String galat = null;
            if (nim.isEmpty()) galat = "NIM wajib diisi.";
            else if (!nim.matches("\\d{6,20}")) galat = "NIM hanya boleh angka (minimal 6 digit).";
            else if (nimSudahAda(nim, lama)) galat = "NIM sudah terdaftar.";
            else if (nama.isEmpty()) galat = "Nama lengkap wajib diisi.";
            else if (kelas == null) galat = "Pilih kelas terlebih dahulu.";
            else if (!tahunTxt.matches("\\d{4}")) galat = "Tahun masuk harus 4 digit, contoh: 2024.";
            else if (!edit && sandi.length() < 6) galat = "Kata sandi minimal 6 karakter.";
            else if (edit && !sandi.isEmpty() && sandi.length() < 6) galat = "Kata sandi minimal 6 karakter.";
            else if (jabatan == null) galat = "Pilih jabatan terlebih dahulu.";

            int tahun = 0, idJabatan = 0;
            if (galat == null) {
                tahun = Integer.parseInt(tahunTxt);
                idJabatan = idJabatan(jabatan);
                Akun bentrok = jabatanSudahDipakai(kelas, tahun, idJabatan, lama);
                if (bentrok != null) {
                    galat = jabatan + " " + kelas + " angkatan " + tahun + " sudah ada (" + bentrok.nama + ").";
                }
            }
            if (galat != null) {
                lblError.setText(galat);
                return;
            }

            // TODO: hash kata sandi dengan PasswordHasher lalu INSERT / UPDATE ke tabel users lewat service/DAO.
            //       Kata sandi sengaja TIDAK disimpan di objek Akun.
            if (edit) {
                lama.nim = nim;
                lama.nama = nama;
                lama.kelas = kelas;
                lama.tahun = tahun;
                lama.idJabatan = idJabatan;
                lama.idStatus = idStatus(dStatus.getValue());
            } else {
                semuaAkun.add(new Akun(nim, nama, kelas, tahun, idJabatan, 1));
            }
            dialog.dispose();
            terapkanFilter();
        });

        dialog.setContentPane(isi);
        dialog.pack();
        dialog.setSize(500, dialog.getHeight());
        dialog.setLocationRelativeTo(pemilik);
        dialog.setVisible(true); // blocking sampai ditutup

        if (root != null) {
            redup.setVisible(false);
            root.setGlassPane(glassLama);
        }
    }

    private boolean nimSudahAda(String nim, Akun kecuali) {
        for (Akun a : semuaAkun) {
            if (a != kecuali && a.nim.equals(nim)) return true;
        }
        return false;
    }

    /** Aturan: satu kelas (per angkatan) hanya punya satu Ketua Kelas, Wakil, dan Sekretaris. */
    private Akun jabatanSudahDipakai(String kelas, int tahun, int idJabatan, Akun kecuali) {
        for (Akun a : semuaAkun) {
            if (a != kecuali && a.kelas.equals(kelas) && a.tahun == tahun && a.idJabatan == idJabatan) return a;
        }
        return null;
    }

    private static int idJabatan(String nama) {
        for (int i = 1; i < JABATAN_NAMA.length; i++) if (JABATAN_NAMA[i].equals(nama)) return i;
        return 0;
    }

    private static int idStatus(String nama) {
        for (int i = 1; i < STATUS_NAMA.length; i++) if (STATUS_NAMA[i].equals(nama)) return i;
        return 1;
    }

    private void barisForm(JPanel form, String label, JComponent isi) {
        JLabel l = new JLabel(label);
        l.setFont(Theme.font(Font.BOLD, 16));
        l.setForeground(Theme.TITLE_GREEN);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(new EmptyBorder(0, 2, 4, 0));
        form.add(l);
        isi.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(isi);
        form.add(Box.createVerticalStrut(8));
    }

    private JComponent ukuranField(JComponent c) {
        c.setPreferredSize(new Dimension(0, 42));
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        return c;
    }

    /** Kotak abu-abu berisi input (+ ikon opsional di kanan). */
    private JComponent kotakField(JComponent input, JComponent ikonKanan) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(8, 0), FIELD_BG, null, 0, 10);
        p.setBorder(new EmptyBorder(0, 14, 0, 8));
        p.add(input, BorderLayout.CENTER);
        if (ikonKanan != null) p.add(ikonKanan, BorderLayout.EAST);
        return ukuranField(p);
    }

    // =====================================================================
    //  MODEL DATA
    // =====================================================================
    /** Satu akun mahasiswa (cerminan baris tabel users, tanpa kata sandi). */
    private static class Akun {
        String nim, nama, kelas;
        int tahun, idJabatan, idStatus;

        Akun(String nim, String nama, String kelas, int tahun, int idJabatan, int idStatus) {
            this.nim = nim;
            this.nama = nama;
            this.kelas = kelas;
            this.tahun = tahun;
            this.idJabatan = idJabatan;
            this.idStatus = idStatus;
        }

        String namaJabatan() {
            return idJabatan > 0 && idJabatan < JABATAN_NAMA.length ? JABATAN_NAMA[idJabatan] : "-";
        }

        String namaStatus() {
            return idStatus > 0 && idStatus < STATUS_NAMA.length ? STATUS_NAMA[idStatus] : "-";
        }
    }

    private static class AkunModel extends AbstractTableModel {
        private List<Akun> data = new ArrayList<>();

        void setData(List<Akun> baru) {
            data = new ArrayList<>(baru);
            fireTableDataChanged();
        }

        Akun get(int row) { return data.get(row); }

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
            label.setFont(Theme.font(Font.BOLD, 17));
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int row, int col) {
            label.setText(String.valueOf(v));
            int kanan = col == t.getColumnCount() - 1 ? 0 : 1;
            label.setBorder(BorderFactory.createMatteBorder(0, 0, 1, kanan, LINE));
            return label;
        }
    }

    private static class AkunRenderer implements TableCellRenderer {
        private final JLabel label = new JLabel("", SwingConstants.CENTER);
        private final Pill pill = new Pill();
        private final AksiCell aksi = new AksiCell();

        AkunRenderer() {
            label.setOpaque(false);
            label.putClientProperty("html.disable", Boolean.TRUE);
            label.setForeground(Theme.TITLE_GREEN);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int row, int col) {
            Akun a = (Akun) v;
            switch (col) {
                case 0: return teks(a.nim, Font.PLAIN, 16);
                case 1: return teks(a.nama, Font.BOLD, 16);
                case 2: return teks(a.kelas, Font.PLAIN, 16);
                case 3: return teks(String.valueOf(a.tahun), Font.PLAIN, 16);
                case 4: return teks(a.namaJabatan(), Font.PLAIN, 16);
                case 5:
                    pill.set(a.namaStatus(), a.idStatus == 1 ? HIJAU : MERAH);
                    return pill;
                default:
                    return aksi;
            }
        }

        private JLabel teks(String t, int style, int size) {
            label.setText(t);
            label.setFont(Theme.font(style, size));
            return label;
        }
    }

    private static class Pill extends JComponent {
        private String teks = "";
        private Color bg = Color.GRAY;

        void set(String teks, Color bg) {
            this.teks = teks;
            this.bg = bg;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(Theme.font(Font.PLAIN, 15));
            FontMetrics fm = g2.getFontMetrics();
            int w = Math.min(Math.max(96, fm.stringWidth(teks) + 36), getWidth() - 8);
            int h = Math.min(getHeight() - 4, 34);
            int x = (getWidth() - w) / 2, y = (getHeight() - h) / 2;
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(x, y, w, h, h, h));
            g2.setColor(Color.WHITE);
            g2.drawString(teks, x + (w - fm.stringWidth(teks)) / 2, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Dua tombol bulat: Edit (olive) dan Hapus (merah). Klik dideteksi di tabel (tombolAksiDi). */
    private static class AksiCell extends JComponent {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double cx = getWidth() / 2.0, cy = getHeight() / 2.0;

            // --- Edit ---
            double ex = cx - AKSI_GAP;
            g2.setColor(Theme.OLIVE);
            g2.fill(new Ellipse2D.Double(ex - AKSI_R, cy - AKSI_R, AKSI_R * 2, AKSI_R * 2));
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D kotak = new Path2D.Double();
            kotak.moveTo(ex + 3, cy - 8);
            kotak.lineTo(ex - 5, cy - 8);
            kotak.quadTo(ex - 8, cy - 8, ex - 8, cy - 5);
            kotak.lineTo(ex - 8, cy + 5);
            kotak.quadTo(ex - 8, cy + 8, ex - 5, cy + 8);
            kotak.lineTo(ex + 5, cy + 8);
            kotak.quadTo(ex + 8, cy + 8, ex + 8, cy + 5);
            kotak.lineTo(ex + 8, cy - 3);
            g2.draw(kotak);
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine((int) Math.round(ex - 2), (int) Math.round(cy + 2),
                    (int) Math.round(ex + 7), (int) Math.round(cy - 7));

            // --- Hapus ---
            double dx = cx + AKSI_GAP;
            g2.setColor(MERAH);
            g2.fill(new Ellipse2D.Double(dx - AKSI_R, cy - AKSI_R, AKSI_R * 2, AKSI_R * 2));
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Double(dx - 6, cy - 3, 12, 12, 4, 4));
            g2.fill(new RoundRectangle2D.Double(dx - 8, cy - 7, 16, 3, 2, 2));
            g2.fill(new RoundRectangle2D.Double(dx - 3, cy - 10, 6, 3, 2, 2));
            g2.setColor(MERAH);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine((int) Math.round(dx - 2), (int) Math.round(cy), (int) Math.round(dx - 2), (int) Math.round(cy + 6));
            g2.drawLine((int) Math.round(dx + 2), (int) Math.round(cy), (int) Math.round(dx + 2), (int) Math.round(cy + 6));
            g2.dispose();
        }
    }

    // =====================================================================
    //  KOMPONEN UI KECIL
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

    private static class HintField extends JTextField {
        private final String hint;

        HintField(String hint, Font font) {
            this.hint = hint;
            setOpaque(false);
            setBorder(null);
            setFont(font);
            setForeground(TEKS_GELAP);
            setCaretColor(Theme.TITLE_GREEN);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (!getText().isEmpty()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(HINT);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(hint, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    private static class HintPasswordField extends JPasswordField {
        private final String hint;

        HintPasswordField(String hint, Font font) {
            this.hint = hint;
            setOpaque(false);
            setBorder(null);
            setFont(font);
            setForeground(TEKS_GELAP);
            setCaretColor(Theme.TITLE_GREEN);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getPassword().length > 0) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(HINT);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(hint, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Ikon mata: klik untuk menampilkan / menyembunyikan kata sandi. */
    private static class EyeIcon extends JComponent {
        private boolean tampil = false;

        EyeIcon(JPasswordField target) {
            setPreferredSize(new Dimension(32, 32));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    tampil = !tampil;
                    target.setEchoChar(tampil ? (char) 0 : '\u2022');
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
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

    private static class MagnifierIcon extends JComponent {
        MagnifierIcon() { setPreferredSize(new Dimension(34, 34)); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0xB4, 0xBE, 0xA0));
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int cx = getWidth() / 2 - 2, cy = getHeight() / 2 - 2;
            g2.draw(new Ellipse2D.Double(cx - 10, cy - 10, 20, 20));
            g2.drawLine(cx + 8, cy + 8, cx + 15, cy + 15);
            g2.dispose();
        }
    }

    /** Kotak pilihan (dropdown) buatan sendiri supaya tampilannya konsisten dengan desain. */
    private static class DropdownField extends JComponent {
        private final List<String> opsi;
        private final String placeholder;
        private final Color fill, stroke;
        private final int radius;
        private final Consumer<String> onPilih;
        private String nilai;

        DropdownField(List<String> opsi, String placeholder, Color fill, Color stroke,
                      Font font, int radius, Consumer<String> onPilih) {
            this.opsi = opsi;
            this.placeholder = placeholder;
            this.fill = fill;
            this.stroke = stroke;
            this.radius = radius;
            this.onPilih = onPilih;
            setFont(font);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    tampilkanPilihan();
                }
            });
        }

        String getValue() { return nilai; }

        void setValue(String v) {
            nilai = v;
            repaint();
        }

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
                item.addActionListener(e -> {
                    setValue(o);
                    if (onPilih != null) onPilih.accept(o);
                });
                menu.add(item);
            }
            menu.setPopupSize(Math.max(getWidth(), menu.getPreferredSize().width), menu.getPreferredSize().height);
            menu.show(this, 0, getHeight() + 2);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, radius, radius));
            if (stroke != null) {
                g2.setColor(stroke);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new RoundRectangle2D.Double(1, 1, w - 2, h - 2, radius, radius));
            }
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(nilai == null ? HINT : (stroke != null ? Theme.TITLE_GREEN : TEKS_GELAP));
            g2.drawString(nilai == null ? placeholder : nilai, 16, (h - fm.getHeight()) / 2 + fm.getAscent());

            // panah bawah
            g2.setColor(Theme.TITLE_GREEN);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int ax = w - 26, ay = h / 2 - 2;
            g2.drawLine(ax, ay, ax + 6, ay + 6);
            g2.drawLine(ax + 6, ay + 6, ax + 12, ay);
            g2.dispose();
        }
    }

    /** Tombol olive penuh (Tambah Akun). */
    private static class FilledButton extends JButton {
        FilledButton(String teks) {
            super(teks);
            setFont(Theme.font(Font.BOLD, 17));
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getModel().isRollover() ? Theme.TITLE_GREEN : Theme.OLIVE);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 12, 12));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Tombol pil krem dengan garis hijau (Batal / Simpan). */
    private static class OutlineButton extends JButton {
        OutlineButton(String teks) {
            super(teks);
            setFont(Theme.font(Font.BOLD, 15));
            setForeground(Theme.TITLE_GREEN);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(100, 40));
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