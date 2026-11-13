package service;

import dao.UserDAO;
import model.Admin;
import model.Jabatan;
import model.Mahasiswa;
import model.Role;
import model.Status;
import model.User;

import java.sql.SQLException;

// uji logika sementara AuthService dengan DAO pengganti (tanpa database)
public class TestAuthService {

    private static int gagal = 0;

    public static void main(String[] args) {
        Status aktif = new Status(1, "Aktif");
        Status nonaktif = new Status(2, "Nonaktif");
        Role roleAdmin = new Role(1, "Admin");
        Role roleUser = new Role(2, "User");
        Jabatan staff = new Jabatan(4, "Staff TU");
        Jabatan ketua = new Jabatan(1, "Ketua");

        User admin = new Admin(1, "000000001", "Kak Maya",
                PasswordHasher.hash("kakmaya".toCharArray()), roleAdmin, staff, aktif);
        User mhs = new Mahasiswa(2, "251402001", "Farah",
                PasswordHasher.hash("farah".toCharArray()), roleUser, ketua, aktif, "Kom A", 2025);
        User mhsNonaktif = new Mahasiswa(3, "251402002", "Salvario",
                PasswordHasher.hash("salvario".toCharArray()), roleUser, ketua, nonaktif, "Kom A", 2025);
        User masihPlaintext = new Mahasiswa(4, "251402003", "Ahmad",
                "ahmad", roleUser, ketua, aktif, "Kom A", 2025);

        AuthService service = new AuthService(new UserDAO() {
            @Override
            public User getByNim(String nim) {
                for (User u : new User[] {admin, mhs, mhsNonaktif, masihPlaintext}) {
                    if (u.getNim().equals(nim)) {
                        return u;
                    }
                }
                return null;
            }
        });

        harapBerhasil("admin di tab Admin", () -> service.login("000000001", "kakmaya".toCharArray(), Admin.class));
        harapBerhasil("mahasiswa di tab Mahasiswa", () -> service.login(" 251402001 ", "farah".toCharArray(), Mahasiswa.class));
        harapGagal("password salah", "NIM atau password salah", () -> service.login("000000001", "salah".toCharArray(), Admin.class));
        harapGagal("NIM tidak terdaftar", "NIM atau password salah", () -> service.login("999999999", "apa".toCharArray(), Admin.class));
        harapGagal("NIM bukan 9 digit", "NIM atau password salah", () -> service.login("abc", "x".toCharArray(), Admin.class));
        harapGagal("field kosong", "wajib diisi", () -> service.login("", "x".toCharArray(), Admin.class));
        harapGagal("password kosong", "wajib diisi", () -> service.login("000000001", new char[0], Admin.class));
        harapGagal("akun nonaktif", "tidak aktif", () -> service.login("251402002", "salvario".toCharArray(), Mahasiswa.class));
        harapGagal("mahasiswa di tab Admin", "Pilih tab", () -> service.login("251402001", "farah".toCharArray(), Admin.class));
        harapGagal("password di DB masih plaintext", "NIM atau password salah", () -> service.login("251402003", "ahmad".toCharArray(), Mahasiswa.class));

        // sesi & logout
        harapBerhasil("sesi aktif setelah login", () -> {
            service.logout();
            service.login("000000001", "kakmaya".toCharArray(), Admin.class);
            if (SesiPengguna.getPengguna() == null
                    || !"000000001".equals(SesiPengguna.getPengguna().getNim())) {
                throw new IllegalStateException("sesi tidak terisi");
            }
        });
        harapBerhasil("logout mengosongkan sesi", () -> {
            service.logout();
            if (SesiPengguna.getPengguna() != null) {
                throw new IllegalStateException("sesi masih terisi");
            }
        });
        harapBerhasil("login gagal tidak membuat sesi", () -> {
            tangkap(() -> service.login("000000001", "salah".toCharArray(), Admin.class));
            if (SesiPengguna.getPengguna() != null) {
                throw new IllegalStateException("sesi terisi padahal login gagal");
            }
        });

        // ----- database bermasalah -----
        AuthService servisRusak = new AuthService(new UserDAO() {
            @Override
            public User getByNim(String nim) throws SQLException {
                throw new SQLException("simulasi database mati");
            }
        });
        try {
            servisRusak.login("000000001", "kakmaya".toCharArray(), Admin.class);
            gagal++;
            System.out.println("[GAGAL] database mati -> seharusnya IllegalStateException");
        } catch (IllegalStateException e) {
            boolean penyebabAda = e.getCause() instanceof SQLException;
            if (!penyebabAda) {
                gagal++;
            }
            System.out.println((penyebabAda ? "[OK]    " : "[GAGAL] ") + "database mati -> IllegalStateException (penyebab SQLException dipertahankan)");
        } catch (IllegalArgumentException e) {
            gagal++;
            System.out.println("[GAGAL] database mati malah dianggap login salah: " + e.getMessage());
        }

        long t1 = ukur(() -> tangkap(() -> service.login("999999999", "x".toCharArray(), Admin.class)));
        long t2 = ukur(() -> tangkap(() -> service.login("000000001", "salah".toCharArray(), Admin.class)));
        System.out.println("Waktu NIM tidak ada: " + t1 + " ms | NIM ada, password salah: " + t2 + " ms");

        System.out.println(gagal == 0 ? "SEMUA TES LULUS" : "ADA TES GAGAL: " + gagal);
    }

    private static void harapBerhasil(String nama, Runnable aksi) {
        try {
            aksi.run();
            System.out.println("[OK]    " + nama);
        } catch (RuntimeException e) {
            gagal++;
            System.out.println("[GAGAL] " + nama + " -> " + e.getMessage());
        }
    }

    private static void harapGagal(String nama, String isiPesan, Runnable aksi) {
        try {
            aksi.run();
            gagal++;
            System.out.println("[GAGAL] " + nama + " -> seharusnya ditolak");
        } catch (IllegalArgumentException e) {
            boolean cocok = e.getMessage().contains(isiPesan);
            if (!cocok) {
                gagal++;
            }
            System.out.println((cocok ? "[OK]    " : "[GAGAL] ") + nama + " -> \"" + e.getMessage() + "\"");
        }
    }

    private static void tangkap(Runnable aksi) {
        try {
            aksi.run();
        } catch (IllegalArgumentException ignored) {
            // diabaikan: hanya mengukur waktu
        }
    }

    private static long ukur(Runnable aksi) {
        long mulai = System.nanoTime();
        aksi.run();
        return (System.nanoTime() - mulai) / 1_000_000;
    }
}