package view;

import model.DetailInventaris;
import model.Admin;
import service.InventarisService;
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
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.nio.file.Files;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Halaman admin "Data Alat" (Daftar Alat) -- sama seperti Daftar Alat mahasiswa,
 * Admin dapat menambah, mengedit, dan menonaktifkan unit.
 * Navbar memakai NavbarPanel(true) (mode admin).
 *
 * Data dimuat dari basis data melalui InventarisService.
 */
public class DataAlatAdminPanel extends JPanel {

    // ===== Warna =====
    private static final Color LINE          = new Color(0x2B, 0x2B, 0x2B);
    private static final Color HIJAU         = new Color(0x6C, 0xC3, 0x2B);
    private static final Color MERAH         = new Color(0xFF, 0x52, 0x52);
    private static final Color ORANYE        = new Color(0xFF, 0xB5, 0x47);
    private static final Color UNGU          = new Color(0xE0, 0xA8, 0xF0);
    private static final Color KONDISI_BAIK  = new Color(0xC9, 0xD4, 0xB6);
    private static final Color KONDISI_RUSAK = new Color(0xF2, 0xBE, 0xC3);
    private static final Color FIELD_BG      = new Color(0xF0, 0xF0, 0xF0);
    private static final Color HINT          = new Color(0x9A, 0x9A, 0x9A);
    private static final Color TOMBOL_BG     = new Color(0xF6, 0xFF, 0xDD);
    private static final Color TEKS_GELAP    = new Color(0x22, 0x22, 0x22);

    private static final String[] KOLOM = {
            "Kode Unik", "Gambar", "Tahun Masuk", "Nama Unit", "Kondisi", "Status", "Jumlah", "Aksi"
    };
    private static final int KOL_AKSI = 7;
    private static final int AKSI_GAP = 28;   // jarak tombol bulat dari tengah sel
    private static final int AKSI_R = 19;     // radius tombol bulat

    private static final List<String> PILIHAN_KONDISI = Arrays.asList("Baik", "Rusak");

    private final List<Alat> semuaAlat = new ArrayList<>();
    private final AlatModel model = new AlatModel();
    private final InventarisService inventarisService = new InventarisService();
    private JTable tabel;
    private String kataKunci = "";

    public DataAlatAdminPanel() {
        super(new BorderLayout());
        setBackground(Theme.CREAM);



        add(new NavbarPanel(true), BorderLayout.NORTH); // navbar admin
        add(buatKonten(), BorderLayout.CENTER);

        muatDataInventaris();
    }

    // =====================================================================
    //  DATA DARI DATABASE
    // =====================================================================
    private void muatDataInventaris() {
        new SwingWorker<List<Alat>, Void>() {
            @Override protected List<Alat> doInBackground() {
                List<Alat> hasil = new ArrayList<>();
                for (DetailInventaris unit : inventarisService.getDaftarUnit()) {
                    String namaUnit = unit.getNamaUnit() == null || unit.getNamaUnit().isBlank() ? unit.getBarang().getNama() : unit.getNamaUnit();
                    hasil.add(new Alat(unit.getIdUnit(), unit.getBarang().getNama(), unit.getKodeInventaris(), ikonDariNama(namaUnit), unit.getBarang().getTahunMasuk(), namaUnit,
                            unit.getKondisi().getJenisKondisi(), unit.getStatusBarang().getStatusBarang(), unit.getBarang().getJumlah(), GambarInventaris.decode(unit.getGambar())));
                }
                return hasil;
            }
            @Override protected void done() {
                try { semuaAlat.clear(); semuaAlat.addAll(get()); terapkanFilter(); }
        catch (Exception e) { tampilkanInfrastruktur("Data inventaris tidak dapat dimuat.", e); }
            }
        }.execute();
    }
    //  LAYOUT HALAMAN
    // =====================================================================
    private JComponent buatKonten() {
        JPanel konten = new JPanel(new BorderLayout());
        konten.setOpaque(false);
        konten.setBorder(new EmptyBorder(24, 24, 24, 24));

        // --- judul + subjudul + baris pencarian ---
        JPanel atas = new JPanel();
        atas.setOpaque(false);
        atas.setLayout(new BoxLayout(atas, BoxLayout.Y_AXIS));
        atas.setBorder(new EmptyBorder(0, 40, 0, 16));

        JLabel judul = new JLabel("Daftar Alat");
        judul.setFont(Theme.font(Font.BOLD, 44));
        judul.setForeground(Theme.TITLE_GREEN);
        judul.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Cari dan lihat ketersediaan peralatan kampus di sini");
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
        baris.add(kiri, BorderLayout.WEST);

        FilledButton btnTambah = new FilledButton("Tambah Alat");
        btnTambah.setPreferredSize(new Dimension(160, 42));
        btnTambah.addActionListener(e -> bukaFormAlat(null));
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
        wrapTabel.setBorder(new EmptyBorder(24, 0, 0, 0));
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

        int[] lebar = {110, 130, 120, 230, 120, 150, 100, 150};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }

