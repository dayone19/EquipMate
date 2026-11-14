package model;

// Satu unit fisik barang, misalnya Laptop dengan kode LAP-001.
public class DetailInventaris {
    private int idUnit;
    private String kodeInventaris;
    private BarangInventaris barang;
    private KondisiBarang kondisi;
    private StatusBarang statusBarang;

    public DetailInventaris(int idUnit, String kodeInventaris, BarangInventaris barang, KondisiBarang kondisi, StatusBarang statusBarang) {
        this.idUnit = idUnit;
        this.kodeInventaris = kodeInventaris;
        this.barang = barang;
        this.kondisi = kondisi;
        this.statusBarang = statusBarang;
    }

    public DetailInventaris(String kodeInventaris, BarangInventaris barang, KondisiBarang kondisi, StatusBarang statusBarang) {
        this(0, kodeInventaris, barang, kondisi, statusBarang);
    }

//    note: izin tambah (yoan) untuk keperluan dao
    public DetailInventaris(int idUnit) {
        this.idUnit = idUnit;
    }

    // Unit hanya bisa diajukan jika berstatus Tersedia dan kondisinya Baik.
    public boolean isTersedia() {
        return statusBarang != null && "Tersedia".equalsIgnoreCase(statusBarang.getStatusBarang())
                && kondisi != null && "Baik".equalsIgnoreCase(kondisi.getJenisKondisi());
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
        return kodeInventaris;
    }
}
