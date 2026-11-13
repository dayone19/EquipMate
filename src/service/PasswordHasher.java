package service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.regex.Pattern;

// hash dan verifikasi password memakai PBKDF2-HMAC-SHA256 bawaan jdk
public final class PasswordHasher {

    private static final String ALGORITMA = "PBKDF2WithHmacSHA256";
    private static final int ITERASI = 600_000;
    private static final int PANJANG_SALT = 16;
    private static final int PANJANG_HASH_BIT = 256;
    private static final Pattern POLA_HASH =
            Pattern.compile("\\d+\\$[A-Za-z0-9+/=]+\\$[A-Za-z0-9+/=]+");
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
        // utility class
    }

    public static String hash(char[] password) {
        byte[] salt = new byte[PANJANG_SALT];
        RANDOM.nextBytes(salt);
        byte[] hash = turunkan(password, salt, ITERASI);
        Base64.Encoder enc = Base64.getEncoder();
        return ITERASI + "$" + enc.encodeToString(salt) + "$" + enc.encodeToString(hash);
    }

    /** Mengembalikan false (bukan exception) untuk input null atau format tersimpan yang tidak valid. */
    public static boolean verify(char[] password, String tersimpan) {
        if (password == null || !isHashed(tersimpan)) {
            return false;
        }
        String[] bagian = tersimpan.split("\\$");
        try {
            int iterasi = Integer.parseInt(bagian[0]);
            byte[] salt = Base64.getDecoder().decode(bagian[1]);
            byte[] diharapkan = Base64.getDecoder().decode(bagian[2]);
            byte[] aktual = turunkan(password, salt, iterasi);
            return MessageDigest.isEqual(diharapkan, aktual); // perbandingan waktu-konstan
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** True jika nilai sudah berformat hash (dipakai skrip migrasi agar aman dijalankan ulang). */
    public static boolean isHashed(String nilai) {
        return nilai != null && POLA_HASH.matcher(nilai).matches();
    }

    private static byte[] turunkan(char[] password, byte[] salt, int iterasi) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterasi, PANJANG_HASH_BIT);
        try {
            return SecretKeyFactory.getInstance(ALGORITMA).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Algoritma hash tidak tersedia", e);
        } finally {
            spec.clearPassword();
        }
    }
}