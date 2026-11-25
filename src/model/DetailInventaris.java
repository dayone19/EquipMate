package model;

// Satu unit fisik barang, misalnya Laptop dengan kode LAP-001
public class DetailInventaris {
    private int idUnit;
    private String kodeInventaris;
    private BarangInventaris barang;
    private String namaUnit;
    private byte[] gambar; // kolom longblob, null jika unit belum punya foto
    private KondisiBarang kondisi;
    private StatusBarang statusBarang;

    public DetailInventaris(int idUnit, String kodeInventaris, String namaUnit, byte[] gambar, BarangInventaris barang, KondisiBarang kondisi, StatusBarang statusBarang) {
        this.idUnit = idUnit;
        this.kodeInventaris = kodeInventaris;
        this.namaUnit = namaUnit;
        this.gambar = gambar;
        this.barang = barang;
        this.kondisi = kondisi;
        this.statusBarang = statusBarang;
    }

    // Untuk unit baru; id dibuat otomatis oleh database
    public DetailInventaris(String kodeInventaris, String namaUnit, byte[] gambar,BarangInventaris barang, KondisiBarang kondisi, StatusBarang statusBarang) {
        this(0, kodeInventaris, namaUnit, gambar, barang, kondisi, statusBarang);
    }

    // Konstruktor ringan untuk DAO yang hanya butuh id unit
    public DetailInventaris(int idUnit) {
        this.idUnit = idUnit;
    }

    // Unit hanya bisa diajukan jika berstatus Tersedia dan kondisinya Baik
    public boolean isTersedia() {
        return statusBarang != null && "Tersedia".equalsIgnoreCase(statusBarang.getStatusBarang())
                && kondisi != null && "Baik".equalsIgnoreCase(kondisi.getJenisKondisi());
    }

    public boolean hasGambar() {
        return gambar != null && gambar.length > 0;
    }

    public int getIdUnit() {
        return idUnit;
    }

    public void setIdUnit(int idUnit) {
        this.idUnit = idUnit;
    }

    public String getKodeInventaris() {
        return kodeInventaris;
    }

    public void setKodeInventaris(String kodeInventaris) {
        this.kodeInventaris = kodeInventaris;
    }

    public String getNamaUnit() {
        return namaUnit;
    }

    public void setNamaUnit(String namaUnit) {
        this.namaUnit = namaUnit;
    }

    public byte[] getGambar() {
        return gambar;
    }

    public void setGambar(byte[] gambar) {
        this.gambar = gambar;
    }

    public BarangInventaris getBarang() {
        return barang;
    }

    public void setBarang(BarangInventaris barang) {
        this.barang = barang;
    }

    public KondisiBarang getKondisi() {
        return kondisi;
    }

    public void setKondisi(KondisiBarang kondisi) {
        this.kondisi = kondisi;
    }

    public StatusBarang getStatusBarang() {
        return statusBarang;
    }

    public void setStatusBarang(StatusBarang statusBarang) {
        this.statusBarang = statusBarang;
    }

    @Override
    public String toString() {
        return kodeInventaris + " - " + namaUnit;
    }
}