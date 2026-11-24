package view;

import model.DetailRiwayat;
import model.HasilHalaman;
import model.RiwayatPeminjaman;
import service.RiwayatService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Halaman read-only riwayat peminjaman untuk admin. */
public final class RiwayatAdminPanel extends JPanel {
    private static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("d/M/uuuu");
    private final RiwayatService service = new RiwayatService();
    private final TabelModel model = new TabelModel();
    private final JComboBox<String> status = new JComboBox<>(new String[]{"Semua", "Dipinjam", "Selesai"});
    private final JTextField cari = new JTextField(24);
    private final JLabel pesan = new JLabel(" ");
    private final JLabel halamanLabel = new JLabel("Halaman 1");
    private final JButton sebelumnya = new JButton("Sebelumnya");
    private final JButton berikutnya = new JButton("Berikutnya");
    private final Timer timerCari = new Timer(300, e -> { halaman = 1; muatData(); });
    private SwingWorker<HasilHalaman<RiwayatPeminjaman>, Void> pemuatAktif;
    private int halaman = 1, jumlahHalaman = 1;
    private long nomorPermintaan;

    public RiwayatAdminPanel() {
        super(new BorderLayout(12, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(22, 26, 18, 26));
        JPanel atas = new JPanel();
        atas.setOpaque(false);
        atas.setLayout(new BoxLayout(atas, BoxLayout.Y_AXIS));
        JLabel judul = new JLabel("Riwayat Peminjaman");
        judul.setFont(Theme.font(Font.BOLD, 30));
        judul.setForeground(Theme.TITLE_GREEN);
        judul.setBorder(new EmptyBorder(0, 0, 10, 0));
        atas.add(judul);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        top.setOpaque(false);
        top.add(new JLabel("Cari nama, NIM, atau unit:"));
        top.add(cari);
        top.add(new JLabel("Status:"));
        top.add(status);
        JButton muat = new JButton("Muat ulang");
        top.add(muat);
        atas.add(top);
        add(atas, BorderLayout.NORTH);
        JTable tabel = new JTable(model);
        tabel.setRowHeight(34);
        tabel.setFont(Theme.font(Font.PLAIN, 15));
        tabel.setBackground(Theme.CREAM);
        tabel.setForeground(Theme.TITLE_GREEN);
        tabel.setGridColor(new Color(0xC9, 0xD4, 0xB6));
        tabel.setSelectionBackground(Theme.SAGE);
        tabel.setSelectionForeground(Theme.TITLE_GREEN);
        tabel.getTableHeader().setBackground(Theme.CREAM);
        tabel.getTableHeader().setForeground(Theme.TITLE_GREEN);
        tabel.getTableHeader().setFont(Theme.font(Font.BOLD, 16));
        tabel.getTableHeader().setReorderingAllowed(false);
        tabel.setFillsViewportHeight(true);
        tabel.setAutoCreateRowSorter(true);
        add(new JScrollPane(tabel), BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        pesan.setForeground(Theme.TITLE_GREEN);
        bottom.add(pesan, BorderLayout.WEST);
        JPanel paging = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        paging.setOpaque(false);
        paging.add(sebelumnya); paging.add(halamanLabel); paging.add(berikutnya);
        bottom.add(paging, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
        muat.addActionListener(e -> { halaman = 1; muatData(); });
        status.addActionListener(e -> { halaman = 1; muatData(); });
        sebelumnya.addActionListener(e -> { if (halaman > 1) { halaman--; muatData(); } });
        berikutnya.addActionListener(e -> { if (halaman < jumlahHalaman) { halaman++; muatData(); } });
        timerCari.setRepeats(false);
        cari.getDocument().addDocumentListener(new DocumentListener() {
            private void berubah() { timerCari.restart(); }
            public void insertUpdate(DocumentEvent e) { berubah(); }
            public void removeUpdate(DocumentEvent e) { berubah(); }
            public void changedUpdate(DocumentEvent e) { berubah(); }
        });
        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || tabel.getSelectedRow() < 0) return;
            int row = tabel.convertRowIndexToModel(tabel.getSelectedRow());
            tampilkanDetail(model.get(row));
        });
        muatData();
    }

