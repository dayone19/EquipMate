package model;

// Satu unit barang yang diajukan dalam sebuah pengajuan
public class DetailPengajuan {
    private int idDetailPengajuan;
    private int idPengajuan;
    private DetailInventaris unit;

    public DetailPengajuan(int idDetailPengajuan, int idPengajuan, DetailInventaris unit) {
        this.idDetailPengajuan = idDetailPengajuan;
        this.idPengajuan = idPengajuan;
        this.unit = unit;
    }

    // Untuk detail baru; id dibuat otomatis oleh database
    public DetailPengajuan(int idPengajuan, DetailInventaris unit) {
        this(0, idPengajuan, unit);
    }

    public int getIdDetailPengajuan() {
        return idDetailPengajuan;
    }

    public void setIdDetailPengajuan(int idDetailPengajuan) {
        this.idDetailPengajuan = idDetailPengajuan;
    }

    public int getIdPengajuan() {
        return idPengajuan;
    }

    public void setIdPengajuan(int idPengajuan) {
        this.idPengajuan = idPengajuan;
    }

    public DetailInventaris getUnit() {
        return unit;
    }

    public void setUnit(DetailInventaris unit) {
        this.unit = unit;
    }
}