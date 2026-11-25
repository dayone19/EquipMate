package view;

import model.DetailRiwayat;
import model.HasilHalaman;
import model.RiwayatPeminjaman;
import service.RiwayatService;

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
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Halaman read-only riwayat peminjaman untuk admin.
 *
 * Tampilan mengikuti bahasa desain halaman Pengajuan:
 *  - judul di tengah, bar pencarian + dropdown status + tombol Muat ulang
 *  - tabel dalam kotak bulat dengan header krem, pil status berwarna
 *  - klik baris membuka popup "Detail riwayat" (tanpa JOptionPane)
 *  - paging "Sebelumnya / Halaman x dari y / Berikutnya"
 */
public final class RiwayatAdminPanel extends JPanel {

    // ===== Warna (sama dengan PengajuanAdminPanel) =====
    private static final Color LINE          = new Color(0x2B, 0x2B, 0x2B);
    private static final Color HIJAU         = new Color(0x6C, 0xC3, 0x2B);
    private static final Color MERAH         = new Color(0xFF, 0x4D, 0x4D);
    private static final Color ORANYE        = new Color(0xFF, 0xB7, 0x4D);
    private static final Color UNGU          = new Color(0xE0, 0xA8, 0xF0);
    private static final Color TOMBOL_DETAIL = new Color(0xC9, 0xD4, 0xB6);
    private static final Color FIELD_BG      = new Color(0xF0, 0xF0, 0xF0);
    private static final Color HINT          = new Color(0x9A, 0x9A, 0x9A);
    private static final Color TOMBOL_BG     = new Color(0xF6, 0xFF, 0xDD);
    private static final Color TEKS_GELAP    = new Color(0x22, 0x22, 0x22);
    private static final Color TEKS_KECIL    = new Color(0x7B, 0x8A, 0x5C);
    private static final Color ITEM_AKTIF    = new Color(0xE6, 0xEE, 0xCF);

    private static final String DASH = "\u2013";
    private static final String[] KOLOM = {
            "ID", "Tanggal pinjam", "Rencana kembali", "Dikembalikan",
            "Mahasiswa", "Unit", "Status", "Keterlambatan", "Aksi"
    };
    private static final int ROW_HEIGHT = 64;
    private static final String ST_DIPINJAM = "Dipinjam";
    private static final List<String> PILIHAN_STATUS = java.util.Arrays.asList("Semua", "Dipinjam", "Selesai");

    private static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("d/M/uuuu");

    private final RiwayatService service = new RiwayatService();
    private final TabelModel model = new TabelModel();
    private final HintField cari = new HintField("Cari nama, NIM, atau unit...", Theme.font(Font.PLAIN, 19));
    private final JLabel pesan = new JLabel(" ");
    private final JLabel halamanLabel = new JLabel("Halaman 1 dari 1");
    private final OutlineButton sebelumnya = new OutlineButton("Sebelumnya");
    private final OutlineButton berikutnya = new OutlineButton("Berikutnya");
    private Timer timerCari;
    private SwingWorker<HasilHalaman<RiwayatPeminjaman>, Void> pemuatAktif;
    private String filterStatus = "Semua";
    private int halaman = 1, jumlahHalaman = 1;
    private long nomorPermintaan;

    public RiwayatAdminPanel() {
        super(new BorderLayout());
        setBackground(Theme.CREAM);

        JPanel konten = new JPanel(new BorderLayout(0, 16));
        konten.setOpaque(false);
        konten.setBorder(new EmptyBorder(22, 32, 18, 32));
        konten.add(buatAtas(), BorderLayout.NORTH);
        konten.add(buatTabel(), BorderLayout.CENTER);
        konten.add(buatBawah(), BorderLayout.SOUTH);
        add(konten, BorderLayout.CENTER);

        timerCari = new Timer(300, e -> { halaman = 1; muatData(); });
        timerCari.setRepeats(false);
        cari.getDocument().addDocumentListener(new DocumentListener() {
            private void berubah() { timerCari.restart(); }
            @Override public void insertUpdate(DocumentEvent e)  { berubah(); }
            @Override public void removeUpdate(DocumentEvent e)  { berubah(); }
            @Override public void changedUpdate(DocumentEvent e) { berubah(); }
        });

        muatData();
    }

