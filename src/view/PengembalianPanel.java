package view;

import model.Admin;
import model.DetailPengajuan;
import model.KondisiBarang;
import model.Peminjaman;
import service.PengembalianService;
import service.SesiPengguna;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Halaman admin untuk mencatat pengembalian beserta kondisi masing-masing unit. */
public class PengembalianPanel extends JPanel {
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
        daftar.add(pesanKosong);
        JScrollPane scroll = new JScrollPane(daftar);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.CREAM);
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
            for (Peminjaman p : peminjaman) daftar.add(kartu(p));
        }
        daftar.revalidate(); daftar.repaint();
    }

    private JComponent kartu(Peminjaman p) {
        JPanel card = new JPanel(new BorderLayout(16, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.OLIVE), new EmptyBorder(14, 18, 14, 18)));
        StringBuilder names = new StringBuilder();
        for (DetailPengajuan d : p.getPengajuan().getDaftarDetail()) {
            if (names.length() > 0) names.append(", ");
            names.append(d.getUnit().getNamaUnit());
        }
        JLabel info = new JLabel("<html><b>Peminjam:</b> " + escape(p.getPengajuan().getMahasiswa().getNamaLengkap())
                + " &nbsp; | &nbsp; <b>Unit:</b> " + escape(names.toString())
                + "<br><b>Batas kembali:</b> " + p.getTanggalKembali() + " &nbsp; | &nbsp; <b>ID pinjaman:</b> " + p.getIdPeminjaman() + "</html>");
        info.setFont(Theme.font(Font.PLAIN, 16)); info.setForeground(Theme.TITLE_GREEN);
        card.add(info, BorderLayout.CENTER);
        JButton btn = new JButton("Catat Pengembalian");
        btn.setFont(Theme.font(Font.BOLD, 15));
        btn.addActionListener(e -> bukaForm(p));
        card.add(btn, BorderLayout.EAST);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        daftar.add(Box.createVerticalStrut(10));
        return card;
    }

    private void bukaForm(Peminjaman p) {
        List<KondisiBarang> pilihan;
        try { pilihan = service.getPilihanKondisi(); }
        catch (RuntimeException e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE); return; }
        if (pilihan.isEmpty()) { JOptionPane.showMessageDialog(this, "Data kondisi barang belum tersedia.", "Kesalahan", JOptionPane.ERROR_MESSAGE); return; }

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        Map<Integer, JComboBox<KondisiBarang>> fields = new LinkedHashMap<>();
        for (DetailPengajuan detail : p.getPengajuan().getDaftarDetail()) {
            form.add(new JLabel(detail.getUnit().getNamaUnit() + " (" + detail.getUnit().getKodeInventaris() + ")"));
            JComboBox<KondisiBarang> combo = new JComboBox<>(pilihan.toArray(new KondisiBarang[0]));
            fields.put(detail.getUnit().getIdUnit(), combo);
            form.add(combo);
        }
        int confirm = JOptionPane.showConfirmDialog(this, form, "Kondisi Unit Saat Dikembalikan",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (confirm != JOptionPane.OK_OPTION) return;

        Map<Integer, Integer> kondisi = new LinkedHashMap<>();
        for (Map.Entry<Integer, JComboBox<KondisiBarang>> entry : fields.entrySet()) {
            KondisiBarang selected = (KondisiBarang) entry.getValue().getSelectedItem();
            if (selected == null) { JOptionPane.showMessageDialog(this, "Pilih kondisi untuk semua unit.", "Validasi", JOptionPane.WARNING_MESSAGE); return; }
            kondisi.put(entry.getKey(), selected.getIdKondisi());
        }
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

    private static String escape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
