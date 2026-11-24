package view;

import model.DetailInventaris;
import model.Mahasiswa;
import service.InventarisService;
import service.PengajuanService;
import service.SesiPengguna;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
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
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Halaman "Daftar Alat" (inventaris) + popup Form Peminjaman.
 * Navbar dipanggil langsung dari NavbarPanel (file terpisah).
 * Data inventaris dimuat melalui InventarisService.
 */
public class InventarisMahasiswaPanel extends JPanel {

    // ===== Warna (di luar Theme) =====
    private static final Color LINE          = new Color(0x2B2B2B);
    private static final Color HIJAU         = new Color(0x6C, 0xC3, 0x2B);
    private static final Color MERAH         = new Color(0xFF, 0x52, 0x52);
    private static final Color ORANYE        = new Color(0xFF, 0xB5, 0x47);
    private static final Color UNGU          = new Color(0xE0, 0xA8, 0xF0);
    private static final Color ABU_DISABLED  = new Color(0xCF, 0xCF, 0xCF);
    private static final Color KONDISI_BAIK  = new Color(0xC9, 0xD4, 0xB6);
    private static final Color KONDISI_RUSAK = new Color(0xF2, 0xBE, 0xC3);
    private static final Color FIELD_BG      = new Color(0xF0, 0xF0, 0xF0);
    private static final Color HINT          = new Color(0x9A, 0x9A, 0x9A);
    private static final Color TOMBOL_BG      = new Color(0xF6, 0xFF, 0xDD);

    private static final String[] KOLOM = {
            "Kode Unik", "Gambar", "Tahun Masuk", "Nama Alat", "Kondisi", "Status", "Jumlah", "Aksi"
    };
    private static final int KOL_AKSI = 7;

    private static final DateTimeFormatter FORMAT_TANGGAL =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final List<Alat> semuaAlat = new ArrayList<>();
    private final AlatModel model = new AlatModel();
    private final InventarisService inventarisService = new InventarisService();
    private final PengajuanService pengajuanService = new PengajuanService();
    private JTable tabel;

    public InventarisMahasiswaPanel() {
        super(new BorderLayout());
        setBackground(Theme.CREAM);
        add(new NavbarPanel(), BorderLayout.NORTH);
        add(buatKonten(), BorderLayout.CENTER);
        muatDataInventaris();
    }

