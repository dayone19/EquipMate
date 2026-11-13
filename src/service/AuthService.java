package service;

import dao.UserDAO;
import model.User;

import java.sql.SQLException;
import java.util.Objects;
import java.util.regex.Pattern;

// login dan logout
public class AuthService {

    private static final String PESAN_GAGAL = "NIM atau password salah";
    private static final Pattern POLA_NIM = Pattern.compile("\\d{9}");

    private final UserDAO userDAO;

    public AuthService() {
        this(new UserDAO());
    }

    // Constructor kedua memudahkan pengujian dengan DAO pengganti.
    public AuthService(UserDAO userDAO) {
        this.userDAO = Objects.requireNonNull(userDAO, "userDAO");
    }

    /*
     @param tipeAkun Admin.class atau Mahasiswa.class sesuai tab yang dipilih di layar login
     @return pengguna yang berhasil login, sesi pengguna ikut dimulai
     @throws IllegalArgumentException berisi pesan yang aman ditampilkan ke pengguna
     @throws IllegalStateException jika database tidak dapat diakses
    */
    public User login(String nim, char[] password, Class<? extends User> tipeAkun) {
        Objects.requireNonNull(tipeAkun, "tipeAkun");
        if (nim == null || nim.isBlank() || password == null || password.length == 0) {
            throw new IllegalArgumentException("NIM dan password wajib diisi");
        }
        String nimBersih = nim.trim();
        if (!POLA_NIM.matcher(nimBersih).matches()) {
            throw new IllegalArgumentException(PESAN_GAGAL); // tidak perlu ke database
        }

        User user = cariUser(nimBersih);

        // verifikasi tetap dijalankan walau NIM tidak ada, agar lama respons
        // tidak membocorkan NIM mana yang terdaftar.
        String hashTersimpan = (user != null) ? user.getKataSandi() : HashPembanding.NILAI;
        boolean passwordCocok = PasswordHasher.verify(password, hashTersimpan);
        if (user == null || !passwordCocok) {
            throw new IllegalArgumentException(PESAN_GAGAL);
        }

        // pesan akun nonaktif atau kesalahan halaman login
        if (!user.isAktif()) {
            throw new IllegalArgumentException("Akun tidak aktif. Hubungi admin.");
        }
        if (!tipeAkun.isInstance(user)) {
            throw new IllegalArgumentException(
                    "Akun ini terdaftar sebagai " + user.getTipeAkun() + ". Pilih tab yang sesuai.");
        }
        SesiPengguna.mulai(user);
        return user;
    }

    // memutuskan sesi pengguna yang sedang login
    public void logout() {
        SesiPengguna.akhiri();
    }

    // kegagalan akses database saat login
    private User cariUser(String nim) {
        try {
            return userDAO.getByNim(nim);
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengakses database saat login", e);
        }
    }

    // dihitung sekali saat pertama dipakai (bukan saat aplikasi start).
    private static final class HashPembanding {
        static final String NILAI = PasswordHasher.hash("tidak-dipakai".toCharArray());
    }
}