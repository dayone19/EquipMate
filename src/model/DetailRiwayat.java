package model;

// Ringkasan satu unit pada pengajuan atau peminjaman.
public final class DetailRiwayat {
    private final int idUnit;
    private final String kode;
    private final String nama;
    private final String kondisi;
    private final byte[] gambar;

    public DetailRiwayat(int idUnit, String kode, String nama, String kondisi) {
        this(idUnit, kode, nama, kondisi, null);
    }

    public DetailRiwayat(int idUnit, String kode, String nama, String kondisi, byte[] gambar) {
        this.idUnit = idUnit;
        this.kode = kode;
        this.nama = nama;
        this.kondisi = kondisi;
        this.gambar = gambar;
    }

    public int getIdUnit() { return idUnit; }
    public String getKode() { return kode; }
    public String getNama() { return nama; }
    public String getKondisi() { return kondisi; }
    public byte[] getGambar() { return gambar; }
}