    private void muatDataInventaris() {
        new SwingWorker<List<Alat>, Void>() {
            @Override protected List<Alat> doInBackground() {
                List<Alat> hasil = new ArrayList<>();
                for (DetailInventaris unit : inventarisService.getDaftarUnit()) {
                    if ("Dihapus".equalsIgnoreCase(unit.getStatusBarang().getStatusBarang())) continue;
                    String nama = unit.getNamaUnit() == null || unit.getNamaUnit().isBlank()
                            ? unit.getBarang().getNama() : unit.getNamaUnit();
                    hasil.add(new Alat(unit.getIdUnit(), unit.getKodeInventaris(), ikonUntuk(nama), unit.getBarang().getTahunMasuk(),
                            nama, unit.getKondisi().getJenisKondisi(), unit.getStatusBarang().getStatusBarang(),
                            unit.isTersedia() ? 1 : 0, GambarInventaris.decode(unit.getGambar())));
                }
                return hasil;
            }
            @Override protected void done() {
                try { semuaAlat.clear(); semuaAlat.addAll(get()); filter(""); }
                catch (Exception e) {
                    JOptionPane.showMessageDialog(InventarisMahasiswaPanel.this,
                            "Data inventaris tidak dapat dimuat. Periksa koneksi database.", "Kesalahan", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private static String ikonUntuk(String nama) {
        String n = nama.toLowerCase(Locale.ROOT);
        if (n.contains("kamera")) return "kamera";
        if (n.contains("proyektor")) return "proyektor";
        return "laptop";
    }
    //  LAYOUT HALAMAN
    // =====================================================================
    private JComponent buatKonten() {
        JPanel konten = new JPanel(new BorderLayout());
        konten.setOpaque(false);
        konten.setBorder(new EmptyBorder(24, 24, 28, 24));

        // --- judul + subjudul + search ---
        JPanel atas = new JPanel();
        atas.setOpaque(false);
        atas.setLayout(new BoxLayout(atas, BoxLayout.Y_AXIS));
        atas.setBorder(new EmptyBorder(0, 40, 0, 0));

        JLabel judul = new JLabel("Daftar Alat");
        judul.setFont(Theme.font(Font.BOLD, 44));
        judul.setForeground(Theme.TITLE_GREEN);
        judul.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Cari dan lihat ketersediaan peralatan kampus di sini");
        sub.setFont(Theme.font(Font.PLAIN, 22));
        sub.setForeground(Theme.TITLE_GREEN);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel barisSearch = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        barisSearch.setOpaque(false);
        barisSearch.setAlignmentX(Component.LEFT_ALIGNMENT);
        barisSearch.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        barisSearch.add(buatSearchBar());

        atas.add(judul);
        atas.add(sub);
        atas.add(Box.createVerticalStrut(34));
        atas.add(barisSearch);

        konten.add(atas, BorderLayout.NORTH);

        // --- tabel ---
        JPanel wrapTabel = new JPanel(new BorderLayout());
        wrapTabel.setOpaque(false);
        wrapTabel.setBorder(new EmptyBorder(34, 0, 0, 0));
        wrapTabel.add(buatTabel(), BorderLayout.CENTER);
        konten.add(wrapTabel, BorderLayout.CENTER);

        return konten;
    }

    private JComponent buatSearchBar() {
        RoundedPanel bar = new RoundedPanel(new BorderLayout(10, 0), Theme.CREAM, Theme.OLIVE, 2, 16);
        bar.setBorder(new EmptyBorder(0, 14, 0, 14));
        bar.setPreferredSize(new Dimension(600, 56));

        HintField field = new HintField("Cari nama alat...", Theme.font(Font.PLAIN, 21));
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { filter(field.getText()); }
            @Override public void removeUpdate(DocumentEvent e)  { filter(field.getText()); }
            @Override public void changedUpdate(DocumentEvent e) { filter(field.getText()); }
        });

        bar.add(new MagnifierIcon(), BorderLayout.WEST);
        bar.add(field, BorderLayout.CENTER);
        return bar;
    }

    private void filter(String query) {
        String k = query == null ? "" : query.trim().toLowerCase();
        List<Alat> hasil = new ArrayList<>();
        for (Alat a : semuaAlat) {
            if (a.nama.toLowerCase().contains(k)) hasil.add(a);
        }
        model.setData(hasil);
    }

    private JComponent buatTabel() {
        tabel = new JTable(model) {
            // gambar baris kosong supaya grid tetap penuh seperti di desain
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
                // hapus garis grid paling kanan (sudah ada border rounded)
                g.setColor(getBackground());
                g.fillRect(getWidth() - 1, 0, 1, getHeight());
            }
        };
        tabel.setRowHeight(88);
        tabel.setBackground(Theme.CREAM);
        tabel.setOpaque(true);
        tabel.setGridColor(LINE);
        tabel.setShowGrid(true);
        tabel.setIntercellSpacing(new Dimension(1, 1));
        tabel.setRowSelectionAllowed(false);
        tabel.setFocusable(false);
        tabel.setFillsViewportHeight(true);
        tabel.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabel.setDefaultRenderer(Object.class, new AlatRenderer());

        int[] lebar = {110, 130, 120, 220, 120, 140, 110, 130};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }

        // header
        JTableHeader header = tabel.getTableHeader();
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);
        header.setPreferredSize(new Dimension(0, 70));
        header.setDefaultRenderer(new HeaderRenderer());

        // klik tombol Pinjam + kursor tangan
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                int col = tabel.columnAtPoint(e.getPoint());
                if (row < 0 || col != KOL_AKSI) return;
                Alat a = model.get(row);
                if (a.jumlah > 0) bukaFormPeminjaman(a);
            }
        });
        tabel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                int col = tabel.columnAtPoint(e.getPoint());
                boolean bisaKlik = row >= 0 && col == KOL_AKSI && model.get(row).jumlah > 0;
                tabel.setCursor(Cursor.getPredefinedCursor(bisaKlik ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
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
    //  POPUP FORM PEMINJAMAN
    // =====================================================================
    private void bukaFormPeminjaman(Alat alat) {
        Window pemilik = SwingUtilities.getWindowAncestor(this);
        JRootPane root = SwingUtilities.getRootPane(this);

        // lapisan redup di belakang popup (navbar ikut redup, seperti desain)
        Component glassLama = root != null ? root.getGlassPane() : null;
        JComponent redup = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(250, 255, 234, 205));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        redup.addMouseListener(new MouseAdapter() { }); // telan klik
        if (root != null) {
            root.setGlassPane(redup);
            redup.setVisible(true);
        }

        JDialog dialog = new JDialog(pemilik, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        RoundedPanel isi = new RoundedPanel(new BorderLayout(), Color.WHITE, Theme.TITLE_GREEN, 3, 18);
        isi.setBorder(new EmptyBorder(24, 30, 22, 30));

        JPanel kolom = new JPanel();
        kolom.setOpaque(false);
        kolom.setLayout(new BoxLayout(kolom, BoxLayout.Y_AXIS));

        // judul
        JLabel judul = new JLabel("Form Peminjaman");
        judul.setFont(Theme.font(Font.BOLD, 30));
        judul.setForeground(Theme.TITLE_GREEN);
        judul.setAlignmentX(Component.LEFT_ALIGNMENT);
        kolom.add(judul);
        kolom.add(Box.createVerticalStrut(14));

        // info alat
        kolom.add(buatInfoAlat(alat));
        kolom.add(Box.createVerticalStrut(22));

        // field
        Mahasiswa mahasiswa = SesiPengguna.getPengguna() instanceof Mahasiswa
                ? (Mahasiswa) SesiPengguna.getPengguna() : null;
        HintField fNama = new HintField("masukkan nama", Theme.font(Font.PLAIN, 16));
        if (mahasiswa != null) fNama.setText(mahasiswa.getNamaLengkap());
        fNama.setEditable(false);
        HintField fPinjam = new HintField("masukkan tanggal", Theme.font(Font.PLAIN, 16));
        HintField fKembali = new HintField("masukkan tanggal", Theme.font(Font.PLAIN, 16));
        HintTextArea fAlasan = new HintTextArea("Contoh: Dipakai untuk tugas praktikum Jaringan Komputer");
        fAlasan.setFont(Theme.font(Font.PLAIN, 15));
        fAlasan.setLineWrap(true);
        fAlasan.setWrapStyleWord(true);
        fAlasan.setForeground(Theme.TITLE_GREEN);
        fAlasan.setCaretColor(Theme.TITLE_GREEN);
        fAlasan.setOpaque(false);
        fAlasan.setBorder(null);

        kolom.add(buatLabelField("Nama"));
        kolom.add(buatFieldPanel(fNama, false));
        kolom.add(Box.createVerticalStrut(12));
        kolom.add(buatLabelField("Tanggal Pinjam"));
        kolom.add(buatFieldPanel(fPinjam, true));
        kolom.add(Box.createVerticalStrut(12));
        kolom.add(buatLabelField("Tanggal Kembali"));
        kolom.add(buatFieldPanel(fKembali, true));
        kolom.add(Box.createVerticalStrut(12));
        kolom.add(buatLabelField("Alasan Peminjaman"));
        kolom.add(buatAreaPanel(fAlasan));

        // pesan error
        JLabel lblError = new JLabel(" ");
        lblError.setFont(Theme.font(Font.PLAIN, 14));
        lblError.setForeground(new Color(0xD3, 0x2F, 0x2F));
        lblError.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblError.setBorder(new EmptyBorder(10, 2, 0, 0));
        kolom.add(lblError);

        // tombol
        RoundButton btnBatal = new RoundButton("Batal");
        RoundButton btnAjukan = new RoundButton("Ajukan");
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombol.setOpaque(false);
        tombol.setAlignmentX(Component.LEFT_ALIGNMENT);
        tombol.setBorder(new EmptyBorder(6, 0, 0, 0));
        tombol.add(btnBatal);
        tombol.add(btnAjukan);
        kolom.add(tombol);

        isi.add(kolom, BorderLayout.CENTER);
        dialog.setContentPane(isi);
        dialog.pack();
        dialog.setSize(540, dialog.getHeight());

        btnBatal.addActionListener(e -> dialog.dispose());
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);

        btnAjukan.addActionListener(e -> {
            String nama = fNama.getText().trim();
            LocalDate pinjam = parseTanggal(fPinjam.getText());
            LocalDate kembali = parseTanggal(fKembali.getText());
            String alasan = fAlasan.getText().trim();

            if (nama.isEmpty()) {
                lblError.setText("Nama wajib diisi.");
            } else if (pinjam == null || kembali == null) {
                lblError.setText("Tanggal harus berformat dd/MM/yyyy (atau pilih lewat ikon kalender).");
            } else if (pinjam.isBefore(LocalDate.now())) {
                lblError.setText("Tanggal pinjam tidak boleh sebelum hari ini.");
            } else if (kembali.isBefore(pinjam)) {
                lblError.setText("Tanggal kembali tidak boleh sebelum tanggal pinjam.");
            } else if (alasan.isEmpty()) {
                lblError.setText("Alasan peminjaman wajib diisi.");
            } else {
                if (mahasiswa == null) {
                    lblError.setText("Sesi mahasiswa tidak ditemukan. Silakan login kembali.");
                    return;
                }
                btnAjukan.setEnabled(false);
                new SwingWorker<Integer, Void>() {
                    @Override protected Integer doInBackground() {
                        return pengajuanService.ajukan(mahasiswa, alat.idUnit, pinjam, kembali, alasan);
                    }
                    @Override protected void done() {
                        btnAjukan.setEnabled(true);
                        try {
                            int id = get();
                            dialog.dispose();
                            muatDataInventaris();
                            JOptionPane.showMessageDialog(pemilik, "Pengajuan #" + id + " berhasil dikirim dan menunggu persetujuan.",
                                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
                        } catch (Exception ex) {
                            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                            lblError.setText(cause.getMessage() == null ? "Pengajuan gagal disimpan." : cause.getMessage());
                        }
                    }
                }.execute();
            }
        });

        dialog.setLocationRelativeTo(pemilik);
        dialog.setVisible(true); // blocking sampai ditutup

        if (root != null) {
            redup.setVisible(false);
            root.setGlassPane(glassLama);
        }
    }

    private JComponent buatInfoAlat(Alat alat) {
        JPanel baris = new JPanel(new BorderLayout(16, 0));
        baris.setOpaque(false);
        baris.setAlignmentX(Component.LEFT_ALIGNMENT);
        baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));

        // kotak gambar
        JComponent gambar = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(FIELD_BG);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 8, 8));
                gambarIkon(g2, alat.ikon, (getWidth() - 92) / 2, (getHeight() - 66) / 2, 92, 66);
                g2.dispose();
            }
        };
        gambar.setPreferredSize(new Dimension(104, 98));
        baris.add(gambar, BorderLayout.WEST);

        // teks di kanan
        JPanel kanan = new JPanel();
        kanan.setOpaque(false);
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.Y_AXIS));

        JLabel nama = new JLabel(alat.nama);
        nama.putClientProperty("html.disable", Boolean.TRUE);
        nama.setFont(Theme.font(Font.BOLD, 22));
        nama.setForeground(Theme.TITLE_GREEN);
        nama.setAlignmentX(Component.LEFT_ALIGNMENT);

        Pill status = new Pill();
        status.set(alat.status, new Color(0xD5, 0xDC, 0xC4), Theme.TITLE_GREEN, 0, true);
        status.dot = warnaStatus(alat.status);
        status.setPreferredSize(new Dimension(170, 34));
        status.setMaximumSize(new Dimension(170, 34));
        status.setAlignmentX(Component.LEFT_ALIGNMENT);
        status.leftAligned = true;

        JLabel stok = new JLabel("Stok: " + alat.jumlah + " unit");
        stok.setFont(Theme.font(Font.PLAIN, 16));
        stok.setForeground(Theme.TITLE_GREEN);
        stok.setAlignmentX(Component.LEFT_ALIGNMENT);

        kanan.add(Box.createVerticalStrut(2));
        kanan.add(nama);
        kanan.add(Box.createVerticalStrut(4));
        kanan.add(status);
        kanan.add(Box.createVerticalStrut(4));
        kanan.add(stok);
        baris.add(kanan, BorderLayout.CENTER);
        return baris;
    }

    private JLabel buatLabelField(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(Theme.font(Font.BOLD, 17));
        l.setForeground(Theme.TITLE_GREEN);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(new EmptyBorder(0, 2, 6, 0));
        return l;
    }

    private JComponent buatFieldPanel(HintField field, boolean denganKalender) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(8, 0), FIELD_BG, null, 0, 10);
        p.setBorder(new EmptyBorder(0, 14, 0, 8));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setPreferredSize(new Dimension(0, 46));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        p.add(field, BorderLayout.CENTER);

        if (denganKalender) {
            CalendarIcon ikon = new CalendarIcon();
            ikon.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    tampilkanKalender(ikon, field);
                }
            });
            p.add(ikon, BorderLayout.EAST);
        }
        return p;
    }

    /** Kotak abu-abu berisi kotak teks beberapa baris (untuk Alasan Peminjaman). */
    private JComponent buatAreaPanel(JTextArea area) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(), FIELD_BG, null, 0, 10);
        p.setBorder(new EmptyBorder(10, 14, 10, 14));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setPreferredSize(new Dimension(0, 84));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        p.add(area, BorderLayout.CENTER);
        return p;
    }

    private static LocalDate parseTanggal(String teks) {
        try {
            return LocalDate.parse(teks.trim(), FORMAT_TANGGAL);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // ----- kalender kecil (popup) -----
    private void tampilkanKalender(Component anchor, HintField target) {
        LocalDate awal = parseTanggal(target.getText());
        if (awal == null) awal = LocalDate.now();

        JPopupMenu pop = new JPopupMenu();
        pop.setBackground(Color.WHITE);
        pop.setBorder(BorderFactory.createLineBorder(Theme.OLIVE));

        JPanel wadah = new JPanel(new BorderLayout());
        wadah.setBackground(Color.WHITE);
        wadah.setBorder(new EmptyBorder(8, 8, 8, 8));
        isiKalender(wadah, pop, YearMonth.from(awal), target);
        pop.add(wadah);

        pop.show(anchor, anchor.getWidth() - pop.getPreferredSize().width, anchor.getHeight() + 6);
    }

    private void isiKalender(JPanel wadah, JPopupMenu pop, YearMonth bulan, HintField target) {
        wadah.removeAll();
        Locale id = Locale.forLanguageTag("id-ID");

        // header bulan
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JLabel prev = navLabel("<");
        JLabel next = navLabel(">");
        String namaBulan = bulan.getMonth().getDisplayName(TextStyle.FULL, id);
        JLabel judul = new JLabel(namaBulan + " " + bulan.getYear(), SwingConstants.CENTER);
        judul.setFont(Theme.font(Font.BOLD, 15));
        judul.setForeground(Theme.TITLE_GREEN);
        prev.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { isiKalender(wadah, pop, bulan.minusMonths(1), target); }
        });
        next.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { isiKalender(wadah, pop, bulan.plusMonths(1), target); }
        });
        head.add(prev, BorderLayout.WEST);
        head.add(judul, BorderLayout.CENTER);
        head.add(next, BorderLayout.EAST);
        wadah.add(head, BorderLayout.NORTH);

        // grid hari (selalu 7 kolom x 7 baris biar ukuran tetap)
        JPanel grid = new JPanel(new GridLayout(7, 7, 2, 2));
        grid.setOpaque(false);
        grid.setBorder(new EmptyBorder(6, 0, 0, 0));
        String[] hari = {"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"};
        for (String h : hari) {
            JLabel l = new JLabel(h, SwingConstants.CENTER);
            l.setFont(Theme.font(Font.BOLD, 12));
            l.setForeground(Theme.OLIVE);
            grid.add(l);
        }
        int offset = bulan.atDay(1).getDayOfWeek().getValue() - 1;
        int jumlahHari = bulan.lengthOfMonth();
        LocalDate hariIni = LocalDate.now();
        for (int i = 0; i < 42; i++) {
            int tgl = i - offset + 1;
            if (tgl < 1 || tgl > jumlahHari) {
                grid.add(new JLabel(""));
                continue;
            }
            LocalDate d = bulan.atDay(tgl);
            JLabel l = new JLabel(String.valueOf(tgl), SwingConstants.CENTER);
            l.setFont(Theme.font(Font.PLAIN, 14));
            l.setPreferredSize(new Dimension(34, 28));
            l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            l.setOpaque(true);
            boolean isHariIni = d.equals(hariIni);
            l.setBackground(isHariIni ? new Color(0xD5, 0xDC, 0xC4) : Color.WHITE);
            l.setForeground(Theme.TITLE_GREEN);
            l.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    target.setText(d.format(FORMAT_TANGGAL));
                    pop.setVisible(false);
                }
                @Override
                public void mouseEntered(MouseEvent e) { l.setBackground(new Color(0xE6, 0xEE, 0xCF)); }
                @Override
                public void mouseExited(MouseEvent e) {
                    l.setBackground(isHariIni ? new Color(0xD5, 0xDC, 0xC4) : Color.WHITE);
                }
            });
            grid.add(l);
        }
        wadah.add(grid, BorderLayout.CENTER);
        wadah.revalidate();
        wadah.repaint();
    }

    private JLabel navLabel(String t) {
        JLabel l = new JLabel(t, SwingConstants.CENTER);
        l.setFont(Theme.font(Font.BOLD, 16));
        l.setForeground(Theme.OLIVE);
        l.setPreferredSize(new Dimension(30, 26));
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return l;
    }

    // =====================================================================
    //  WARNA STATUS / KONDISI
    // =====================================================================
    private static Color warnaStatus(String status) {
        switch (status) {
            case "Tersedia":  return HIJAU;
            case "Dipinjam":  return MERAH;
            case "Diajukan":  return ORANYE;
            default:          return UNGU; // Tidak Tersedia
        }
    }

    private static Color warnaKondisi(String kondisi) {
        return "Rusak".equals(kondisi) ? KONDISI_RUSAK : KONDISI_BAIK;
    }

    // =====================================================================
    //  MODEL DATA
    // =====================================================================
    /** Satu baris alat (dummy). Nanti bisa diganti gabungan BarangInventaris + DetailInventaris. */
    private static class Alat {
        final String kode, ikon, nama, kondisi, status;
        final int idUnit, tahun, jumlah;
        final BufferedImage gambar;

        Alat(int idUnit, String kode, String ikon, int tahun, String nama, String kondisi, String status, int jumlah, BufferedImage gambar) {
            this.idUnit = idUnit;
            this.kode = kode;
            this.ikon = ikon;
            this.tahun = tahun;
            this.nama = nama;
            this.kondisi = kondisi;
            this.status = status;
            this.jumlah = jumlah;
            this.gambar = gambar;
        }
    }

    private static class AlatModel extends AbstractTableModel {
        private List<Alat> data = new ArrayList<>();

        void setData(List<Alat> baru) {
            data = new ArrayList<>(baru);
            fireTableDataChanged();
        }

        Alat get(int row) { return data.get(row); }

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
            label.setFont(Theme.font(Font.BOLD, 16));
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int row, int col) {
            label.setText(String.valueOf(v));
            int kanan = col == t.getColumnCount() - 1 ? 0 : 1;
            label.setBorder(BorderFactory.createMatteBorder(0, 0, 1, kanan, LINE));
            return label;
        }
    }

    private static class AlatRenderer implements TableCellRenderer {
        private final JLabel label = new JLabel("", SwingConstants.CENTER);
        private final Pill pill = new Pill();
        private final IconCell ikon = new IconCell();

        AlatRenderer() {
            label.setOpaque(false);
            label.putClientProperty("html.disable", Boolean.TRUE);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int row, int col) {
            Alat a = (Alat) v;
            switch (col) {
                case 0:
                    return teks(a.kode, Font.PLAIN, 16);
                case 1:
                    ikon.jenis = a.ikon;
                    ikon.gambar = a.gambar;
                    return ikon;
                case 2:
                    return teks(String.valueOf(a.tahun), Font.PLAIN, 16);
                case 3:
                    return teks(a.nama, Font.BOLD, 16);
                case 4:
                    pill.set(a.kondisi, warnaKondisi(a.kondisi), Color.WHITE, 96, false);
                    return pill;
                case 5:
                    pill.set(a.status, warnaStatus(a.status), Color.WHITE, 104, false);
                    return pill;
                case 6:
                    return teks(String.valueOf(a.jumlah), Font.BOLD, 16);
                default:
                    pill.set("Pinjam", a.jumlah > 0 ? HIJAU : ABU_DISABLED, Color.WHITE, 100, false);
                    return pill;
            }
        }

        private JLabel teks(String t, int style, int size) {
            label.setText(t);
            label.setFont(Theme.font(style, size));
            label.setForeground(Theme.TITLE_GREEN);
            return label;
        }
    }

    /** Pil berwarna (Kondisi / Status / tombol Pinjam). */
    private static class Pill extends JComponent {
        private String teks = "";
        private Color bg = Color.GRAY, fg = Color.WHITE;
        private int lebarMin = 0;
        private boolean tebal = false;
        Color dot = null;
        boolean leftAligned = false;

        void set(String teks, Color bg, Color fg, int lebarMin, boolean tebal) {
            this.teks = teks;
            this.bg = bg;
            this.fg = fg;
            this.lebarMin = lebarMin;
            this.tebal = tebal;
            this.dot = null;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(Theme.font(tebal ? Font.BOLD : Font.PLAIN, tebal ? 17 : 15));
            FontMetrics fm = g2.getFontMetrics();

            int dotW = dot != null ? 22 : 0;
            int w = Math.max(lebarMin, fm.stringWidth(teks) + dotW + 36);
            w = Math.min(w, getWidth() - 4);
            if (leftAligned) w = getWidth();
            int h = Math.min(getHeight() - 4, 36);
            int x = leftAligned ? 0 : (getWidth() - w) / 2;
            int y = (getHeight() - h) / 2;

            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(x, y, w, h, h, h));

            int tw = fm.stringWidth(teks) + dotW;
            int tx = leftAligned ? x + 16 : x + (w - tw) / 2;
            if (dot != null) {
                g2.setColor(dot);
                g2.fill(new Ellipse2D.Double(tx, y + h / 2.0 - 5, 10, 10));
                tx += dotW;
            }
            g2.setColor(fg);
            g2.drawString(teks, tx, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    private static class IconCell extends JComponent {
        String jenis = "";
        BufferedImage gambar;

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int x = (getWidth() - 96) / 2, y = (getHeight() - 68) / 2;
            if (gambar != null) {
                double scale = Math.min(96.0 / gambar.getWidth(), 68.0 / gambar.getHeight());
                int w = Math.max(1, (int) Math.round(gambar.getWidth() * scale));
                int h = Math.max(1, (int) Math.round(gambar.getHeight() * scale));
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.drawImage(gambar, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, this);
            } else {
                gambarIkon(g2, jenis, x, y, 96, 68);
            }
            g2.dispose();
        }
    }

    // =====================================================================
    //  KOMPONEN UI KECIL
    // =====================================================================
    /** Panel dengan sudut membulat + garis tepi. */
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

    /** JTextField transparan dengan teks petunjuk (placeholder). */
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
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(HINT);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(hint, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** JTextArea transparan dengan teks petunjuk (placeholder), untuk Alasan Peminjaman. */
    private static class HintTextArea extends JTextArea {
        private final String hint;

        HintTextArea(String hint) { this.hint = hint; }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (!getText().isEmpty()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(HINT);
            g2.setFont(getFont());
            g2.drawString(hint, getInsets().left, getInsets().top + g2.getFontMetrics().getAscent());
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

    private static class CalendarIcon extends JComponent {
        CalendarIcon() {
            setPreferredSize(new Dimension(34, 34));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int s = Math.min(getWidth(), getHeight());
            int ox = (getWidth() - s) / 2, oy = (getHeight() - s) / 2;
            g2.setColor(new Color(0xD5, 0xDC, 0xC4));
            g2.fill(new Ellipse2D.Double(ox, oy, s, s));

            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(new RoundRectangle2D.Double(ox + s * 0.27, oy + s * 0.30, s * 0.46, s * 0.40, 4, 4));
            g2.drawLine((int) (ox + s * 0.27), (int) (oy + s * 0.42), (int) (ox + s * 0.73), (int) (oy + s * 0.42));
            g2.drawLine((int) (ox + s * 0.38), (int) (oy + s * 0.24), (int) (ox + s * 0.38), (int) (oy + s * 0.34));
            g2.drawLine((int) (ox + s * 0.62), (int) (oy + s * 0.24), (int) (ox + s * 0.62), (int) (oy + s * 0.34));
            g2.dispose();
        }
    }

    private static class RoundButton extends JButton {
        RoundButton(String teks) {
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

    // =====================================================================
    //  GAMBAR ALAT (placeholder gambar, digambar manual)
    //  Kalau nanti sudah ada file foto, ganti isi method ini dengan g.drawImage(...)
    // =====================================================================
    private static void gambarIkon(Graphics2D g, String jenis, int x, int y, int w, int h) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        switch (jenis) {
            case "kamera": {
                g.setColor(new Color(0x3C3C3C));
                g.fill(new RoundRectangle2D.Double(x + w * 0.04, y + h * 0.22, w * 0.92, h * 0.68, 12, 12));
                g.setColor(new Color(0xB9BDC2));
                g.fill(new RoundRectangle2D.Double(x + w * 0.04, y + h * 0.22, w * 0.92, h * 0.20, 10, 10));
                g.fill(new RoundRectangle2D.Double(x + w * 0.14, y + h * 0.08, w * 0.22, h * 0.18, 4, 4));
                double cx = x + w * 0.5, cy = y + h * 0.60;
                g.setColor(new Color(0x9AA0A6));
                g.fill(new Ellipse2D.Double(cx - h * 0.34, cy - h * 0.34, h * 0.68, h * 0.68));
                g.setColor(new Color(0x2A2A2A));
                g.fill(new Ellipse2D.Double(cx - h * 0.24, cy - h * 0.24, h * 0.48, h * 0.48));
                g.setColor(new Color(0x5F7FA8));
                g.fill(new Ellipse2D.Double(cx - h * 0.11, cy - h * 0.11, h * 0.22, h * 0.22));
                break;
            }
            case "proyektor": {
                g.setColor(new Color(0x7B91B3));
                g.fill(new RoundRectangle2D.Double(x + w * 0.04, y + h * 0.20, w * 0.92, h * 0.62, 16, 16));
                double cx = x + w * 0.28, cy = y + h * 0.51;
                g.setColor(new Color(0xEAF0F7));
                g.fill(new Ellipse2D.Double(cx - h * 0.27, cy - h * 0.27, h * 0.54, h * 0.54));
                g.setColor(new Color(0x1F4E8C));
                g.fill(new Ellipse2D.Double(cx - h * 0.17, cy - h * 0.17, h * 0.34, h * 0.34));
                g.setColor(new Color(0xDDE6F2));
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (double fy : new double[]{0.36, 0.50, 0.64}) {
                    g.drawLine((int) (x + w * 0.62), (int) (y + h * fy), (int) (x + w * 0.86), (int) (y + h * fy));
                }
                break;
            }
            default: { // laptop
                g.setColor(new Color(0xBFD8F2));
                g.fill(new RoundRectangle2D.Double(x + w * 0.12, y + h * 0.04, w * 0.76, h * 0.70, 8, 8));
                g.setColor(new Color(0x6B7C93));
                g.setStroke(new BasicStroke(2f));
                g.draw(new RoundRectangle2D.Double(x + w * 0.12, y + h * 0.04, w * 0.76, h * 0.70, 8, 8));
                Path2D base = new Path2D.Double();
                base.moveTo(x + w * 0.04, y + h * 0.78);
                base.lineTo(x + w * 0.96, y + h * 0.78);
                base.lineTo(x + w * 0.88, y + h * 0.94);
                base.lineTo(x + w * 0.12, y + h * 0.94);
                base.closePath();
                g.setColor(new Color(0xC7CDD6));
                g.fill(base);
                g.setColor(new Color(0x8A93A0));
                g.draw(base);
                break;
            }
        }
    }
}