        JTableHeader header = tabel.getTableHeader();
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);
        header.setPreferredSize(new Dimension(0, 66));
        header.setDefaultRenderer(new HeaderRenderer());

        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                int col = tabel.columnAtPoint(e.getPoint());
                if (row < 0 || col != KOL_AKSI) return;
                int tombol = tombolAksiDi(e.getPoint(), row, col);
                Alat a = model.get(row);
                if (tombol == 1) bukaFormAlat(a);
                else if (tombol == 2) nonaktifkanAlat(a);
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

    /** 0 = bukan tombol, 1 = Edit, 2 = Nonaktifkan. */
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
    private void terapkanFilter() {
        List<Alat> hasil = new ArrayList<>();
        for (Alat a : semuaAlat) {
            if (kataKunci.isEmpty() || a.nama.toLowerCase().contains(kataKunci)
                    || a.namaBarang.toLowerCase().contains(kataKunci)) hasil.add(a);
        }
        model.setData(hasil);
    }

    private void nonaktifkanAlat(Alat a) {
        int pilihan = JOptionPane.showConfirmDialog(SwingUtilities.getWindowAncestor(this),
                "Alat akan dinonaktifkan (tidak dihapus permanen). Lanjutkan?", "Nonaktifkan Alat",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (pilihan != JOptionPane.YES_OPTION) return;
        Admin admin = adminAktif();
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() { inventarisService.nonaktifkanUnit(admin, a.idUnit); return null; }
            @Override protected void done() {
                try { get(); muatDataInventaris(); }
                catch (Exception e) { tampilkanOperasiGagal("Unit tidak dapat dinonaktifkan.", e); }
            }
        }.execute();
    }

    // =====================================================================
    //  POPUP TAMBAH / EDIT ALAT
    // =====================================================================
    private void bukaFormAlat(Alat lama) {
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
        isi.setBorder(new EmptyBorder(20, 30, 18, 30));

        // --- header (tengah): judul + gambar ---
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));

        JLabel judul = new JLabel(edit ? "Edit Alat" : "Tambah Alat");
        judul.setFont(Theme.font(Font.BOLD, 28));
        judul.setForeground(Theme.TITLE_GREEN);
        judul.setAlignmentX(Component.CENTER_ALIGNMENT);

        final String ikonAwal = edit ? lama.ikon : "umum";
        final BufferedImage gambarLama = edit ? lama.gambar : null;
        final byte[][] gambarPilihan = {null};
        final BufferedImage[] pratinjau = {gambarLama};
        JComponent gambar = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(FIELD_BG);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 8, 8));
                if (pratinjau[0] != null) {
                    double s = Math.min((getWidth()-12d)/pratinjau[0].getWidth(), (getHeight()-12d)/pratinjau[0].getHeight());
                    int w=(int)(pratinjau[0].getWidth()*s), h=(int)(pratinjau[0].getHeight()*s);
                    g2.drawImage(pratinjau[0],(getWidth()-w)/2,(getHeight()-h)/2,w,h,null);
                } else gambarIkon(g2, ikonAwal, (getWidth() - 90) / 2, (getHeight() - 64) / 2, 90, 64);
                g2.dispose();
            }
        };
        Dimension ukuranGambar = new Dimension(140, 76);
        gambar.setPreferredSize(ukuranGambar);
        gambar.setMaximumSize(ukuranGambar);
        gambar.setAlignmentX(Component.CENTER_ALIGNMENT);

        head.add(judul);
        head.add(Box.createVerticalStrut(6));
        head.add(gambar);
        head.add(Box.createVerticalStrut(6));
        isi.add(head, BorderLayout.NORTH);

        // --- form ---
        Font f = Theme.font(Font.PLAIN, 16);
        HintField fNamaBarang = new HintField("Contoh: Proyektor", f);
        HintField fNamaUnit = new HintField("Contoh: Epson EB-X06", f);
        HintField fKode = new HintField("Contoh: ALT005", f);
        HintField fTahun = new HintField("Contoh: 2024", f);
        DropdownField dKondisi = new DropdownField(PILIHAN_KONDISI, "Pilih Kondisi", FIELD_BG, null, f, 10, null);

        if (edit) {
            fNamaBarang.setText(lama.namaBarang);
            fNamaUnit.setText(lama.nama);
            fKode.setText(lama.kode);
            fTahun.setText(String.valueOf(lama.tahun));
            dKondisi.setValue(lama.kondisi);
        }

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        barisForm(form, "Nama Barang", kotakField(fNamaBarang));
        barisForm(form, "Nama Unit", kotakField(fNamaUnit));
        barisForm(form, "Kode Unik", kotakField(fKode));
        barisForm(form, "Tahun Masuk", kotakField(fTahun));
        barisForm(form, "Kondisi", ukuranField(dKondisi));

        OutlineButton pilihGambar = new OutlineButton("Pilih Gambar...");
        OutlineButton batalPilihan = new OutlineButton("Batalkan Pilihan");
        JLabel namaFile = new JLabel(gambarLama == null ? "Belum ada gambar" : "Gambar saat ini");
        namaFile.setFont(Theme.font(Font.PLAIN, 13));
        JPanel barisGambar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0)); barisGambar.setOpaque(false);
        barisGambar.add(pilihGambar); barisGambar.add(batalPilihan); barisGambar.add(namaFile);
        barisForm(form, "Gambar", barisGambar);
        JLabel bantuGambar = new JLabel("JPG atau PNG, maks 2 MB. Opsional.");
        bantuGambar.setFont(Theme.font(Font.PLAIN, 12)); bantuGambar.setForeground(HINT);
        bantuGambar.setAlignmentX(Component.LEFT_ALIGNMENT); form.add(bantuGambar);

        JLabel lblError = new JLabel(" ");
        lblError.setFont(Theme.font(Font.PLAIN, 14));
        lblError.setForeground(new Color(0xD3, 0x2F, 0x2F));
        lblError.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblError.setBorder(new EmptyBorder(2, 2, 0, 0));
        form.add(lblError);
        pilihGambar.addActionListener(ev -> {
            JFileChooser chooser = new JFileChooser(); chooser.setDialogTitle("Pilih Gambar"); chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
            chooser.setMultiSelectionEnabled(false); chooser.setAcceptAllFileFilterUsed(false);
            chooser.setFileFilter(new FileNameExtensionFilter("Gambar (JPG, PNG)", "jpg", "jpeg", "png"));
            if (chooser.showOpenDialog(dialog) != JFileChooser.APPROVE_OPTION) return;
            File fGambar = chooser.getSelectedFile(); pilihGambar.setEnabled(false); lblError.setText("Memeriksa gambar...");
            new SwingWorker<byte[], Void>() {
                BufferedImage image;
                protected byte[] doInBackground() throws Exception {
                    if (!Files.isRegularFile(fGambar.toPath())) throw new IllegalArgumentException("File gambar tidak dapat dibaca.");
                    long size=Files.size(fGambar.toPath()); if(size>2L*1024*1024) throw new IllegalArgumentException("Ukuran gambar maksimal 2 MB.");
                    byte[] b;
                    try (InputStream in=Files.newInputStream(fGambar.toPath())) { b=in.readNBytes(2*1024*1024+1); }
                    if (b.length>2*1024*1024) throw new IllegalArgumentException("Ukuran gambar maksimal 2 MB.");
                    byte[] safe=service.PengolahGambarInventaris.normalisasi(b);
                    image=GambarInventaris.decode(safe);
                    if(image==null) throw new IllegalArgumentException("File gambar tidak valid atau rusak."); return b;
                }
                protected void done() { pilihGambar.setEnabled(true); try { gambarPilihan[0]=get(); pratinjau[0]=image; gambar.repaint(); namaFile.setText(fGambar.getName()+" ("+String.format(java.util.Locale.ROOT,"%.0f KB",gambarPilihan[0].length/1024d)+")"); lblError.setText(" "); }
                    catch(Exception ex) { Throwable c=ex.getCause(); lblError.setText(c instanceof IllegalArgumentException?c.getMessage():"File gambar tidak valid atau rusak."); } }
            }.execute();
        });
        batalPilihan.addActionListener(ev -> { gambarPilihan[0]=null; pratinjau[0]=gambarLama; gambar.repaint(); namaFile.setText(gambarLama==null?"Belum ada gambar":"Gambar saat ini"); lblError.setText(" "); });
        isi.add(form, BorderLayout.CENTER);

        OutlineButton btnBatal = new OutlineButton("Batal");
        OutlineButton btnSimpan = new OutlineButton(edit ? "Simpan" : "Tambah");
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombol.setOpaque(false);
        tombol.setBorder(new EmptyBorder(8, 0, 0, 0));
        tombol.add(btnBatal);
        tombol.add(btnSimpan);
        isi.add(tombol, BorderLayout.SOUTH);

        btnBatal.addActionListener(e -> dialog.dispose());
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);

        btnSimpan.addActionListener(e -> {
            String namaBarang = fNamaBarang.getText().trim();
            String namaUnit = fNamaUnit.getText().trim();
            String kode = fKode.getText().trim();
            String tahunTxt = fTahun.getText().trim();
            String kondisi = dKondisi.getValue();
            String galat = null;
            if (namaBarang.isEmpty()) galat = "Nama barang wajib diisi.";
            else if (namaUnit.isEmpty()) galat = "Nama unit wajib diisi.";
            else if (kode.isEmpty()) galat = "Kode unik wajib diisi.";
            else if (tahunTxt.isEmpty()) galat = "Tahun masuk wajib diisi.";
            else if (kondisi == null) galat = "Pilih kondisi terlebih dahulu.";
            if (galat != null) {
                lblError.setText(galat);
                return;
            }

            Admin admin;
            try { admin = adminAktif(); }
            catch (IllegalStateException ex) { lblError.setText(ex.getMessage()); return; }
            btnSimpan.setEnabled(false);
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() {
                    if (edit) inventarisService.ubahUnit(admin, lama.idUnit, namaBarang, namaUnit, kode, tahunTxt, kondisi, gambarPilihan[0]);
                    else inventarisService.tambahUnit(admin, namaBarang, namaUnit, kode, tahunTxt, kondisi, gambarPilihan[0]);
                    return null;
                }
                @Override protected void done() {
                    btnSimpan.setEnabled(true);
                    try { get(); dialog.dispose(); muatDataInventaris(); }
                    catch (Exception e) { tampilkanOperasiGagal("Data unit tidak dapat disimpan.", e, lblError); }
                }
            }.execute();
        });

        dialog.setContentPane(isi);
        dialog.pack();
        dialog.setSize(560, Math.min(660, dialog.getHeight()));
        dialog.setLocationRelativeTo(pemilik);
        dialog.setVisible(true); // blocking sampai ditutup

        if (root != null) {
            redup.setVisible(false);
            root.setGlassPane(glassLama);
        }
    }

    private Admin adminAktif() {
        if (!(SesiPengguna.getPengguna() instanceof Admin)) throw new IllegalStateException("Sesi admin tidak ditemukan. Silakan login kembali.");
        return (Admin) SesiPengguna.getPengguna();
    }

    private void tampilkanOperasiGagal(String pesan, Exception e) { tampilkanOperasiGagal(pesan, e, null); }
    private void tampilkanOperasiGagal(String pesan, Exception e, JLabel lblError) {
        Throwable sebab = e.getCause() == null ? e : e.getCause();
        if (sebab instanceof IllegalArgumentException) {
            if (lblError != null) lblError.setText(sebab.getMessage());
            else JOptionPane.showMessageDialog(this, sebab.getMessage(), "Validasi", JOptionPane.WARNING_MESSAGE);
        } else tampilkanInfrastruktur(pesan, e);
    }

    private void tampilkanInfrastruktur(String pesan, Exception e) {
        JOptionPane.showMessageDialog(this, pesan + " " + (e.getCause() == null ? "" : e.getCause().getMessage()), "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    private static String ikonDariNama(String nama) {
        String n = nama.toLowerCase();
        if (n.contains("kamera")) return "kamera";
        if (n.contains("proyektor")) return "proyektor";
        return "umum";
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
        c.setPreferredSize(new Dimension(0, 40));
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        return c;
    }

    private JComponent kotakField(JComponent input) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(8, 0), FIELD_BG, null, 0, 10);
        p.setBorder(new EmptyBorder(0, 14, 0, 8));
        p.add(input, BorderLayout.CENTER);
        return ukuranField(p);
    }

    // =====================================================================
    //  MODEL DATA
    // =====================================================================
    /** Satu baris unit inventaris dari database. */
    private static class Alat {
        int idUnit;
        String namaBarang, kode, ikon, nama, kondisi, status;
        int tahun, jumlah;
        BufferedImage gambar;

        Alat(int idUnit, String namaBarang, String kode, String ikon, int tahun, String nama, String kondisi, String status, int jumlah, BufferedImage gambar) {
            this.idUnit = idUnit;
            this.namaBarang = namaBarang;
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

    private static Color warnaStatus(String status) {
        switch (status) {
            case "Tersedia":  return HIJAU;
            case "Dipinjam":  return MERAH;
            case "Diajukan":  return ORANYE;
            default:          return UNGU; // Tidak Tersedia
        }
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
        private final AksiCell aksi = new AksiCell();

        AlatRenderer() {
            label.setOpaque(false);
            label.putClientProperty("html.disable", Boolean.TRUE);
            label.setForeground(Theme.TITLE_GREEN);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int row, int col) {
            Alat a = (Alat) v;
            switch (col) {
                case 0: return teks(a.kode, Font.PLAIN, 16);
                case 1:
                    ikon.jenis = a.ikon;
                    ikon.gambar = a.gambar;
                    return ikon;
                case 2: return teks(String.valueOf(a.tahun), Font.PLAIN, 16);
                case 3: return teks(a.nama, Font.BOLD, 16);
                case 4:
                    pill.set(a.kondisi, "Rusak".equals(a.kondisi) ? KONDISI_RUSAK : KONDISI_BAIK, 96);
                    return pill;
                case 5:
                    pill.set(a.status, warnaStatus(a.status), 104);
                    return pill;
                case 6: return teks(String.valueOf(a.jumlah), Font.BOLD, 16);
                default: return aksi;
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
        private int lebarMin;

        void set(String teks, Color bg, int lebarMin) {
            this.teks = teks;
            this.bg = bg;
            this.lebarMin = lebarMin;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(Theme.font(Font.PLAIN, 15));
            FontMetrics fm = g2.getFontMetrics();
            int w = Math.min(Math.max(lebarMin, fm.stringWidth(teks) + 36), getWidth() - 6);
            int h = Math.min(getHeight() - 4, 36);
            int x = (getWidth() - w) / 2, y = (getHeight() - h) / 2;
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(x, y, w, h, h, h));
            g2.setColor(Color.WHITE);
            g2.drawString(teks, x + (w - fm.stringWidth(teks)) / 2, y + (h - fm.getHeight()) / 2 + fm.getAscent());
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
            if (gambar != null) {
                double scale = Math.min(96.0 / gambar.getWidth(), 68.0 / gambar.getHeight());
                int w = Math.max(1, (int) Math.round(gambar.getWidth() * scale));
                int h = Math.max(1, (int) Math.round(gambar.getHeight() * scale));
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.drawImage(gambar, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, this);
            } else {
                gambarIkon(g2, jenis, (getWidth() - 96) / 2, (getHeight() - 68) / 2, 96, 68);
            }
            g2.dispose();
        }
    }

    /** Dua tombol bulat: Edit (olive) dan Nonaktifkan (merah). */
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

            // --- Nonaktifkan ---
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
    //  GAMBAR ALAT (placeholder digambar manual, sama seperti Daftar Alat mahasiswa)
    //  Kalau nanti sudah ada foto, ganti isi method ini dengan g.drawImage(...)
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
            case "laptop": {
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
            default: { // alat umum: kotak netral
                g.setColor(new Color(0xD9DDD0));
                g.fill(new RoundRectangle2D.Double(x + w * 0.22, y + h * 0.14, w * 0.56, h * 0.72, 10, 10));
                g.setColor(new Color(0x9AA58A));
                g.setStroke(new BasicStroke(2f));
                g.draw(new RoundRectangle2D.Double(x + w * 0.22, y + h * 0.14, w * 0.56, h * 0.72, 10, 10));
                g.fill(new Ellipse2D.Double(x + w * 0.5 - 5, y + h * 0.5 - 5, 10, 10));
                break;
            }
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
            g2.setColor(nilai == null ? HINT : TEKS_GELAP);
            g2.drawString(nilai == null ? placeholder : nilai, 16, (h - fm.getHeight()) / 2 + fm.getAscent());

            g2.setColor(Theme.TITLE_GREEN);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int ax = w - 26, ay = h / 2 - 2;
            g2.drawLine(ax, ay, ax + 6, ay + 6);
            g2.drawLine(ax + 6, ay + 6, ax + 12, ay);
            g2.dispose();
        }
    }

    /** Tombol olive penuh (Tambah Alat). */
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

    /** Tombol pil krem dengan garis hijau (Batal / Tambah / Simpan). */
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
