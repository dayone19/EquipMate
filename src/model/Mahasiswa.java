package model;

// Mahasiswa (Ketua, Wakil Ketua, Sekretaris).
public class Mahasiswa extends User {
    private String kelas;
    private int tahunMasuk;

    public Mahasiswa(int id, String nim, String namaLengkap, String kataSandi,
                     Role role, Jabatan jabatan, Status status,
                     String kelas, int tahunMasuk) {
        super(id, nim, namaLengkap, kataSandi, role, jabatan, status);
        this.kelas = kelas;
        this.tahunMasuk = tahunMasuk;
    }

    // Konstruktor ringkas (NIM dan nama saja) untuk DAO pengajuan peminjaman
    public Mahasiswa(String nim, String namaLengkap) {
        super(0, nim, namaLengkap, null, null, null, null);
    }

    @Override
    public String getTipeAkun() {
        return "Mahasiswa";
    }

    public String getKelas() {
        return kelas;
    }

    public void setKelas(String kelas) {
        this.kelas = kelas;
    }

    public int getTahunMasuk() {
        return tahunMasuk;
    }

    public void setTahunMasuk(int tahunMasuk) {
        this.tahunMasuk = tahunMasuk;
    }
}