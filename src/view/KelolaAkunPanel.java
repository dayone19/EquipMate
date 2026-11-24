package view;

import model.Admin;
import model.Jabatan;
import model.Mahasiswa;
import model.Status;
import service.AkunMahasiswaService;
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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * Halaman admin "Kelola Akun Mahasiswa".
 * Navbar memakai NavbarPanel yang sudah ada.
 *
 * Mengelola akun mahasiswa melalui AkunMahasiswaService.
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
    private static final int AKSI_GAP = 42;
    private static final int AKSI_R = 19;     // radius tombol bulat

    private static final String SEMUA_KELAS = "Semua Kelas";


    private final List<Akun> semuaAkun = new ArrayList<>();
    private final AkunModel model = new AkunModel();
    private final AkunMahasiswaService service = new AkunMahasiswaService();
    private JTable tabel;
    private DropdownField filterKelasDropdown;
    private List<Jabatan> jabatanTersedia = new ArrayList<>();
    private List<Status> statusTersedia = new ArrayList<>();
    private final Set<String> resetSedang = new HashSet<>();
    private String filterKelas = SEMUA_KELAS;
    private String kataKunci = "";

    public KelolaAkunPanel() {
        super(new BorderLayout());
        setBackground(Theme.CREAM);

        add(new NavbarPanel(true), BorderLayout.NORTH); // navbar admin
        add(buatKonten(), BorderLayout.CENTER);

        terapkanFilter();
        muatDataAkun();
    }

    private Admin adminAktif() {
        if (!(SesiPengguna.getPengguna() instanceof Admin)) throw new IllegalStateException("Sesi admin tidak ditemukan. Silakan login kembali.");
        return (Admin) SesiPengguna.getPengguna();
    }

    private void muatDataAkun() {
        Admin admin;
        try { admin = adminAktif(); }
        catch (IllegalStateException e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE); return; }
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() {
                return new Object[]{service.getDaftar(admin), service.getDaftarJabatan(admin), service.getDaftarStatus(admin)};
            }
            @SuppressWarnings("unchecked")
            @Override protected void done() {
                try {
                    Object[] hasil = get();
                    semuaAkun.clear();
                    for (Mahasiswa m : (List<Mahasiswa>) hasil[0]) semuaAkun.add(new Akun(m));
                    jabatanTersedia = (List<Jabatan>) hasil[1];
                    statusTersedia = (List<Status>) hasil[2];
                    if (filterKelasDropdown != null) {
                        List<String> opsi = new ArrayList<>(); opsi.add(SEMUA_KELAS); opsi.addAll(daftarKelas());
                        if (!opsi.contains(filterKelas)) filterKelas = SEMUA_KELAS;
                        filterKelasDropdown.setOptions(opsi);
                        filterKelasDropdown.setValue(filterKelas);
                    }
                    terapkanFilter();
                } catch (Exception e) { tampilkanOperasiGagal("Data akun mahasiswa tidak dapat dimuat.", e); }
            }
        }.execute();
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
        filterKelasDropdown = dd;
        return dd;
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

        int[] lebar = {150, 290, 100, 130, 160, 130, 210};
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
                else if (tombol == 2) nonaktifkanAkun(a);
                else if (tombol == 3) resetSandi(a);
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

    /** 0 = bukan tombol, 1 = Edit, 2 = Nonaktifkan, 3 = Reset password. */
    private int tombolAksiDi(Point p, int row, int col) {
        Rectangle r = tabel.getCellRect(row, col, false);
        double px = p.x - r.x, py = p.y - r.y;
        double cx = r.width / 2.0, cy = r.height / 2.0;
        if (Math.hypot(px - (cx - AKSI_GAP), py - cy) <= AKSI_R + 2) return 1;
        if (Math.hypot(px - cx, py - cy) <= AKSI_R + 2) return 2;
        Akun akun = model.get(row);
        if ("Aktif".equalsIgnoreCase(akun.namaStatus())
                && !resetSedang.contains(akun.nim)
                && Math.hypot(px - (cx + AKSI_GAP), py - cy) <= AKSI_R + 2) return 3;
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

    private void nonaktifkanAkun(Akun a) {
        int pilihan = JOptionPane.showConfirmDialog(SwingUtilities.getWindowAncestor(this),
                "Akun " + a.nama + " akan dinonaktifkan dan tidak dihapus permanen. Lanjutkan?", "Nonaktifkan Akun",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (pilihan != JOptionPane.YES_OPTION) return;
        Admin admin;
        try { admin = adminAktif(); }
        catch (IllegalStateException e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE); return; }
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() { service.nonaktifkan(admin, a.nim); return null; }
            @Override protected void done() {
                try { get(); muatDataAkun(); }
                catch (Exception e) { tampilkanOperasiGagal("Akun mahasiswa tidak dapat dinonaktifkan.", e); }
            }
        }.execute();
    }

    private void resetSandi(Akun akun) {
        if (!"Aktif".equalsIgnoreCase(akun.namaStatus()) || resetSedang.contains(akun.nim)) return;
        String konfirmasi = "Password akun " + akun.nama + " (" + akun.nim
                + ") akan DIGANTI PERMANEN dengan password acak. Password lama tidak dapat dipulihkan. Lanjutkan?";
        int pilihan = JOptionPane.showConfirmDialog(SwingUtilities.getWindowAncestor(this), konfirmasi,
                "Reset Password", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (pilihan != JOptionPane.YES_OPTION) return;
        Admin admin;
        try { admin = adminAktif(); }
        catch (IllegalStateException e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE); return; }
        resetSedang.add(akun.nim);
        if (tabel != null) tabel.repaint();
        new SwingWorker<char[], Void>() {
            @Override protected char[] doInBackground() { return service.resetSandi(admin, akun.nim); }
            @Override protected void done() {
                try {
                    tampilkanSandiBaru(akun, get());
                } catch (Exception e) {
                    tampilkanOperasiGagal("Password akun mahasiswa tidak dapat direset.", e);
                } finally {
                    resetSedang.remove(akun.nim);
                    if (tabel != null) tabel.repaint();
                }
            }
        }.execute();
    }

    private void tampilkanSandiBaru(Akun akun, char[] sandiBaru) {
        JTextField field = new JTextField(new String(sandiBaru), 18);
        field.setEditable(false);
        field.setFont(Theme.font(Font.BOLD, 20));
        field.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel instruksi = new JLabel("<html>Password ini tidak dapat dilihat lagi setelah dialog ditutup.<br>Serahkan ke mahasiswa dan minta ia segera menggantinya lewat Forgot Password di halaman login.</html>");
        instruksi.setFont(Theme.font(Font.PLAIN, 14));
        JPanel isi = new JPanel(new BorderLayout(0, 12));
        isi.setBorder(new EmptyBorder(12, 8, 4, 8));
        isi.add(new JLabel("Password baru untuk " + akun.nama + " (" + akun.nim + ")"), BorderLayout.NORTH);
        isi.add(field, BorderLayout.CENTER);
        isi.add(instruksi, BorderLayout.SOUTH);
        JButton salin = new JButton("Salin");
        JButton tutup = new JButton("Tutup");
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        tombol.add(salin); tombol.add(tutup);
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Password baru", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout(8, 8));
        dialog.add(isi, BorderLayout.CENTER); dialog.add(tombol, BorderLayout.SOUTH);
        salin.addActionListener(e -> {
            try {
                java.awt.datatransfer.StringSelection selection = new java.awt.datatransfer.StringSelection(field.getText());
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, selection);
                JOptionPane.showMessageDialog(dialog, "Password disalin ke clipboard.", "Disalin", JOptionPane.INFORMATION_MESSAGE);
            } catch (IllegalStateException e1) {
                JOptionPane.showMessageDialog(dialog, "Clipboard sedang digunakan. Silakan pilih dan salin password secara manual.", "Clipboard tidak tersedia", JOptionPane.WARNING_MESSAGE);
            }
        });
        tutup.addActionListener(e -> dialog.dispose());
        dialog.getRootPane().setDefaultButton(tutup);
        dialog.pack(); dialog.setLocationRelativeTo(this);
        try { dialog.setVisible(true); }
        finally {
            field.setText("");
            Arrays.fill(sandiBaru, '\0');
            dialog.dispose();
        }
    }

    // =====================================================================
    //  POPUP TAMBAH / EDIT AKUN  (layout dua kolom supaya popup tidak tinggi)
    // =====================================================================
    private void bukaFormAkun(Akun lama) {
        final boolean edit = lama != null;
        if (jabatanTersedia.isEmpty() || statusTersedia.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Data jabatan/status belum berhasil dimuat. Coba buka kembali halaman ini.", "Data belum tersedia", JOptionPane.WARNING_MESSAGE);
            return;
        }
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
        isi.setBorder(new EmptyBorder(20, 28, 18, 28));

        JLabel judul = new JLabel(edit ? "Edit Akun Mahasiswa" : "Tambah Akun Mahasiswa");
        judul.setFont(Theme.font(Font.BOLD, 28));
        judul.setForeground(Theme.TITLE_GREEN);
        judul.setBorder(new EmptyBorder(0, 0, 14, 0));
        isi.add(judul, BorderLayout.NORTH);

        Font f = Theme.font(Font.PLAIN, 16);
        HintField fNim = new HintField("Masukkan NIM", f);
        HintField fNama = new HintField("Masukkan nama lengkap", f);
        HintField fKelas = new HintField("Contoh: Kom A", f);
        HintField fTahun = new HintField("Contoh: 2024", f);
        HintPasswordField fSandi = new HintPasswordField("8-64 karakter, huruf dan angka", f);
        List<String> opsiJabatan = new ArrayList<>();
        for (Jabatan jabatan : jabatanTersedia) opsiJabatan.add(jabatan.getNamaJabatan());
        List<String> opsiStatus = new ArrayList<>();
        for (Status status : statusTersedia) opsiStatus.add(status.getNamaStatus());
        DropdownField dJabatan = new DropdownField(opsiJabatan, "Pilih Jabatan", FIELD_BG, null, f, 10, null);
        DropdownField dStatus = new DropdownField(opsiStatus, "Pilih Status", FIELD_BG, null, f, 10, null);

        if (edit) {
            fNim.setText(lama.nim);
            fNama.setText(lama.nama);
            fNim.setEnabled(false);
            fKelas.setText(lama.kelas);
            fTahun.setText(String.valueOf(lama.tahun));
            dJabatan.setValue(lama.namaJabatan);
            dStatus.setValue(lama.namaStatus);
        }

        // ---- form dua kolom ----
        JPanel grid = new JPanel(new GridLayout(0, 2, 22, 10));
        grid.setOpaque(false);
        grid.add(kolomForm("NIM", kotakField(fNim, null)));
        grid.add(kolomForm("Nama Lengkap", kotakField(fNama, null)));
        grid.add(kolomForm("Kelas", kotakField(fKelas, null)));
        grid.add(kolomForm("Tahun Masuk", kotakField(fTahun, null)));
        if (!edit) grid.add(kolomForm("Kata Sandi", kotakField(fSandi, new EyeIcon(fSandi))));
        grid.add(kolomForm("Jabatan", ukuranField(dJabatan)));
        if (edit) {
            grid.add(kolomForm("Status", ukuranField(dStatus)));
        }
        isi.add(grid, BorderLayout.CENTER);

        // ---- bawah: pesan error (kiri) + tombol (kanan) ----
        JLabel lblError = new JLabel(" ");
        lblError.setFont(Theme.font(Font.PLAIN, 14));
        lblError.setForeground(new Color(0xD3, 0x2F, 0x2F));

        OutlineButton btnBatal = new OutlineButton("Batal");
        OutlineButton btnSimpan = new OutlineButton("Simpan");
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombol.setOpaque(false);
        tombol.add(btnBatal);
        tombol.add(btnSimpan);

        JPanel bawah = new JPanel(new BorderLayout());
        bawah.setOpaque(false);
        bawah.setBorder(new EmptyBorder(8, 0, 0, 0));
        bawah.add(lblError, BorderLayout.WEST);
        bawah.add(tombol, BorderLayout.EAST);
        isi.add(bawah, BorderLayout.SOUTH);

        btnBatal.addActionListener(e -> dialog.dispose());
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);

        btnSimpan.addActionListener(e -> {
            String nim = edit ? lama.nim : fNim.getText().trim();
            String nama = fNama.getText().trim();
            String kelas = fKelas.getText().trim();
            String tahunTxt = fTahun.getText().trim();
            String jabatanNama = dJabatan.getValue();
            String statusNama = edit ? dStatus.getValue() : "Aktif";
            Jabatan jabatan = cariJabatan(jabatanNama);
            Status status = cariStatus(statusNama);
            char[] sandi = edit ? null : fSandi.getPassword();
            if (jabatan == null || status == null) {
                if (sandi != null) java.util.Arrays.fill(sandi, '\0');
                lblError.setText("Pilih jabatan dan status yang tersedia.");
                return;
            }
            btnSimpan.setEnabled(false);
            Admin admin;
            try { admin = adminAktif(); }
            catch (IllegalStateException ex) {
                if (sandi != null) java.util.Arrays.fill(sandi, '\0');
                lblError.setText(ex.getMessage()); btnSimpan.setEnabled(true); return;
            }
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() {
                    if (edit) service.ubah(admin, nim, nama, kelas, tahunTxt, jabatan.getIdJabatan(), status.getIdStatus());
                    else service.tambah(admin, nim, nama, kelas, tahunTxt, jabatan.getIdJabatan(), sandi);
                    return null;
                }
                @Override protected void done() {
                    btnSimpan.setEnabled(true);
                    try { get(); dialog.dispose(); muatDataAkun(); }
                    catch (Exception ex) { tampilkanOperasiGagal("Akun mahasiswa tidak dapat disimpan.", ex, lblError); }
                    finally { if (sandi != null) java.util.Arrays.fill(sandi, '\0'); }
                }
            }.execute();
        });

        dialog.setContentPane(isi);
        dialog.pack();
        dialog.setSize(760, dialog.getHeight());
        dialog.setLocationRelativeTo(pemilik);
        dialog.setVisible(true); // blocking sampai ditutup

        if (root != null) {
            redup.setVisible(false);
            root.setGlassPane(glassLama);
        }
    }

    private Jabatan cariJabatan(String nama) { for (Jabatan j : jabatanTersedia) if (j.getNamaJabatan().equals(nama)) return j; return null; }
    private Status cariStatus(String nama) { for (Status s : statusTersedia) if (s.getNamaStatus().equals(nama)) return s; return null; }

    private void tampilkanOperasiGagal(String pesan, Exception e) { tampilkanOperasiGagal(pesan, e, null); }
    private void tampilkanOperasiGagal(String pesan, Exception e, JLabel lblError) {
        Throwable sebab = e.getCause() == null ? e : e.getCause();
        if (sebab instanceof IllegalArgumentException) {
            if (lblError != null) lblError.setText(sebab.getMessage());
            else JOptionPane.showMessageDialog(this, sebab.getMessage(), "Validasi", JOptionPane.WARNING_MESSAGE);
        } else JOptionPane.showMessageDialog(this, pesan, "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    /** Label + field ditumpuk vertikal, dipakai untuk satu sel di form dua kolom. */
    private JComponent kolomForm(String label, JComponent isi) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JLabel l = new JLabel(label);
        l.setFont(Theme.font(Font.BOLD, 16));
        l.setForeground(Theme.TITLE_GREEN);
        l.setBorder(new EmptyBorder(0, 2, 4, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        isi.setAlignmentX(Component.LEFT_ALIGNMENT);

        p.add(l);
        p.add(isi);
        return p;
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
        String nim, nama, kelas, namaJabatan, namaStatus;
        int tahun, idJabatan, idStatus;

        Akun(Mahasiswa mahasiswa) {
            nim = mahasiswa.getNim(); nama = mahasiswa.getNamaLengkap(); kelas = mahasiswa.getKelas();
            tahun = mahasiswa.getTahunMasuk(); idJabatan = mahasiswa.getJabatan().getIdJabatan();
            idStatus = mahasiswa.getStatus().getIdStatus(); namaJabatan = mahasiswa.getJabatan().getNamaJabatan();
            namaStatus = mahasiswa.getStatus().getNamaStatus();
        }

        String namaJabatan() { return namaJabatan; }
        String namaStatus() { return namaStatus; }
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

    private class AkunRenderer implements TableCellRenderer {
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
                    pill.set(a.namaStatus(), "Aktif".equalsIgnoreCase(a.namaStatus()) ? HIJAU : MERAH);
                    return pill;
                default:
                    aksi.setResetAktif("Aktif".equalsIgnoreCase(a.namaStatus()) && !resetSedang.contains(a.nim));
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

    /** Tombol bulat Edit, Nonaktifkan, dan Reset password. */
    private static class AksiCell extends JComponent {
        private boolean resetAktif;

        void setResetAktif(boolean aktif) { resetAktif = aktif; }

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

            // --- Nonaktifkan ---
            double dx = cx;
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

            if (resetAktif) {
                double kx = cx + AKSI_GAP;
                g2.setColor(new Color(0x3A, 0x6B, 0xA0));
                g2.fill(new Ellipse2D.Double(kx - AKSI_R, cy - AKSI_R, AKSI_R * 2, AKSI_R * 2));
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Ellipse2D.Double(kx - 8, cy - 8, 10, 10));
                g2.drawLine((int) (kx + 1), (int) cy, (int) (kx + 9), (int) cy);
                g2.drawLine((int) (kx + 6), (int) cy, (int) (kx + 6), (int) (cy + 4));
                g2.drawLine((int) (kx + 9), (int) cy, (int) (kx + 9), (int) (cy + 3));
            }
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
            if (getDocument().getLength() > 0) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(HINT);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(hint, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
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
        private List<String> opsi;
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

        void setOptions(List<String> values) {
            opsi = new ArrayList<>(values);
            if (nilai != null && !opsi.contains(nilai)) nilai = SEMUA_KELAS;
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
            setMargin(new Insets(0, 0, 0, 0));   // supaya teks tidak terpotong ("Simp...")
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(110, 40));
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
