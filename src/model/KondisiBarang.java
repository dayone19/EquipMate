package model;

// Kondisi barang (Baik / Rusak).
public class KondisiBarang {
    private int idKondisi;
    private String jenisKondisi;

    public KondisiBarang(int idKondisi, String jenisKondisi) {
        this.idKondisi = idKondisi;
        this.jenisKondisi = jenisKondisi;
    }

    public int getIdKondisi() {
        return idKondisi;
    }

    public String getJenisKondisi() {
        return jenisKondisi;
    }

    // Menampilkan jenis kondisi saat dipakai di komponen UI
    @Override
    public String toString() {
        return jenisKondisi;
    }
}