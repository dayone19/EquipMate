package service;

/** Pemeriksaan password tanpa akses database. */
public final class KebijakanSandi {
    private KebijakanSandi() { }

    public static void validasi(char[] sandi) {
        if (sandi == null || sandi.length < 8 || sandi.length > 64) {
            throw new IllegalArgumentException("Kata sandi harus 8-64 karakter.");
        }
        boolean huruf = false;
        boolean angka = false;
        for (char c : sandi) {
            if (Character.isLetter(c)) huruf = true;
            if (Character.isDigit(c)) angka = true;
        }
        if (!huruf || !angka) throw new IllegalArgumentException("Kata sandi harus mengandung huruf dan angka.");
    }
}
