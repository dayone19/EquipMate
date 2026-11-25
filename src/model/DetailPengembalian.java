package model;

// Satu unit barang yang dikembalikan beserta kondisinya saat kembali
public class DetailPengembalian {
    private int idDetailPengembalian;
    private int idPengembalian;
    private DetailInventaris unit;
    private KondisiBarang kondisi;

    public DetailPengembalian(int idDetailPengembalian, int idPengembalian, DetailInventaris unit, KondisiBarang kondisi) {
        this.idDetailPengembalian = idDetailPengembalian;
        this.idPengembalian = idPengembalian;
        this.unit = unit;
        this.kondisi = kondisi;
    }

    // Untuk detail baru; id dibuat otomatis oleh database
    public DetailPengembalian(int idPengembalian, DetailInventaris unit, KondisiBarang kondisi) {
        this(0, idPengembalian, unit, kondisi);
    }

    public int getIdDetailPengembalian() {
        return idDetailPengembalian;
    }

    public void setIdDetailPengembalian(int idDetailPengembalian) {
        this.idDetailPengembalian = idDetailPengembalian;
    }

    public int getIdPengembalian() {
        return idPengembalian;
    }

    public void setIdPengembalian(int idPengembalian) {
        this.idPengembalian = idPengembalian;
    }

    public DetailInventaris getUnit() {
        return unit;
    }

    public void setUnit(DetailInventaris unit) {
        this.unit = unit;
    }

    public KondisiBarang getKondisi() {
        return kondisi;
    }

    public void setKondisi(KondisiBarang kondisi) {
        this.kondisi = kondisi;
    }
}