package model;

public class BarangInventaris {
    private int idBarang;
    private String nama;
    private int tahunMasuk;
    private int jumlah;

    // Buat dipake di DAO nanti saat baca data dari database
    public BarangInventaris(int idBarang, String nama, int tahunMasuk, int jumlah) {
        this.idBarang = idBarang;
        this.nama = nama;
        this.tahunMasuk = tahunMasuk;
        this.jumlah = jumlah;
    }

    // Ini nanti dipake saat menambah barang baru (nanti idnya itu dibuat otomatis oleh database)
    public BarangInventaris(String nama, int tahunMasuk, int jumlah) {
        this(0, nama, tahunMasuk, jumlah);
    }

    public int getIdBarang() {
        return idBarang;
    }

    public void setIdBarang(int idBarang) {
        this.idBarang = idBarang;
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        this.nama = nama;
    }

    public int getTahunMasuk() {
        return tahunMasuk;
    }

    public void setTahunMasuk(int tahunMasuk) {
        this.tahunMasuk = tahunMasuk;
    }

    public int getJumlah() {
        return jumlah;
    }

    public void setJumlah(int jumlah) {
        if (jumlah < 0) {
            throw new IllegalArgumentException("Jumlah tidak boleh negatif");
        }
        this.jumlah = jumlah;
    }

    @Override
    public String toString() {
        return nama;
    }
}
