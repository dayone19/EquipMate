package service;

import config.DatabaseConnection;
import dao.DetailInventarisDAO;
import dao.DetailPengajuanDAO;
import dao.PengajuanPeminjamanDAO;
import dao.UserDAO;
import model.DetailInventaris;
import model.DetailPengajuan;
import model.Mahasiswa;
import model.PengajuanPeminjaman;
import model.StatusPengajuan;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Objects;
import java.util.ArrayList;
import java.util.List;

public class PengajuanService {
    private final PengajuanPeminjamanDAO pengajuanDAO;
    private final DetailPengajuanDAO detailDAO;
    private final DetailInventarisDAO inventarisDAO;
    private final UserDAO userDAO;

    public PengajuanService() {
        this(new PengajuanPeminjamanDAO(), new DetailPengajuanDAO(), new DetailInventarisDAO(), new UserDAO());
    }

    public PengajuanService(PengajuanPeminjamanDAO pengajuanDAO, DetailPengajuanDAO detailDAO, DetailInventarisDAO inventarisDAO) {
        this(pengajuanDAO, detailDAO, inventarisDAO, new UserDAO());
    }

    public PengajuanService(PengajuanPeminjamanDAO pengajuanDAO, DetailPengajuanDAO detailDAO, DetailInventarisDAO inventarisDAO, UserDAO userDAO) {
        this.pengajuanDAO = Objects.requireNonNull(pengajuanDAO);
        this.detailDAO = Objects.requireNonNull(detailDAO);
        this.inventarisDAO = Objects.requireNonNull(inventarisDAO);
        this.userDAO = Objects.requireNonNull(userDAO);
    }

    // Mengambil seluruh data pengajuan untuk ditampilkan pada halaman admin.
    public List<PengajuanPeminjaman> getDaftarPengajuan() {
        try {
            return pengajuanDAO.getAll();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memuat daftar pengajuan.", e);
        }
    }

    // Mengajukan satu unit inventaris dengan memastikan mahasiswa dan unit memenuhi persyaratan.
    public int ajukan(Mahasiswa mahasiswa, int idUnit, LocalDate tanggalPinjam, LocalDate tanggalKembali, String alasan) {
        Objects.requireNonNull(mahasiswa, "Mahasiswa harus login terlebih dahulu.");
        if (mahasiswa.getNim() == null || mahasiswa.getNim().isBlank()) throw new IllegalArgumentException("Akun mahasiswa tidak valid.");

        // Memastikan pengajuan dilakukan oleh mahasiswa yang sedang login.
        if (!(SesiPengguna.getPengguna() instanceof Mahasiswa)
                || !mahasiswa.getNim().equals(SesiPengguna.getPengguna().getNim())) {
            throw new IllegalArgumentException("Hanya mahasiswa yang sedang login dapat mengajukan peminjaman.");
        }

        // Memvalidasi data unit, tanggal peminjaman, tanggal pengembalian, dan alasan.
        if (idUnit <= 0) throw new IllegalArgumentException("Unit inventaris tidak valid.");
        if (tanggalPinjam == null || tanggalKembali == null) throw new IllegalArgumentException("Tanggal pinjam dan kembali wajib diisi.");
        if (tanggalPinjam.isBefore(LocalDate.now())) throw new IllegalArgumentException("Tanggal pinjam tidak boleh sebelum hari ini.");
        if (tanggalPinjam.getDayOfWeek() == DayOfWeek.SATURDAY ||
                tanggalPinjam.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new IllegalArgumentException("Tanggal pinjam tidak boleh pada hari Sabtu atau Minggu.");
        }
        if (tanggalKembali.isBefore(tanggalPinjam)) throw new IllegalArgumentException("Tanggal kembali tidak boleh sebelum tanggal pinjam.");
        if (tanggalKembali.getDayOfWeek() == DayOfWeek.SATURDAY ||
                tanggalKembali.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new IllegalArgumentException("Tanggal kembali tidak boleh pada hari Sabtu atau Minggu.");
        }
        if (alasan == null || alasan.isBlank()) throw new IllegalArgumentException("Alasan peminjaman wajib diisi.");
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (!userDAO.isAktif(c, mahasiswa.getNim())) throw new IllegalArgumentException("Akun mahasiswa sudah tidak aktif.");

                // Memeriksa status dan kondisi unit agar tidak diajukan jika sedang digunakan atau tidak layak.
                String[] keadaanUnit = inventarisDAO.getStatusKondisiForUpdate(c, idUnit);
                if (keadaanUnit == null) throw new IllegalArgumentException("Unit inventaris tidak ditemukan.");

                String penggunaanAktif = inventarisDAO.getPenggunaanAktifForUpdate(c, idUnit);
                if ("Dipinjam".equalsIgnoreCase(penggunaanAktif)) throw new IllegalArgumentException("Unit sedang dipinjam.");
                if ("Diajukan".equalsIgnoreCase(penggunaanAktif)) throw new IllegalArgumentException("Unit sedang diajukan.");
                if (!"Tersedia".equalsIgnoreCase(keadaanUnit[0]) || !"Baik".equalsIgnoreCase(keadaanUnit[1])) {
                    throw new IllegalArgumentException("Unit ini tidak tersedia untuk diajukan.");
                }

                // Membuat data pengajuan dengan status awal Menunggu.
                int statusMenunggu = pengajuanDAO.getStatusId(c, "Menunggu");
                PengajuanPeminjaman pengajuan = new PengajuanPeminjaman(mahasiswa, alasan.trim(), LocalDate.now(),
                        tanggalPinjam, tanggalKembali, new StatusPengajuan(statusMenunggu, "Menunggu"));
                int idPengajuan = pengajuanDAO.insert(c, pengajuan);

                // Menghubungkan unit inventaris dengan pengajuan dan mengubah statusnya menjadi Diajukan.
                DetailInventaris unit = new DetailInventaris(idUnit);
                if (!detailDAO.insert(c, new DetailPengajuan(idPengajuan, unit))) throw new SQLException("Unit tidak berhasil ditambahkan ke pengajuan.");
                if (!inventarisDAO.updateStatus(c, idUnit, "Diajukan")) throw new IllegalArgumentException("Ketersediaan unit berubah. Muat ulang daftar alat lalu coba lagi.");

                // Menyimpan seluruh perubahan jika semua proses berhasil.
                c.commit();
                return idPengajuan;
            } catch (Exception e) {
                // Membatalkan seluruh perubahan jika salah satu proses gagal.
                try { c.rollback(); } catch (SQLException rollbackError) { e.addSuppressed(rollbackError); }
                if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
                if (e instanceof SQLException) throw new IllegalStateException("Gagal menyimpan pengajuan peminjaman.", e);
                throw new IllegalStateException("Gagal menyimpan pengajuan peminjaman.", e);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengakses database pengajuan peminjaman.", e);
        }
    }
}