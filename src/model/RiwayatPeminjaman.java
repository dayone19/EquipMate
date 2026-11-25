package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Ringkasan peminjaman untuk layar riwayat admin.
public final class RiwayatPeminjaman {
    private final int idPeminjaman;
    private final String nimMahasiswa;
    private final String namaMahasiswa;
    private final LocalDate tanggalPinjam;
    private final LocalDate tanggalRencanaKembali;
    private LocalDate tanggalDikembalikan; // null jika belum dikembalikan
    private final String namaAdminPenyetuju;
    private String namaAdminPenerima; // null jika belum dikembalikan
    private final String status;
    private final boolean terlambat;
    private final List<DetailRiwayat> unit = new ArrayList<>();

    public RiwayatPeminjaman(int idPeminjaman, String nimMahasiswa, String namaMahasiswa,
                             LocalDate tanggalPinjam, LocalDate tanggalRencanaKembali,
                             LocalDate tanggalDikembalikan, String namaAdminPenyetuju,
                             String namaAdminPenerima, String status, boolean terlambat) {
        this.idPeminjaman = idPeminjaman;
        this.nimMahasiswa = nimMahasiswa;
        this.namaMahasiswa = namaMahasiswa;
        this.tanggalPinjam = tanggalPinjam;
        this.tanggalRencanaKembali = tanggalRencanaKembali;
        this.tanggalDikembalikan = tanggalDikembalikan;
        this.namaAdminPenyetuju = namaAdminPenyetuju;
        this.namaAdminPenerima = namaAdminPenerima;
        this.status = status;
        this.terlambat = terlambat;
    }

    public int getIdPeminjaman() { return idPeminjaman; }
    public String getNimMahasiswa() { return nimMahasiswa; }
    public String getNamaMahasiswa() { return namaMahasiswa; }
    public LocalDate getTanggalPinjam() { return tanggalPinjam; }
    public LocalDate getTanggalRencanaKembali() { return tanggalRencanaKembali; }
    public LocalDate getTanggalDikembalikan() { return tanggalDikembalikan; }
    public String getNamaAdminPenyetuju() { return namaAdminPenyetuju; }
    public String getNamaAdminPenerima() { return namaAdminPenerima; }
    public String getStatus() { return status; }
    public boolean isTerlambat() { return terlambat; }
    public List<DetailRiwayat> getUnit() { return unit; }
    public void tambahUnit(DetailRiwayat detail) { unit.add(detail); }
}
