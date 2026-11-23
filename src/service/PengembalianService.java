package service;

import config.DatabaseConnection;
import dao.DetailInventarisDAO;
import dao.DetailPengajuanDAO;
import dao.DetailPengembalianDAO;
import dao.PengembalianDAO;
import model.Admin;
import model.KondisiBarang;
import model.Peminjaman;
import model.Pengembalian;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class PengembalianService {
    private final PengembalianDAO pengembalianDAO;
    private final DetailPengembalianDAO detailDAO;
    private final DetailPengajuanDAO detailPengajuanDAO;
    private final DetailInventarisDAO inventarisDAO;

    public PengembalianService() {
        this(new PengembalianDAO(), new DetailPengembalianDAO(), new DetailPengajuanDAO(), new DetailInventarisDAO());
    }

    public PengembalianService(PengembalianDAO pengembalianDAO, DetailPengembalianDAO detailDAO,
                               DetailPengajuanDAO detailPengajuanDAO, DetailInventarisDAO inventarisDAO) {
        this.pengembalianDAO = Objects.requireNonNull(pengembalianDAO);
        this.detailDAO = Objects.requireNonNull(detailDAO);
        this.detailPengajuanDAO = Objects.requireNonNull(detailPengajuanDAO);
        this.inventarisDAO = Objects.requireNonNull(inventarisDAO);
    }

    public List<Peminjaman> getDaftarPeminjamanAktif() {
        try {
            List<Peminjaman> hasil = pengembalianDAO.getPeminjamanAktif();
            for (Peminjaman pinjaman : hasil) {
                for (model.DetailPengajuan detail : detailPengajuanDAO.getByPengajuanId(pinjaman.getPengajuan().getIdPengajuan())) {
                    model.DetailInventaris unit = inventarisDAO.getById(detail.getUnit().getIdUnit());
                    if (unit != null) { detail.setUnit(unit); pinjaman.getPengajuan().tambahDetail(detail); }
                }
            }
            return hasil;
        }
        catch (SQLException e) { throw new IllegalStateException("Gagal memuat daftar peminjaman aktif.", e); }
    }

    public List<KondisiBarang> getPilihanKondisi() {
        try { return detailDAO.getKondisiSemua(); }
        catch (SQLException e) { throw new IllegalStateException("Gagal memuat kondisi barang.", e); }
    }

    /** Catat kondisi setiap unit, ubah statusnya, dan selesaikan pinjaman atomik. */
    public void catatPengembalian(int idPeminjaman, Admin admin, Map<Integer, Integer> kondisiPerUnit) {
        pastikanAdminAktif(admin);
        if (idPeminjaman <= 0) throw new IllegalArgumentException("ID peminjaman tidak valid.");
        Objects.requireNonNull(kondisiPerUnit, "Kondisi tiap unit harus diisi.");
        dalamTransaksi(c -> {
            if (!pengembalianDAO.exists(c, idPeminjaman)) throw new IllegalArgumentException("Peminjaman tidak aktif atau sudah dikembalikan.");
            Peminjaman pinjaman = getPinjamanAktif(idPeminjaman);
            if (pinjaman == null) throw new IllegalArgumentException("Peminjaman tidak ditemukan.");
            List<Integer> unitIds = detailPengajuanDAO.getUnitIds(c, pinjaman.getPengajuan().getIdPengajuan());
            if (unitIds.isEmpty()) throw new IllegalArgumentException("Peminjaman tidak memiliki unit inventaris.");
            Set<Integer> expected = new HashSet<>(unitIds);
            if (!expected.equals(kondisiPerUnit.keySet())) throw new IllegalArgumentException("Kondisi wajib dicatat untuk setiap unit yang dipinjam.");

            Pengembalian pengembalian = new Pengembalian(pinjaman, admin, pinjaman.getPengajuan().getMahasiswa(), LocalDate.now());
            int idPengembalian = pengembalianDAO.insert(c, pengembalian);
            for (int idUnit : unitIds) {
                Integer idKondisi = kondisiPerUnit.get(idUnit);
                if (idKondisi == null || detailDAO.getKondisi(c, idKondisi) == null) throw new IllegalArgumentException("Pilih kondisi yang valid untuk setiap unit.");
                if (!detailDAO.insert(c, idPengembalian, idUnit, idKondisi)) throw new SQLException("Kondisi pengembalian gagal disimpan.");
                if (!inventarisDAO.catatKondisiKembali(c, idUnit, idKondisi)) throw new IllegalArgumentException("Status unit berubah. Pengembalian dibatalkan.");
            }
            if (!pengembalianDAO.setSelesai(c, idPeminjaman)) throw new IllegalArgumentException("Peminjaman sudah diproses admin lain.");
            return null;
        });
    }

    private Peminjaman getPinjamanAktif(int id) {
        try {
            for (Peminjaman p : pengembalianDAO.getPeminjamanAktif()) if (p.getIdPeminjaman() == id) return p;
            return null;
        } catch (SQLException e) { throw new IllegalStateException("Gagal membaca data peminjaman.", e); }
    }

    private static void pastikanAdminAktif(Admin admin) {
        if (admin == null || !(SesiPengguna.getPengguna() instanceof Admin) || admin.getNim() == null
                || !admin.getNim().equals(SesiPengguna.getPengguna().getNim())) {
            throw new IllegalArgumentException("Aksi ini hanya dapat dilakukan oleh admin yang sedang login.");
        }
    }

    private static <T> T dalamTransaksi(Operasi<T> operasi) {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try { T hasil = operasi.jalankan(c); c.commit(); return hasil; }
            catch (Exception e) {
                try { c.rollback(); } catch (SQLException rollbackError) { e.addSuppressed(rollbackError); }
                if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
                throw new IllegalStateException("Gagal memproses pengembalian.", e);
            }
        } catch (SQLException e) { throw new IllegalStateException("Gagal mengakses database pengembalian.", e); }
    }

    @FunctionalInterface private interface Operasi<T> { T jalankan(Connection c) throws Exception; }
}
