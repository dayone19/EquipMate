package service;

import java.util.Arrays;

// Melakukan validasi input pada form ganti password mahasiswa.
public final class ValidasiGantiSandi {
    private ValidasiGantiSandi() { }

    public static String validasi(String nim, char[] sandiSekarang, char[] sandiBaru, char[] konfirmasi) {
        // Membersihkan spasi pada NIM dan memastikan NIM wajib diisi.
        String nimBersih = nim == null ? "" : nim.trim();
        if (nimBersih.isEmpty()) throw new IllegalArgumentException("NIM wajib diisi.");

        // Memastikan semua kolom password telah diisi.
        if (sandiSekarang == null || sandiSekarang.length == 0) throw new IllegalArgumentException("Password sekarang wajib diisi.");
        if (sandiBaru == null || sandiBaru.length == 0) throw new IllegalArgumentException("Password baru wajib diisi.");
        if (konfirmasi == null || konfirmasi.length == 0) throw new IllegalArgumentException("Konfirmasi password wajib diisi.");

        // Memvalidasi format NIM dan kebijakan password baru.
        ValidasiAkunMahasiswa.nim(nimBersih);
        KebijakanSandi.validasi(sandiBaru);

        // Memastikan password baru sesuai dengan konfirmasi.
        if (!Arrays.equals(sandiBaru, konfirmasi)) throw new IllegalArgumentException("Konfirmasi password baru tidak sama.");

        // Memastikan password baru berbeda dari password sebelumnya.
        if (Arrays.equals(sandiBaru, sandiSekarang)) throw new IllegalArgumentException("Password baru harus berbeda dari password sekarang.");

        return nimBersih;
    }
}