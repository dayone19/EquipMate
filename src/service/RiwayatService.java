package service;

import dao.RiwayatDAO;
import model.Admin;
import model.HasilHalaman;
import model.Mahasiswa;
import model.RiwayatMahasiswa;
import model.RiwayatPeminjaman;
import model.User;

import java.sql.SQLException;
import java.util.Objects;

// Mengelola pembacaan riwayat peminjaman admin dan mahasiswa yang sedang login.
public final class RiwayatService {
    public static final int UKURAN_HALAMAN = 20;
    private final RiwayatDAO dao;

    public RiwayatService() { this(new RiwayatDAO()); }
    public RiwayatService(RiwayatDAO dao) { this.dao = Objects.requireNonNull(dao); }

    // Mengambil riwayat peminjaman admin berdasarkan status dan kata kunci pencarian.
    public HasilHalaman<RiwayatPeminjaman> getRiwayatAdmin(String filterStatus, String kataKunci, int halaman) {
        User aktif = SesiPengguna.getPengguna();

        // Memastikan hanya admin aktif yang dapat mengakses riwayat admin.
        OtorisasiAdmin.pastikanAdminAktif(aktif instanceof Admin ? (Admin) aktif : null);

        if (halaman < 1) throw new IllegalArgumentException("Nomor halaman tidak valid.");

        // Memvalidasi filter status yang digunakan dalam pencarian.
        String status = filterStatus == null ? "Semua" : filterStatus.trim();
        if (!status.equalsIgnoreCase("Semua") && !status.equalsIgnoreCase("Dipinjam") && !status.equalsIgnoreCase("Selesai"))
            throw new IllegalArgumentException("Filter status tidak valid.");

        String kata = kataKunci == null ? "" : kataKunci.trim();
        if (kata.length() > 50) throw new IllegalArgumentException("Kata pencarian maksimal 50 karakter.");

        // Mengamankan karakter khusus agar pencarian LIKE tidak salah menafsirkan pola.
        String pola = kata.isEmpty() ? "" : "%" + kata.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";

        try {
            return dao.getRiwayatAdmin(status.equalsIgnoreCase("Semua") ? "" : status, pola, halaman, UKURAN_HALAMAN);
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memuat riwayat peminjaman admin.", e);
        }
    }

    // Mengambil riwayat pengajuan milik mahasiswa yang sedang login.
    public HasilHalaman<RiwayatMahasiswa> getRiwayatSaya(int halaman) {
        User aktif = SesiPengguna.getPengguna();

        // Memastikan sesi berasal dari mahasiswa dengan NIM yang valid.
        if (!(aktif instanceof Mahasiswa) || aktif.getNim() == null || !aktif.getNim().matches("\\d{9}"))
            throw new IllegalStateException("Sesi mahasiswa tidak valid. Silakan login kembali.");

        if (halaman < 1) throw new IllegalArgumentException("Nomor halaman tidak valid.");

        try {
            return dao.getRiwayatSaya(aktif.getNim(), halaman, UKURAN_HALAMAN);
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memuat riwayat pengajuan.", e);
        }
    }
}