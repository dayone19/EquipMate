package service;

import config.DatabaseConnection;
import dao.DetailInventarisDAO;
import dao.DetailPengajuanDAO;
import dao.PeminjamanDAO;
import dao.PengajuanPeminjamanDAO;
import model.Admin;
import model.Peminjaman;
import model.PengajuanPeminjaman;
import model.StatusPeminjaman;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

public class PeminjamanService {
    private final PengajuanPeminjamanDAO pengajuanDAO;
    private final DetailPengajuanDAO detailPengajuanDAO;
    private final PeminjamanDAO peminjamanDAO;
    private final DetailInventarisDAO inventarisDAO;

    public PeminjamanService() {
        this(new PengajuanPeminjamanDAO(), new DetailPengajuanDAO(), new PeminjamanDAO(), new DetailInventarisDAO());
    }

    public PeminjamanService(PengajuanPeminjamanDAO pengajuanDAO, DetailPengajuanDAO detailPengajuanDAO,
                             PeminjamanDAO peminjamanDAO, DetailInventarisDAO inventarisDAO) {
        this.pengajuanDAO = Objects.requireNonNull(pengajuanDAO);
        this.detailPengajuanDAO = Objects.requireNonNull(detailPengajuanDAO);
        this.peminjamanDAO = Objects.requireNonNull(peminjamanDAO);
        this.inventarisDAO = Objects.requireNonNull(inventarisDAO);
    }

    public int setujui(int idPengajuan, Admin admin) {
        pastikanAdminAktif(admin);
        return dalamTransaksi(c -> {
            PengajuanPeminjaman pengajuan = pengajuanDAO.getForUpdate(c, idPengajuan);
            if (pengajuan == null) throw new IllegalArgumentException("Pengajuan tidak ditemukan.");
            if (!"Menunggu".equalsIgnoreCase(pengajuan.getStatus().getNamaStatus())) throw new IllegalArgumentException("Pengajuan ini sudah diproses.");

            List<Integer> unitIds = detailPengajuanDAO.getUnitIds(c, idPengajuan);
            if (unitIds.isEmpty()) throw new IllegalArgumentException("Pengajuan tidak memiliki unit inventaris.");
            for (int unitId : unitIds) {
                String[] statusKondisi = inventarisDAO.getStatusKondisiForUpdate(c, unitId);
                if (statusKondisi == null || !"Diajukan".equalsIgnoreCase(statusKondisi[0])
                        || !"Baik".equalsIgnoreCase(statusKondisi[1])) {
                    throw new IllegalArgumentException("Unit pengajuan sudah tidak tersedia atau kondisinya berubah.");
                }
            }

            int statusDipinjam = peminjamanDAO.getStatusId(c, "Dipinjam");
            Peminjaman peminjaman = new Peminjaman(pengajuan, admin, pengajuan.getTanggalRencanaPinjam(),
                    pengajuan.getTanggalRencanaKembali(), new StatusPeminjaman(statusDipinjam, "Dipinjam"));
            int idPeminjaman = peminjamanDAO.insert(c, peminjaman);
            for (int unitId : unitIds) {
                if (!inventarisDAO.ubahStatus(c, unitId, "Diajukan", "Dipinjam")) {
                    throw new IllegalArgumentException("Status unit berubah saat persetujuan diproses.");
                }
            }
            if (!pengajuanDAO.updateKeputusan(c, idPengajuan, "Disetujui", null)) {
                throw new IllegalArgumentException("Pengajuan sudah diproses admin lain.");
            }
            return idPeminjaman;
        });
    }

    public void tolak(int idPengajuan, Admin admin, String alasan) {
        pastikanAdminAktif(admin);
        if (alasan == null || alasan.isBlank()) throw new IllegalArgumentException("Alasan penolakan wajib diisi.");
        if (alasan.trim().length() > 100) throw new IllegalArgumentException("Alasan penolakan maksimal 100 karakter.");
        dalamTransaksi(c -> {
            PengajuanPeminjaman pengajuan = pengajuanDAO.getForUpdate(c, idPengajuan);
            if (pengajuan == null) throw new IllegalArgumentException("Pengajuan tidak ditemukan.");
            if (!"Menunggu".equalsIgnoreCase(pengajuan.getStatus().getNamaStatus())) throw new IllegalArgumentException("Pengajuan ini sudah diproses.");
            List<Integer> unitIds = detailPengajuanDAO.getUnitIds(c, idPengajuan);
            if (unitIds.isEmpty()) throw new IllegalArgumentException("Pengajuan tidak memiliki unit inventaris.");
            for (int unitId : unitIds) {
                if (!inventarisDAO.ubahStatus(c, unitId, "Diajukan", "Tersedia")) {
                    throw new IllegalArgumentException("Status unit berubah; penolakan dibatalkan.");
                }
            }
            if (!pengajuanDAO.updateKeputusan(c, idPengajuan, "Ditolak", alasan.trim())) {
                throw new IllegalArgumentException("Pengajuan sudah diproses admin lain.");
            }
            return null;
        });
    }

    private static void pastikanAdminAktif(Admin admin) {
        if (admin == null || !(SesiPengguna.getPengguna() instanceof Admin)
                || admin.getNim() == null || !admin.getNim().equals(SesiPengguna.getPengguna().getNim())) {
            throw new IllegalArgumentException("Aksi ini hanya dapat dilakukan oleh admin yang sedang login.");
        }
    }

    private static <T> T dalamTransaksi(Operasi<T> operacao) {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                T hasil = operacao.jalankan(c);
                c.commit();
                return hasil;
            } catch (Exception e) {
                try { c.rollback(); } catch (SQLException rollbackError) { e.addSuppressed(rollbackError); }
                if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
                throw new IllegalStateException("Gagal memproses keputusan pengajuan.", e);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengakses database peminjaman.", e);
        }
    }

    @FunctionalInterface private interface Operasi<T> { T jalankan(Connection c) throws Exception; }
}