    // =====================================================================
    //  LAYOUT
    // =====================================================================
    private JComponent buatAtas() {
        JPanel atas = new JPanel(new BorderLayout());
        atas.setOpaque(false);

        JLabel judul = new JLabel("Riwayat Peminjaman", SwingConstants.CENTER);
        judul.setFont(Theme.font(Font.BOLD, 34));
        judul.setForeground(Theme.TITLE_GREEN);
        judul.setBorder(new EmptyBorder(0, 0, 18, 0));
        atas.add(judul, BorderLayout.NORTH);

        JPanel baris = new JPanel(new BorderLayout());
        baris.setOpaque(false);

        JPanel kiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        kiri.setOpaque(false);
        kiri.add(buatSearchBar());
        kiri.add(Box.createHorizontalStrut(16));
        kiri.add(buatFilterStatus());
        baris.add(kiri, BorderLayout.WEST);

        RefreshButton muat = new RefreshButton("Muat ulang");
        muat.setPreferredSize(new Dimension(160, 48));
        muat.addActionListener(e -> { halaman = 1; muatData(); });
        JPanel kanan = new JPanel(new GridBagLayout());
        kanan.setOpaque(false);
        kanan.add(muat);
        baris.add(kanan, BorderLayout.EAST);

        atas.add(baris, BorderLayout.CENTER);
        return atas;
    }

    private JComponent buatSearchBar() {
        RoundedPanel bar = new RoundedPanel(new BorderLayout(10, 0), Theme.CREAM, Theme.OLIVE, 2, 16);
        bar.setBorder(new EmptyBorder(0, 14, 0, 14));
        bar.setPreferredSize(new Dimension(480, 52));
        bar.add(new MagnifierIcon(), BorderLayout.WEST);
        bar.add(cari, BorderLayout.CENTER);
        return bar;
    }

    private JComponent buatFilterStatus() {
        DropdownField dd = new DropdownField(PILIHAN_STATUS, "Status: ", Theme.CREAM, Theme.OLIVE,
                Theme.font(Font.PLAIN, 19), 16, pilihan -> {
            filterStatus = pilihan;
            halaman = 1;
            muatData();
        });
        dd.setValue("Semua");
        dd.setPreferredSize(new Dimension(230, 52));
        return dd;
    }

    private JComponent buatTabel() {
        JTable tabel = new JTable(model) {
            // gambar garis grid sampai bawah supaya kotak tabel tetap penuh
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

            @Override
            public String getToolTipText(MouseEvent e) {
                int row = rowAtPoint(e.getPoint());
                int col = columnAtPoint(e.getPoint());
                if (row < 0 || row >= model.getRowCount()) return null;
                RiwayatPeminjaman r = model.get(row);
                if (col == 4) return r.getNamaMahasiswa() + " (" + r.getNimMahasiswa() + ")";
                if (col == 5) return r.getUnit().size() + " unit: " + ringkasan(r.getUnit());
                return null;
            }
        };
        ToolTipManager.sharedInstance().registerComponent(tabel);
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

        int[] lebar = {60, 125, 135, 125, 240, 230, 130, 140, 130};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }

