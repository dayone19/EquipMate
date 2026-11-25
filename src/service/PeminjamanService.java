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

    // Menyetujui pengajuan peminjaman dan mengubah status unit menjadi Dipinjam.
    public int setujui(int idPengajuan, Admin admin) {
        OtorisasiAdmin.pastikanAdminAktif(admin);
        return dalamTransaksi(c -> {
            PengajuanPeminjaman pengajuan = pengajuanDAO.getForUpdate(c, idPengajuan);
            if (pengajuan == null) throw new IllegalArgumentException("Pengajuan tidak ditemukan.");
            if (!"Menunggu".equalsIgnoreCase(pengajuan.getStatus().getNamaStatus())) throw new IllegalArgumentException("Pengajuan ini sudah diproses.");

            List<Integer> unitIds = detailPengajuanDAO.getUnitIds(c, idPengajuan);
            if (unitIds.isEmpty()) throw new IllegalArgumentException("Pengajuan tidak memiliki unit inventaris.");

            // Memastikan semua unit masih berstatus Diajukan dan memiliki kondisi Baik.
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

            // Mengubah status setiap unit dari Diajukan menjadi Dipinjam.
            for (int unitId : unitIds) {
                if (!inventarisDAO.ubahStatus(c, unitId, "Diajukan", "Dipinjam")) {
                    throw new IllegalArgumentException("Status unit berubah saat persetujuan diproses.");
                }
            }

            // Menyimpan keputusan admin pada data pengajuan.
            if (!pengajuanDAO.updateKeputusan(c, idPengajuan, "Disetujui", null)) {
                throw new IllegalArgumentException("Pengajuan sudah diproses admin lain.");
            }
            return idPeminjaman;
        });
    }

    // Menolak pengajuan dan mengembalikan status unit menjadi Tersedia.
    public void tolak(int idPengajuan, Admin admin, String alasan) {
        OtorisasiAdmin.pastikanAdminAktif(admin);
        if (alasan == null || alasan.isBlank()) throw new IllegalArgumentException("Alasan penolakan wajib diisi.");
        if (alasan.trim().length() > 100) throw new IllegalArgumentException("Alasan penolakan maksimal 100 karakter.");

        dalamTransaksi(c -> {
            PengajuanPeminjaman pengajuan = pengajuanDAO.getForUpdate(c, idPengajuan);
            if (pengajuan == null) throw new IllegalArgumentException("Pengajuan tidak ditemukan.");
            if (!"Menunggu".equalsIgnoreCase(pengajuan.getStatus().getNamaStatus())) throw new IllegalArgumentException("Pengajuan ini sudah diproses.");

            List<Integer> unitIds = detailPengajuanDAO.getUnitIds(c, idPengajuan);
            if (unitIds.isEmpty()) throw new IllegalArgumentException("Pengajuan tidak memiliki unit inventaris.");

            // Mengembalikan seluruh unit yang diajukan ke status Tersedia.
            for (int unitId : unitIds) {
                if (!inventarisDAO.ubahStatus(c, unitId, "Diajukan", "Tersedia")) {
                    throw new IllegalArgumentException("Status unit berubah; penolakan dibatalkan.");
                }
            }

            // Menyimpan keputusan penolakan beserta alasan dari admin.
            if (!pengajuanDAO.updateKeputusan(c, idPengajuan, "Ditolak", alasan.trim())) {
                throw new IllegalArgumentException("Pengajuan sudah diproses admin lain.");
            }
            return null;
        });
    }

    // Menjalankan proses database dalam satu transaksi agar perubahan dapat dibatalkan jika gagal.
    private static <T> T dalamTransaksi(Operasi<T> operacao) {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                T hasil = operacao.jalankan(c);
                c.commit();
                return hasil;
            } catch (Exception e) {
                // Membatalkan seluruh perubahan jika terjadi kesalahan.
                try { c.rollback(); } catch (SQLException rollbackError) { e.addSuppressed(rollbackError); }
                if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
                throw new IllegalStateException("Gagal memproses keputusan pengajuan.", e);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengakses database peminjaman.", e);
        }
    }

    // Interface untuk menjalankan operasi database menggunakan koneksi transaksi.
    @FunctionalInterface
    private interface Operasi<T> {
        T jalankan(Connection c) throws Exception;
    }
}