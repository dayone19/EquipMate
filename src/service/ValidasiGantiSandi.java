package service;

import java.util.Arrays;

/** Validasi murni untuk form ganti sandi mahasiswa. */
public final class ValidasiGantiSandi {
    private ValidasiGantiSandi() { }

    public static String validasi(String nim, char[] sandiSekarang, char[] sandiBaru, char[] konfirmasi) {
        String nimBersih = nim == null ? "" : nim.trim();
        if (nimBersih.isEmpty()) throw new IllegalArgumentException("NIM wajib diisi.");
        if (sandiSekarang == null || sandiSekarang.length == 0) throw new IllegalArgumentException("Password sekarang wajib diisi.");
        if (sandiBaru == null || sandiBaru.length == 0) throw new IllegalArgumentException("Password baru wajib diisi.");
        if (konfirmasi == null || konfirmasi.length == 0) throw new IllegalArgumentException("Konfirmasi password wajib diisi.");
        ValidasiAkunMahasiswa.nim(nimBersih);
        KebijakanSandi.validasi(sandiBaru);
        if (!Arrays.equals(sandiBaru, konfirmasi)) throw new IllegalArgumentException("Konfirmasi password baru tidak sama.");
        if (Arrays.equals(sandiBaru, sandiSekarang)) throw new IllegalArgumentException("Password baru harus berbeda dari password sekarang.");
        return nimBersih;
    }
}
