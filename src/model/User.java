package model;

// Kelas Induk buat Admin dan Mahasiswa
public abstract class User {
    private int id;
    private String nim;
    private String namaLengkap;
    private String kataSandi;
    private Role role;
    private Jabatan jabatan;
    private Status status;

    public User(int id, String nim, String namaLengkap, String kataSandi, Role role, Jabatan jabatan, Status status) {
        this.id = id;
        this.nim = nim;
        this.namaLengkap = namaLengkap;
        this.kataSandi = kataSandi;
        this.role = role;
        this.jabatan = jabatan;
        this.status = status;
    }

    // Buat mengecek Password tidak null dan sesuai dengan passwordnya
    public boolean cekKataSandi(String input) {
        return kataSandi != null && kataSandi.equals(input);
    }

    // Akun bisa melakukan login kalo misal akunnya itu sudah aktif
    public boolean isAktif() {
        return status != null && "Aktif".equalsIgnoreCase(status.getNamaStatus());
    }

    // Dioverride oleh Admin dan Mahasiswa (polimorfisme).
    public abstract String getTipeAkun();

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNim() {
        return nim;
    }

    public void setNim(String nim) {this.nim = nim;}

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public void setNamaLengkap(String namaLengkap) {
        this.namaLengkap = namaLengkap;
    }

    public String getKataSandi() {
        return kataSandi;
    }

    public void setKataSandi(String kataSandi) {
        this.kataSandi = kataSandi;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public Jabatan getJabatan() {
        return jabatan;
    }

    public void setJabatan(Jabatan jabatan) {
        this.jabatan = jabatan;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return nim + " - " + namaLengkap;
    }
}
