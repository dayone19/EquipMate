package model;

// Status ketersediaan unit barang (Tersedia / Dipinjam / Diajukan / Tidak tersedia).
public class StatusBarang {
    private int idStatusBarang;
    private String statusBarang;

    public StatusBarang(int idStatusBarang, String statusBarang) {
        this.idStatusBarang = idStatusBarang;
        this.statusBarang = statusBarang;
    }

    public int getIdStatusBarang() {
        return idStatusBarang;
    }

    public String getStatusBarang() {
        return statusBarang;
    }

    @Override
    public String toString() {
        return statusBarang;
    }
}
