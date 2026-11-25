package service;

import config.DatabaseConnection;
import dao.JabatanDAO;
import dao.UserDAO;
import model.Admin;
import model.Jabatan;
import model.Mahasiswa;
import model.Status;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

// Aturan dan operasi akun mahasiswa yang hanya dapat dijalankan admin aktif.
public class AkunMahasiswaService {
    private final UserDAO userDAO;
    private final JabatanDAO jabatanDAO;

    public AkunMahasiswaService() { this(new UserDAO(), new JabatanDAO()); }

    public AkunMahasiswaService(UserDAO userDAO, JabatanDAO jabatanDAO) {
        this.userDAO = Objects.requireNonNull(userDAO);
        this.jabatanDAO = Objects.requireNonNull(jabatanDAO);
    }

    public List<Mahasiswa> getDaftar(Admin admin) {
        OtorisasiAdmin.pastikanAdminAktif(admin);
        try { return userDAO.getAllMahasiswa(); }
        catch (SQLException e) { throw new IllegalStateException("Gagal memuat akun mahasiswa.", e); }
    }

    public List<Jabatan> getDaftarJabatan(Admin admin) {
        OtorisasiAdmin.pastikanAdminAktif(admin);
        try { return jabatanDAO.getMahasiswa(); }
        catch (SQLException e) { throw new IllegalStateException("Gagal memuat daftar jabatan.", e); }
    }

    public List<Status> getDaftarStatus(Admin admin) {
        OtorisasiAdmin.pastikanAdminAktif(admin);
        try { return userDAO.getAllStatus(); }
        catch (SQLException e) { throw new IllegalStateException("Gagal memuat daftar status akun.", e); }
    }

    public void tambah(Admin admin, String nim, String nama, String kelas, String tahun,
                       int idJabatan, char[] sandi) {
        OtorisasiAdmin.pastikanAdminAktif(admin);
        String nimBersih = ValidasiAkunMahasiswa.nim(nim);
        String namaBersih = ValidasiAkunMahasiswa.nama(nama);
        String kelasBersih = ValidasiAkunMahasiswa.kelas(kelas);
        int tahunMasuk = ValidasiAkunMahasiswa.tahun(tahun);
        String hash;
        try {
            KebijakanSandi.validasi(sandi);
            hash = PasswordHasher.hash(sandi);
        } finally {
            if (sandi != null) Arrays.fill(sandi, '\0');
        }

        dalamTransaksi(c -> {
            userDAO.kunciBarisMahasiswa(c);
            if (userDAO.existsByNim(c, nimBersih)) throw new IllegalArgumentException("NIM sudah terdaftar.");
            Jabatan jabatan = jabatanDAO.getMahasiswaById(c, idJabatan);
            if (jabatan == null) throw new IllegalArgumentException("Jabatan mahasiswa tidak valid.");
            pastikanJabatanTersedia(c, kelasBersih, tahunMasuk, jabatan.getIdJabatan(), null);
            Status aktif = status(c, "Aktif");
            Mahasiswa mahasiswa = new Mahasiswa(0, nimBersih, namaBersih, hash, null, jabatan, aktif, kelasBersih, tahunMasuk);
            if (!userDAO.insertMahasiswa(c, mahasiswa, hash, aktif.getIdStatus())) throw new SQLException("Akun mahasiswa gagal ditambahkan.");
            return null;
        });
    }

    public void ubah(Admin admin, String nim, String nama, String kelas, String tahun,
                     int idJabatan, int idStatus) {
        OtorisasiAdmin.pastikanAdminAktif(admin);
        String nimBersih = ValidasiAkunMahasiswa.nim(nim);
        String namaBersih = ValidasiAkunMahasiswa.nama(nama);
        String kelasBersih = ValidasiAkunMahasiswa.kelas(kelas);
        int tahunMasuk = ValidasiAkunMahasiswa.tahun(tahun);
        dalamTransaksi(c -> {
            userDAO.kunciBarisMahasiswa(c);
            Mahasiswa lama = userDAO.getMahasiswaByNim(c, nimBersih, true);
            if (lama == null) throw new IllegalArgumentException("Akun mahasiswa tidak ditemukan.");
            Jabatan jabatan = jabatanDAO.getMahasiswaById(c, idJabatan);
            if (jabatan == null) throw new IllegalArgumentException("Jabatan mahasiswa tidak valid.");
            Status status = userDAO.getStatusById(c, idStatus);
            if (status == null) throw new IllegalArgumentException("Status akun tidak valid.");
            if (isAktif(status)) pastikanJabatanTersedia(c, kelasBersih, tahunMasuk, idJabatan, nimBersih);
            else pastikanBolehNonaktif(c, nimBersih);
            lama.setNamaLengkap(namaBersih);
            lama.setKelas(kelasBersih);
            lama.setTahunMasuk(tahunMasuk);
            lama.setJabatan(jabatan);
            lama.setStatus(status);
            if (!userDAO.updateMahasiswa(c, lama)) throw new IllegalArgumentException("Akun mahasiswa gagal diperbarui.");
            return null;
        });
    }

