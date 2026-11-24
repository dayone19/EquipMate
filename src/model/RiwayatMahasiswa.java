package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Ringkasan status pengajuan dan riwayat milik mahasiswa yang sedang login. */
public final class RiwayatMahasiswa {
    private final int idPengajuan;
    private final LocalDate tanggalPinjam;
    private final LocalDate tanggalKembali;
    private final String status;
    private final String alasanPenolakan;
    private final List<DetailRiwayat> unit = new ArrayList<>();

    public RiwayatMahasiswa(int idPengajuan, LocalDate tanggalPinjam, LocalDate tanggalKembali,
                            String status, String alasanPenolakan) {
        this.idPengajuan = idPengajuan;
        this.tanggalPinjam = tanggalPinjam;
        this.tanggalKembali = tanggalKembali;
        this.status = status;
        this.alasanPenolakan = alasanPenolakan;
    }

    public int getIdPengajuan() { return idPengajuan; }
    public LocalDate getTanggalPinjam() { return tanggalPinjam; }
    public LocalDate getTanggalKembali() { return tanggalKembali; }
    public String getStatus() { return status; }
    public String getAlasanPenolakan() { return alasanPenolakan; }
    public List<DetailRiwayat> getUnit() { return unit; }
    public void tambahUnit(DetailRiwayat detail) { unit.add(detail); }
}
