package service;

import model.User;

// menyimpan pengguna yang sedang login agar bisa dipakai semua frame
public final class SesiPengguna {

    private static User penggunaAktif;

    private SesiPengguna() {
        // utility class
    }

    public static synchronized void mulai(User user) {
        penggunaAktif = java.util.Objects.requireNonNull(user, "user");
    }

    // @return pengguna aktif, atau null jika belum login
    public static synchronized User getPengguna() {
        return penggunaAktif;
    }

    public static synchronized void akhiri() {
        penggunaAktif = null;
    }
}