    private void muatData() {
        setLoading(true);
        if (pemuatAktif != null) pemuatAktif.cancel(true);
        final int halamanDiminta = halaman;
        final long idPermintaan = ++nomorPermintaan;
        pemuatAktif = new SwingWorker<HasilHalaman<RiwayatPeminjaman>, Void>() {
            protected HasilHalaman<RiwayatPeminjaman> doInBackground() {
                return service.getRiwayatAdmin(String.valueOf(status.getSelectedItem()), cari.getText(), halamanDiminta);
            }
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
                        model.setData(java.util.Collections.emptyList());
                        pesan.setText("Riwayat gagal dimuat: " + pesanGalat(ex));
                    }
                } finally { if (idPermintaan == nomorPermintaan && halamanDiminta == halaman) setLoading(false); }
            }
        };
        pemuatAktif.execute();
    }

    private void setLoading(boolean loading) {
        pesan.setText(loading ? "Memuat riwayat..." : pesan.getText());
        sebelumnya.setEnabled(!loading && halaman > 1);
        berikutnya.setEnabled(!loading && halaman < jumlahHalaman);
    }

    private void tampilkanDetail(RiwayatPeminjaman r) {
        StringBuilder teks = new StringBuilder("Peminjaman #").append(r.getIdPeminjaman())
                .append("\nMahasiswa: ").append(r.getNamaMahasiswa()).append(" ( ").append(r.getNimMahasiswa()).append(" )")
                .append("\nTanggal pinjam: ").append(tanggal(r.getTanggalPinjam()))
                .append("\nRencana kembali: ").append(tanggal(r.getTanggalRencanaKembali()))
                .append("\nTanggal dikembalikan: ").append(tanggal(r.getTanggalDikembalikan()))
                .append("\nStatus: ").append(r.getStatus()).append(r.isTerlambat() ? " — Terlambat" : "")
                .append("\nAdmin penyetuju: ").append(r.getNamaAdminPenyetuju())
                .append("\nAdmin penerima: ").append(r.getNamaAdminPenerima() == null ? "-" : r.getNamaAdminPenerima())
                .append("\nUnit:");
        for (DetailRiwayat unit : r.getUnit()) teks.append("\n• ").append(unit.getKode()).append(" — ")
                .append(unit.getNama()).append(" (kondisi: ").append(unit.getKondisi()).append(')');
        JOptionPane.showMessageDialog(this, teks.toString(), "Detail riwayat", JOptionPane.INFORMATION_MESSAGE);
    }

    private static String tanggal(java.time.LocalDate d) { return d == null ? "-" : FORMAT_TANGGAL.format(d); }
    private static String pesanGalat(Exception e) {
        Throwable t = e;
        while (t.getCause() != null && (t instanceof java.util.concurrent.ExecutionException
                || t instanceof java.util.concurrent.CompletionException)) t = t.getCause();
        if (t instanceof IllegalArgumentException || t instanceof IllegalStateException) return t.getMessage();
        return "Data riwayat tidak dapat dimuat. Periksa koneksi database.";
    }

    private static final class TabelModel extends AbstractTableModel {
        private final String[] kolom = {"ID", "Tanggal pinjam", "Rencana kembali", "Dikembalikan", "Mahasiswa", "Unit", "Status", "Keterlambatan"};
        private List<RiwayatPeminjaman> data = new ArrayList<>();
        void setData(List<RiwayatPeminjaman> rows) { data = new ArrayList<>(rows); fireTableDataChanged(); }
        RiwayatPeminjaman get(int row) { return data.get(row); }
        public int getRowCount() { return data.size(); }
        public int getColumnCount() { return kolom.length; }
        public String getColumnName(int col) { return kolom[col]; }
        public Object getValueAt(int row, int col) {
            RiwayatPeminjaman r = data.get(row);
            switch (col) {
                case 0: return r.getIdPeminjaman();
                case 1: return tanggal(r.getTanggalPinjam());
                case 2: return tanggal(r.getTanggalRencanaKembali());
                case 3: return tanggal(r.getTanggalDikembalikan());
                case 4: return r.getNamaMahasiswa() + " (" + r.getNimMahasiswa() + ")";
                case 5: return r.getUnit().size() + " unit: " + ringkasan(r.getUnit());
                case 6: return r.getStatus();
                default: return r.isTerlambat() ? "Terlambat" : "-";
            }
        }
        private String ringkasan(List<DetailRiwayat> unit) {
            List<String> kode = new ArrayList<>();
            for (DetailRiwayat d : unit) kode.add(d.getKode());
            return String.join(", ", kode);
        }
    }
}
