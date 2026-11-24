package service;

import java.time.Year;
import java.util.regex.Pattern;

/** Validasi murni untuk data inventaris. */
public final class ValidasiInventaris {
    private static final Pattern KODE = Pattern.compile("[A-Za-z0-9-]{3,15}");
    private ValidasiInventaris() { }

    public static String kode(String nilai) {
        String hasil = nilai == null ? "" : nilai.trim();
        if (!KODE.matcher(hasil).matches()) throw new IllegalArgumentException("Kode unik harus 3-15 karakter: huruf, angka, atau tanda hubung.");
        return hasil;
    }

    public static String namaBarang(String nilai) {
        String hasil = nilai == null ? "" : nilai.trim();
        if (hasil.length() < 1 || hasil.length() > 50) throw new IllegalArgumentException("Nama barang wajib 1-50 karakter.");
        return hasil;
    }

    public static String namaUnit(String nilai) {
        String hasil = nilai == null ? "" : nilai.trim();
        if (hasil.length() < 1 || hasil.length() > 100) throw new IllegalArgumentException("Nama unit wajib 1-100 karakter.");
        return hasil;
    }

    public static int tahun(String nilai) {
        if (nilai == null || !nilai.trim().matches("\\d{4}")) throw new IllegalArgumentException("Tahun masuk harus 4 digit.");
        int tahun = Integer.parseInt(nilai.trim());
        if (tahun < 2000 || tahun > Year.now().getValue() + 1) throw new IllegalArgumentException("Tahun masuk harus antara 2000 dan tahun depan.");
        return tahun;
    }
}
