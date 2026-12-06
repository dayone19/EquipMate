package service;

import java.time.Year;
import java.util.regex.Pattern;

// Melakukan validasi input akun mahasiswa sebelum diproses.
public final class ValidasiAkunMahasiswa {
    private static final Pattern NIM = Pattern.compile("\\d{9}");
    private static final Pattern NAMA = Pattern.compile("[\\p{L}][\\p{L} .'-]*");

    private ValidasiAkunMahasiswa() { }

    // Memastikan NIM terdiri dari tepat 9 digit angka.
    public static String nim(String nilai) {
        String hasil = nilai == null ? "" : nilai.trim();
        if (!NIM.matcher(hasil).matches()) throw new IllegalArgumentException("NIM harus tepat 9 digit.");
        return hasil;
    }

    // Memastikan nama terdiri dari 2-100 karakter dengan format yang diperbolehkan.
    public static String nama(String nilai) {
        String hasil = nilai == null ? "" : nilai.trim();
        if (hasil.length() < 2 || hasil.length() > 100 || !NAMA.matcher(hasil).matches()) {
            throw new IllegalArgumentException("Nama harus 2-100 karakter dan hanya berisi huruf, spasi, titik, apostrof, atau tanda hubung.");
        }
        return hasil;
    }

    // Memastikan kelas wajib diisi dan maksimal 10 karakter.
    public static String kelas(String nilai) {
        String hasil = nilai == null ? "" : nilai.trim();
        if (hasil.isEmpty() || hasil.length() > 10) throw new IllegalArgumentException("Kelas wajib diisi (maksimal 10 karakter).");
        return hasil;
    }

    // Memastikan tahun masuk berupa 4 digit dan berada dalam rentang 7 tahun terakhir.
    public static int tahun(String nilai) {
        if (nilai == null || !nilai.trim().matches("\\d{4}")) {
            throw new IllegalArgumentException("Tahun masuk harus 4 digit.");
        }

        int hasil = Integer.parseInt(nilai.trim());
        int tahunSekarang = Year.now().getValue();

        if (hasil < tahunSekarang - 7 || hasil > tahunSekarang) {
            throw new IllegalArgumentException(
                    "Tahun masuk harus antara " + (tahunSekarang - 7) + " dan " + tahunSekarang + "."
            );
        }

        return hasil;
    }
}