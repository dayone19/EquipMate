package service;

import java.security.SecureRandom;

/** Pembuat sandi sementara acak dengan karakter yang mudah dibedakan. */
public final class PembuatSandiAcak {
    private static final SecureRandom ACAK = new SecureRandom();
    private static final char[] BESAR = "ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final char[] KECIL = "abcdefghijkmnopqrstuvwxyz".toCharArray();
    private static final char[] ANGKA = "23456789".toCharArray();
    private static final char[] ALFABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789".toCharArray();

    private PembuatSandiAcak() { }

    public static char[] buat() {
        char[] hasil = new char[8];
        hasil[0] = pilih(BESAR);
        hasil[1] = pilih(KECIL);
        hasil[2] = pilih(ANGKA);
        for (int i = 3; i < hasil.length; i++) hasil[i] = pilih(ALFABET);
        for (int i = hasil.length - 1; i > 0; i--) {
            int j = ACAK.nextInt(i + 1);
            char sementara = hasil[i];
            hasil[i] = hasil[j];
            hasil[j] = sementara;
        }
        return hasil;
    }

    private static char pilih(char[] alfabet) { return alfabet[ACAK.nextInt(alfabet.length)]; }
}