    public void nonaktifkan(Admin admin, String nim) {
        OtorisasiAdmin.pastikanAdminAktif(admin);
        String nimBersih = ValidasiAkunMahasiswa.nim(nim);
        dalamTransaksi(c -> {
            Mahasiswa mahasiswa = userDAO.getMahasiswaByNim(c, nimBersih, true);
            if (mahasiswa == null) throw new IllegalArgumentException("Akun mahasiswa tidak ditemukan.");
            pastikanBolehNonaktif(c, nimBersih);
            Status nonaktif = status(c, "Nonaktif");
            if (!userDAO.setStatusMahasiswa(c, nimBersih, nonaktif.getIdStatus())) throw new IllegalArgumentException("Akun mahasiswa gagal dinonaktifkan.");
            return null;
        });
    }

    public void aktifkan(Admin admin, String nim) {
        OtorisasiAdmin.pastikanAdminAktif(admin);
        String nimBersih = ValidasiAkunMahasiswa.nim(nim);
        dalamTransaksi(c -> {
            userDAO.kunciBarisMahasiswa(c);
            Mahasiswa mahasiswa = userDAO.getMahasiswaByNim(c, nimBersih, true);
            if (mahasiswa == null) throw new IllegalArgumentException("Akun mahasiswa tidak ditemukan.");
            pastikanJabatanTersedia(c, mahasiswa.getKelas(), mahasiswa.getTahunMasuk(), mahasiswa.getJabatan().getIdJabatan(), nimBersih);
            Status aktif = status(c, "Aktif");
            if (!userDAO.setStatusMahasiswa(c, nimBersih, aktif.getIdStatus())) throw new IllegalArgumentException("Akun mahasiswa gagal diaktifkan.");
            return null;
        });
    }

    // Mengganti sandi akun mahasiswa aktif dan mengembalikan sandi acak hanya sekali ke pemanggil.
    public char[] resetSandi(Admin admin, String nim) {
        OtorisasiAdmin.pastikanAdminAktif(admin);
        String nimBersih = ValidasiAkunMahasiswa.nim(nim);
        char[] sandiBaru = PembuatSandiAcak.buat();
        boolean berhasil = false;
        try {
            String hashBaru = PasswordHasher.hash(sandiBaru);
            dalamTransaksi(c -> {
                if (!userDAO.ubahSandiMahasiswa(c, nimBersih, hashBaru)) {
                    throw new IllegalArgumentException("Akun mahasiswa tidak ditemukan atau tidak aktif.");
                }
                return null;
            });
            berhasil = true;
            return sandiBaru;
        } finally {
            if (!berhasil) Arrays.fill(sandiBaru, '\0');
        }
    }

    private void pastikanBolehNonaktif(Connection c, String nim) throws SQLException {
        if (userDAO.punyaPengajuanMenunggu(c, nim)) throw new IllegalArgumentException("Mahasiswa memiliki pengajuan berstatus Menunggu.");
        if (userDAO.punyaPeminjamanAktif(c, nim)) throw new IllegalArgumentException("Mahasiswa masih memiliki peminjaman aktif.");
    }

    private void pastikanJabatanTersedia(Connection c, String kelas, int tahun, int idJabatan, String nim) throws SQLException {
        if (userDAO.jabatanAktifDipakai(c, kelas, tahun, idJabatan, nim)) {
            throw new IllegalArgumentException("Jabatan tersebut sudah dipakai mahasiswa aktif pada kelas dan angkatan ini.");
        }
    }

    private Status status(Connection c, String nama) throws SQLException {
        Status hasil = userDAO.getStatusByName(c, nama);
        if (hasil == null) throw new SQLException("Data referensi status akun tidak tersedia.");
        return hasil;
    }

    private static boolean isAktif(Status status) {
        return "Aktif".equalsIgnoreCase(status.getNamaStatus());
    }

    private static <T> T dalamTransaksi(Operasi<T> operasi) {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                T hasil = operasi.jalankan(c);
                c.commit();
                return hasil;
            } catch (IllegalArgumentException e) {
                rollback(c, e);
                throw e;
            } catch (SQLIntegrityConstraintViolationException e) {
                rollback(c, e);
                if (e.getErrorCode() == 1062) throw new IllegalArgumentException("NIM sudah terdaftar.", e);
                throw new IllegalStateException("Gagal menyimpan akun mahasiswa.", e);
            } catch (Exception e) {
                rollback(c, e);
                throw new IllegalStateException("Gagal menyimpan akun mahasiswa.", e);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengakses database akun mahasiswa.", e);
        }
    }

    private static void rollback(Connection c, Exception e) {
        try {
            c.rollback();
        } catch (SQLException rollbackError) {
            e.addSuppressed(rollbackError);
        }
    }

    @FunctionalInterface
    private interface Operasi<T> {
        T jalankan(Connection c) throws Exception;
    }
}