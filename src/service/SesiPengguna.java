package service;

import model.User;

// Menyimpan data pengguna yang sedang login agar dapat diakses oleh seluruh frame.
public final class SesiPengguna {

    private static User penggunaAktif;

    private SesiPengguna() {
        // Mencegah pembuatan objek dari kelas ini.
    }

    // Menyimpan pengguna yang berhasil login ke dalam sesi aktif.
    public static synchronized void mulai(User user) {
        penggunaAktif = java.util.Objects.requireNonNull(user, "user");
    }

    // Mengambil data pengguna yang sedang login, atau null jika belum ada sesi.
    public static synchronized User getPengguna() {
        return penggunaAktif;
    }

    // Mengakhiri sesi dengan menghapus data pengguna yang sedang login.
    public static synchronized void akhiri() {
        penggunaAktif = null;
    }
}