        JTableHeader header = tabel.getTableHeader();
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);
        header.setPreferredSize(new Dimension(0, 56));
        header.setDefaultRenderer(new HeaderRenderer());

        // klik di mana pun pada baris -> buka detail
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                if (row < 0 || row >= model.getRowCount()) return;
                tampilkanDetail(model.get(row));
            }
        });
        tabel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                boolean bisaKlik = row >= 0 && row < model.getRowCount();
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
        scroll.getVerticalScrollBar().setUI(new SlimScrollBarUI(Theme.CREAM));
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));

        RoundedPanel kotak = new RoundedPanel(new BorderLayout(), Theme.CREAM, Theme.OLIVE, 2, 22);
        kotak.setBorder(new EmptyBorder(2, 2, 2, 2));
        kotak.add(scroll, BorderLayout.CENTER);
        return kotak;
    }

    private JComponent buatBawah() {
        JPanel bawah = new JPanel(new BorderLayout());
        bawah.setOpaque(false);

        pesan.setFont(Theme.font(Font.PLAIN, 16));
        pesan.setForeground(Theme.TITLE_GREEN);
        pesan.putClientProperty("html.disable", Boolean.TRUE);
        bawah.add(pesan, BorderLayout.WEST);

        halamanLabel.setFont(Theme.font(Font.BOLD, 16));
        halamanLabel.setForeground(Theme.TITLE_GREEN);
        sebelumnya.setPreferredSize(new Dimension(130, 38));
        berikutnya.setPreferredSize(new Dimension(130, 38));
        sebelumnya.addActionListener(e -> { if (halaman > 1) { halaman--; muatData(); } });
        berikutnya.addActionListener(e -> { if (halaman < jumlahHalaman) { halaman++; muatData(); } });

        JPanel paging = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        paging.setOpaque(false);
        paging.add(sebelumnya);
        paging.add(halamanLabel);
        paging.add(berikutnya);
        bawah.add(paging, BorderLayout.EAST);
        return bawah;
    }

    // =====================================================================
    //  DATA
    // =====================================================================
    private void muatData() {
        setLoading(true);
        if (pemuatAktif != null) pemuatAktif.cancel(true);
        final int halamanDiminta = halaman;
        final long idPermintaan = ++nomorPermintaan;
        final String statusDiminta = filterStatus;
        final String kataKunci = cari.getText();
        pemuatAktif = new SwingWorker<HasilHalaman<RiwayatPeminjaman>, Void>() {
            @Override
            protected HasilHalaman<RiwayatPeminjaman> doInBackground() {
                return service.getRiwayatAdmin(statusDiminta, kataKunci, halamanDiminta);
            }

            @Override
            protected void done() {
                if (idPermintaan != nomorPermintaan) return;
                try {
                    HasilHalaman<RiwayatPeminjaman> hasil = get();
                    model.setData(hasil.getData());
                    if (halamanDiminta != halaman) return;
                    jumlahHalaman = hasil.getJumlahHalaman(RiwayatService.UKURAN_HALAMAN);
                    halamanLabel.setText("Halaman " + halaman + " dari " + jumlahHalaman);
                    pesan.setText(hasil.getData().isEmpty() ? "Tidak ada riwayat yang cocok." : " ");
                } catch (Exception ex) {
                    if (halamanDiminta == halaman) {
                        model.setData(Collections.<RiwayatPeminjaman>emptyList());
                        pesan.setText("Riwayat gagal dimuat: " + pesanGalat(ex));
                    }
                } finally {
                    if (idPermintaan == nomorPermintaan && halamanDiminta == halaman) setLoading(false);
                }
            }
        };
        pemuatAktif.execute();
    }

    private void setLoading(boolean loading) {
        pesan.setText(loading ? "Memuat riwayat..." : pesan.getText());
        sebelumnya.setEnabled(!loading && halaman > 1);
        berikutnya.setEnabled(!loading && halaman < jumlahHalaman);
    }

    private static String tanggal(java.time.LocalDate d) { return d == null ? DASH : FORMAT_TANGGAL.format(d); }

    private static String ringkasan(List<DetailRiwayat> unit) {
        List<String> kode = new ArrayList<>();
        for (DetailRiwayat d : unit) kode.add(d.getKode());
        return String.join(", ", kode);
    }

    private static String pesanGalat(Exception e) {
        Throwable t = e;
        while (t.getCause() != null && (t instanceof java.util.concurrent.ExecutionException
                || t instanceof java.util.concurrent.CompletionException)) t = t.getCause();
        if (t instanceof IllegalArgumentException || t instanceof IllegalStateException) return t.getMessage();
        return "Data riwayat tidak dapat dimuat. Periksa koneksi database.";
    }

    private static Color warnaStatus(String status) {
        return ST_DIPINJAM.equalsIgnoreCase(status) ? UNGU : HIJAU;
    }

    private static Color warnaKondisi(String kondisi) {
        String k = kondisi == null ? "" : kondisi.toLowerCase();
        if (k.contains("baik")) return HIJAU;
        if (k.contains("rusak") || k.contains("hilang")) return MERAH;
        return ORANYE;
    }

    // =====================================================================
    //  LAPISAN REDUP (di belakang popup)
    // =====================================================================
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
    //  POPUP DETAIL RIWAYAT
    // =====================================================================
    private void tampilkanDetail(RiwayatPeminjaman r) {
        Window pemilik = SwingUtilities.getWindowAncestor(this);
        Runnable pulihkan = redupkan();

        JDialog dialog = new JDialog(pemilik, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        RoundedPanel isi = new RoundedPanel(new BorderLayout(), Color.WHITE, Theme.TITLE_GREEN, 3, 18);
        isi.setBorder(new EmptyBorder(20, 28, 18, 28));

        // ---- kepala: judul + pil status ----
        JPanel kepala = new JPanel(new BorderLayout());
        kepala.setOpaque(false);
        kepala.setBorder(new EmptyBorder(0, 0, 14, 0));

        JPanel judulBox = new JPanel(new GridLayout(2, 1, 0, 0));
        judulBox.setOpaque(false);
        JLabel judul = new JLabel("Detail riwayat");
        judul.setFont(Theme.font(Font.BOLD, 28));
        judul.setForeground(Theme.TITLE_GREEN);
        JLabel sub = new JLabel("Peminjaman #" + r.getIdPeminjaman());
        sub.setFont(Theme.font(Font.PLAIN, 16));
        sub.setForeground(TEKS_KECIL);
        judulBox.add(judul);
        judulBox.add(sub);
        kepala.add(judulBox, BorderLayout.WEST);

        JPanel pil = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pil.setOpaque(false);
        StatusPill pilStatus = new StatusPill(110, 15);
        pilStatus.set(String.valueOf(r.getStatus()), warnaStatus(r.getStatus()));
        pilStatus.setPreferredSize(new Dimension(120, 34));
        pil.add(pilStatus);
        if (r.isTerlambat()) {
            StatusPill pilLambat = new StatusPill(110, 15);
            pilLambat.set("Terlambat", MERAH);
            pilLambat.setPreferredSize(new Dimension(120, 34));
            pil.add(pilLambat);
        }
        JPanel pilWrap = new JPanel(new GridBagLayout());
        pilWrap.setOpaque(false);
        pilWrap.add(pil);
        kepala.add(pilWrap, BorderLayout.EAST);
        isi.add(kepala, BorderLayout.NORTH);

        // ---- isi: data (2 kolom) + daftar unit ----
        JPanel grid = new JPanel(new GridLayout(0, 2, 14, 8));
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        grid.add(kolomDetail("Mahasiswa", kotakBaca(r.getNamaMahasiswa())));
        grid.add(kolomDetail("NIM", kotakBaca(r.getNimMahasiswa())));
        grid.add(kolomDetail("Tanggal pinjam", kotakBaca(tanggal(r.getTanggalPinjam()))));
        grid.add(kolomDetail("Rencana kembali", kotakBaca(tanggal(r.getTanggalRencanaKembali()))));
        grid.add(kolomDetail("Tanggal dikembalikan", kotakBaca(tanggal(r.getTanggalDikembalikan()))));
        grid.add(kolomDetail("Keterlambatan", kotakBaca(r.isTerlambat() ? "Terlambat" : "Tidak terlambat")));
        grid.add(kolomDetail("Admin penyetuju", kotakBaca(kosong(r.getNamaAdminPenyetuju()))));
        grid.add(kolomDetail("Admin penerima", kotakBaca(kosong(r.getNamaAdminPenerima()))));
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));

        JLabel labelUnit = new JLabel("Unit (" + r.getUnit().size() + ")");
        labelUnit.setFont(Theme.font(Font.BOLD, 16));
        labelUnit.setForeground(Theme.TITLE_GREEN);
        labelUnit.setBorder(new EmptyBorder(0, 2, 5, 0));
        labelUnit.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel daftarUnit = new JPanel();
        daftarUnit.setOpaque(false);
        daftarUnit.setLayout(new BoxLayout(daftarUnit, BoxLayout.Y_AXIS));
        for (DetailRiwayat unit : r.getUnit()) {
            daftarUnit.add(barisUnit(unit));
            daftarUnit.add(Box.createVerticalStrut(6));
        }
        JScrollPane scrollUnit = new JScrollPane(daftarUnit);
        scrollUnit.setBorder(null);
        scrollUnit.setOpaque(false);
        scrollUnit.getViewport().setOpaque(false);
        scrollUnit.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollUnit.getVerticalScrollBar().setUnitIncrement(16);
        scrollUnit.getVerticalScrollBar().setUI(new SlimScrollBarUI(Color.WHITE));
        scrollUnit.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        int tinggiUnit = Math.max(48, Math.min(r.getUnit().size() * 48, 190));
        scrollUnit.setPreferredSize(new Dimension(0, tinggiUnit));
        scrollUnit.setMaximumSize(new Dimension(Integer.MAX_VALUE, tinggiUnit));
        scrollUnit.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel tengah = new JPanel();
        tengah.setOpaque(false);
        tengah.setLayout(new BoxLayout(tengah, BoxLayout.Y_AXIS));
        tengah.add(grid);
        tengah.add(Box.createVerticalStrut(12));
        tengah.add(labelUnit);
        tengah.add(scrollUnit);
        isi.add(tengah, BorderLayout.CENTER);

        // ---- bawah: tombol Kembali ----
        KembaliButton kembali = new KembaliButton("Kembali");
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
        dialog.setSize(720, dialog.getHeight());
        dialog.setLocationRelativeTo(pemilik);
        dialog.setVisible(true); // blocking sampai ditutup

        pulihkan.run();
    }

    private static String kosong(String s) { return s == null || s.trim().isEmpty() ? DASH : s; }

    /** Label tebal + kotak baca-saja ditumpuk vertikal. */
    private JComponent kolomDetail(String label, JComponent kotak) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JLabel l = new JLabel(label);
        l.setFont(Theme.font(Font.BOLD, 15));
        l.setForeground(Theme.TITLE_GREEN);
        l.setBorder(new EmptyBorder(0, 2, 4, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        kotak.setAlignmentX(Component.LEFT_ALIGNMENT);

        p.add(l);
        p.add(kotak);
        return p;
    }

    /** Kotak abu-abu berisi teks satu baris, baca-saja. */
    private JComponent kotakBaca(String nilai) {
        RoundedPanel kotak = new RoundedPanel(new BorderLayout(), FIELD_BG, null, 0, 8);
        kotak.setBorder(new EmptyBorder(0, 12, 0, 12));
        kotak.setPreferredSize(new Dimension(0, 38));
        kotak.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        JLabel isi = new JLabel(nilai);
        isi.putClientProperty("html.disable", Boolean.TRUE);
        isi.setFont(Theme.font(Font.PLAIN, 15));
        isi.setForeground(TEKS_GELAP);
        kotak.add(isi, BorderLayout.CENTER);
        return kotak;
    }

    /** Satu baris unit: kode tebal, nama alat, dan pil kondisi. */
    private JComponent barisUnit(DetailRiwayat unit) {
        RoundedPanel baris = new RoundedPanel(new BorderLayout(12, 0), FIELD_BG, null, 0, 8);
        baris.setBorder(new EmptyBorder(0, 12, 0, 8));
        baris.setPreferredSize(new Dimension(0, 42));
        baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        baris.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel kode = new JLabel(unit.getKode());
        kode.putClientProperty("html.disable", Boolean.TRUE);
        kode.setFont(Theme.font(Font.BOLD, 15));
        kode.setForeground(Theme.TITLE_GREEN);
        kode.setPreferredSize(new Dimension(84, 0));

        JLabel nama = new JLabel(unit.getNama());
        nama.putClientProperty("html.disable", Boolean.TRUE);
        nama.setFont(Theme.font(Font.PLAIN, 15));
        nama.setForeground(TEKS_GELAP);
        nama.setToolTipText(unit.getNama());

        StatusPill kondisi = new StatusPill(78, 13);
        kondisi.set(String.valueOf(unit.getKondisi()), warnaKondisi(unit.getKondisi()));
        kondisi.setPreferredSize(new Dimension(96, 30));

        baris.add(kode, BorderLayout.WEST);
        baris.add(nama, BorderLayout.CENTER);
        baris.add(kondisi, BorderLayout.EAST);
        return baris;
    }

    // =====================================================================
    //  MODEL TABEL
    // =====================================================================
    private static final class TabelModel extends AbstractTableModel {
        private List<RiwayatPeminjaman> data = new ArrayList<>();

        void setData(List<RiwayatPeminjaman> rows) {
            data = new ArrayList<>(rows);
            fireTableDataChanged();
        }

        RiwayatPeminjaman get(int row) { return data.get(row); }

        @Override public int getRowCount() { return data.size(); }
        @Override public int getColumnCount() { return KOLOM.length; }
        @Override public String getColumnName(int c) { return KOLOM[c]; }
        @Override public Object getValueAt(int r, int c) { return data.get(r); }
        @Override public boolean isCellEditable(int r, int c) { return false; }
    }

    // =====================================================================
    //  RENDERER
    // =====================================================================
    private static final class HeaderRenderer implements TableCellRenderer {
        private final JLabel label = new JLabel("", SwingConstants.CENTER);

        HeaderRenderer() {
            label.setOpaque(true);
            label.setBackground(Theme.CREAM);
            label.setForeground(Theme.TITLE_GREEN);
            label.setFont(Theme.font(Font.BOLD, 15));
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int row, int col) {
            label.setText(String.valueOf(v));
            int kanan = col == t.getColumnCount() - 1 ? 0 : 1;
            label.setBorder(BorderFactory.createMatteBorder(0, 0, 1, kanan, LINE));
            return label;
        }
    }

    private static final class RiwayatRenderer implements TableCellRenderer {
        private final JLabel label = new JLabel("", SwingConstants.CENTER);
        private final DuaBarisCell mahasiswa = new DuaBarisCell();
        private final DuaBarisCell unit = new DuaBarisCell();
        private final StatusPill statusPill = new StatusPill(96, 14);
        private final StatusPill lambatPill = new StatusPill(96, 14);
        private final DetailCell detail = new DetailCell();

        RiwayatRenderer() {
            label.setOpaque(false);
            label.putClientProperty("html.disable", Boolean.TRUE);
            label.setForeground(Theme.TITLE_GREEN);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int row, int col) {
            RiwayatPeminjaman r = (RiwayatPeminjaman) v;
            switch (col) {
                case 0: return teks(String.valueOf(r.getIdPeminjaman()), Font.BOLD, 16);
                case 1: return teks(tanggal(r.getTanggalPinjam()), Font.PLAIN, 16);
                case 2: return teks(tanggal(r.getTanggalRencanaKembali()), Font.PLAIN, 16);
                case 3: return teks(tanggal(r.getTanggalDikembalikan()), Font.PLAIN, 16);
                case 4:
                    mahasiswa.set(r.getNamaMahasiswa(), String.valueOf(r.getNimMahasiswa()));
                    return mahasiswa;
                case 5:
                    unit.set(r.getUnit().size() + " unit", ringkasan(r.getUnit()));
                    return unit;
                case 6:
                    statusPill.set(String.valueOf(r.getStatus()), warnaStatus(r.getStatus()));
                    return statusPill;
                case 7:
                    if (!r.isTerlambat()) return teks(DASH, Font.PLAIN, 16);
                    lambatPill.set("Terlambat", MERAH);
                    return lambatPill;
                default:
                    return detail;
            }
        }

        private JLabel teks(String t, int style, int size) {
            label.setText(t);
            label.setFont(Theme.font(style, size));
            return label;
        }
    }

    /** Sel dua baris: baris atas tebal, baris bawah kecil (nama + NIM, jumlah unit + kode). */
    private static final class DuaBarisCell extends JPanel {
        private final JLabel atas = new JLabel();
        private final JLabel bawah = new JLabel();

        DuaBarisCell() {
            super(new GridLayout(2, 1, 0, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(10, 14, 10, 8));
            atas.putClientProperty("html.disable", Boolean.TRUE);
            bawah.putClientProperty("html.disable", Boolean.TRUE);
            atas.setFont(Theme.font(Font.BOLD, 15));
            atas.setForeground(Theme.TITLE_GREEN);
            bawah.setFont(Theme.font(Font.PLAIN, 13));
            bawah.setForeground(TEKS_KECIL);
            add(atas);
            add(bawah);
        }

        void set(String a, String b) {
            atas.setText(a);
            bawah.setText(b);
        }
    }

    /** Pil berwarna dengan teks putih (status, keterlambatan, kondisi unit). */
    private static final class StatusPill extends JComponent {
        private final int lebarMin, ukuranFont;
        private String teks = "";
        private Color warna = HIJAU;

        StatusPill(int lebarMin, int ukuranFont) {
            this.lebarMin = lebarMin;
            this.ukuranFont = ukuranFont;
        }

        void set(String teks, Color warna) {
            this.teks = teks;
            this.warna = warna;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(Theme.font(Font.PLAIN, ukuranFont));
            FontMetrics fm = g2.getFontMetrics();
            int w = Math.min(Math.max(lebarMin, fm.stringWidth(teks) + 28), getWidth() - 6);
            int h = Math.min(getHeight() - 4, 32);
            int x = (getWidth() - w) / 2, y = (getHeight() - h) / 2;
            g2.setColor(warna);
            g2.fill(new RoundRectangle2D.Double(x, y, w, h, h, h));
            g2.setColor(Color.WHITE);
            g2.drawString(teks, x + (w - fm.stringWidth(teks)) / 2, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    // =====================================================================
    //  KOMPONEN UI KECIL
    // =====================================================================
    private static final class RoundedPanel extends JPanel {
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

    private static final class HintField extends JTextField {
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

    private static final class MagnifierIcon extends JComponent {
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

    /** Dropdown buatan sendiri; item terpilih ditandai warna latar dan huruf tebal. */
    private static final class DropdownField extends JComponent {
        private final List<String> opsi;
        private final String prefix;
        private final Color fill, stroke;
        private final int radius;
        private final Consumer<String> onPilih;
        private String nilai;

        DropdownField(List<String> opsi, String prefix, Color fill, Color stroke,
                      Font font, int radius, Consumer<String> onPilih) {
            this.opsi = opsi;
            this.prefix = prefix;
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

        void setValue(String v) {
            nilai = v;
            repaint();
        }

        private void tampilkanPilihan() {
            JPopupMenu menu = new JPopupMenu();
            menu.setBackground(Color.WHITE);
            menu.setBorder(BorderFactory.createLineBorder(Theme.OLIVE, 2));
            for (String o : opsi) {
                boolean aktif = o.equals(nilai);
                JMenuItem item = new JMenuItem(o);
                item.setFont(Theme.font(aktif ? Font.BOLD : Font.PLAIN, 18));
                item.setForeground(Theme.TITLE_GREEN);
                item.setOpaque(true);
                item.setBackground(aktif ? ITEM_AKTIF : Color.WHITE);
                item.setBorder(new EmptyBorder(8, 16, 8, 16));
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
            g2.setColor(stroke);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new RoundRectangle2D.Double(1, 1, w - 2, h - 2, radius, radius));

            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(HINT);
            g2.drawString(prefix, 16, ty);
            g2.setColor(Theme.TITLE_GREEN);
            g2.drawString(nilai == null ? "" : nilai, 16 + fm.stringWidth(prefix), ty);

            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int ax = w - 28, ay = h / 2 - 3;
            g2.drawLine(ax, ay, ax + 6, ay + 6);
            g2.drawLine(ax + 6, ay + 6, ax + 12, ay);
            g2.dispose();
        }
    }

    /** Tombol "Muat ulang" dengan ikon panah melingkar. */
    private static final class RefreshButton extends JButton {
        private final String label;

        RefreshButton(String label) {
            super(label);
            this.label = label;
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
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(getModel().isRollover() ? new Color(0xBC, 0xC9, 0xA3) : TOMBOL_DETAIL);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 12, 12));
            g2.setColor(Theme.OLIVE);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new RoundRectangle2D.Double(1, 1, w - 2, h - 2, 12, 12));

            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(label);
            int total = tw + 10 + 16;
            int tx = (w - total) / 2;
            g2.setColor(Theme.TITLE_GREEN);
            g2.drawString(label, tx, (h - fm.getHeight()) / 2 + fm.getAscent());

            // ikon panah melingkar
            double cx = tx + tw + 10 + 8, cy = h / 2.0;
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Arc2D.Double(cx - 7, cy - 7, 14, 14, 40, 280, Arc2D.OPEN));
            Path2D kepala = new Path2D.Double();
            kepala.moveTo(cx + 4, cy - 10);
            kepala.lineTo(cx + 8, cy - 4);
            kepala.lineTo(cx + 1, cy - 4);
            kepala.closePath();
            g2.fill(kepala);
            g2.dispose();
        }
    }

    /** Tombol pil krem dengan garis hijau (Sebelumnya / Berikutnya). */
    private static final class OutlineButton extends JButton {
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
            setPreferredSize(new Dimension(110, 40));
        }

        @Override
        public void setEnabled(boolean b) {
            super.setEnabled(b);
            setForeground(b ? Theme.TITLE_GREEN : HINT);
            setCursor(Cursor.getPredefinedCursor(b ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean aktif = isEnabled();
            Color latar = !aktif ? new Color(0xF3, 0xF6, 0xE8)
                    : getModel().isRollover() ? new Color(0xE6, 0xEE, 0xCF) : TOMBOL_BG;
            g2.setColor(latar);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            g2.setColor(aktif ? Theme.TITLE_GREEN : TOMBOL_DETAIL);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, getHeight(), getHeight()));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Tombol "Detail" di dalam sel tabel: pil krem, garis hijau tebal, teks tebal (gaya sama dengan Kembali). */
    private static final class DetailCell extends JComponent {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = Math.min(80, getWidth() - 16);
            int h = Math.min(32, getHeight() - 16);
            int x = (getWidth() - w) / 2, y = (getHeight() - h) / 2;
            g2.setColor(TOMBOL_BG);
            g2.fill(new RoundRectangle2D.Double(x, y, w, h, h, h));
            g2.setColor(Theme.TITLE_GREEN);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new RoundRectangle2D.Double(x + 1, y + 1, w - 2, h - 2, h - 2, h - 2));
            g2.setFont(Theme.font(Font.BOLD, 15));
            FontMetrics fm = g2.getFontMetrics();
            String teks = "Detail";
            g2.drawString(teks, x + (w - fm.stringWidth(teks)) / 2, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Tombol "Kembali" di popup detail: pil krem, garis hijau tebal, teks tebal besar. */
    private static final class KembaliButton extends JButton {
        KembaliButton(String teks) {
            super(teks);
            setFont(Theme.font(Font.BOLD, 18));
            setForeground(Theme.TITLE_GREEN);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setMargin(new Insets(0, 0, 0, 0));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(130, 40));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(getModel().isRollover() ? ITEM_AKTIF : TOMBOL_BG);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));
            g2.setColor(Theme.TITLE_GREEN);
            g2.setStroke(new BasicStroke(2.5f));
            g2.draw(new RoundRectangle2D.Double(1.25, 1.25, w - 2.5, h - 2.5, h - 2.5, h - 2.5));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class SlimScrollBarUI extends BasicScrollBarUI {
        private final Color latarTrack;

        SlimScrollBarUI(Color latarTrack) { this.latarTrack = latarTrack; }

        @Override
        protected void configureScrollBarColors() {
            thumbColor = TOMBOL_DETAIL;
            trackColor = latarTrack;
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