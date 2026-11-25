package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Pengajuan peminjaman barang oleh mahasiswa, menunggu persetujuan Admin.
public class PengajuanPeminjaman {
    private int idPengajuan;
    private Mahasiswa mahasiswa;
    private String alasanPengajuan;
    private LocalDate tanggalPengajuan;
    private LocalDate tanggalRencanaPinjam;
    private LocalDate tanggalRencanaKembali;
    private StatusPengajuan status;
    private String statusPeminjaman;
    private String alasanPenolakan; // null jika tidak ditolak
    private List<DetailPengajuan> daftarDetail = new ArrayList<>();

    public PengajuanPeminjaman(int idPengajuan, Mahasiswa mahasiswa, String alasanPengajuan,
                               LocalDate tanggalPengajuan, LocalDate tanggalRencanaPinjam,
                               LocalDate tanggalRencanaKembali, StatusPengajuan status,
                               String alasanPenolakan) {
        this.idPengajuan = idPengajuan;
        this.mahasiswa = mahasiswa;
        this.alasanPengajuan = alasanPengajuan;
        this.tanggalPengajuan = tanggalPengajuan;
        this.tanggalRencanaPinjam = tanggalRencanaPinjam;
        this.tanggalRencanaKembali = tanggalRencanaKembali;
        this.status = status;
        this.alasanPenolakan = alasanPenolakan;
    }

    // Konstruktor ringkas (ID saja) untuk DAO
    public PengajuanPeminjaman(int idPengajuan) {
        this.idPengajuan = idPengajuan;
    }

    // Untuk pengajuan baru yang belum punya ID (ID diisi dari database)
    public PengajuanPeminjaman(Mahasiswa mahasiswa, String alasanPengajuan,
                               LocalDate tanggalPengajuan,
                               LocalDate tanggalRencanaPinjam,
                               LocalDate tanggalRencanaKembali,
                               StatusPengajuan status) {
        this(0, mahasiswa, alasanPengajuan, tanggalPengajuan,
                tanggalRencanaPinjam, tanggalRencanaKembali, status, null);
    }

    public void tambahDetail(DetailPengajuan detail) {
        daftarDetail.add(detail);
    }

    public int getIdPengajuan() {
        return idPengajuan;
    }

    public void setIdPengajuan(int idPengajuan) {
        this.idPengajuan = idPengajuan;
    }

    public Mahasiswa getMahasiswa() {
        return mahasiswa;
    }

    public String getAlasanPengajuan() {
        return alasanPengajuan;
    }

    public void setAlasanPengajuan(String alasanPengajuan) {
        this.alasanPengajuan = alasanPengajuan;
    }

    public LocalDate getTanggalPengajuan() {
        return tanggalPengajuan;
    }

    public LocalDate getTanggalRencanaPinjam() {
        return tanggalRencanaPinjam;
    }

    public LocalDate getTanggalRencanaKembali() {
        return tanggalRencanaKembali;
    }

    public StatusPengajuan getStatus() {
        return status;
    }

    public String getStatusPeminjaman() { return statusPeminjaman; }

    public void setStatusPeminjaman(String statusPeminjaman) { this.statusPeminjaman = statusPeminjaman; }

    public void setStatus(StatusPengajuan status) {
        this.status = status;
    }

    public String getAlasanPenolakan() {
        return alasanPenolakan;
    }

    public void setAlasanPenolakan(String alasanPenolakan) {
        this.alasanPenolakan = alasanPenolakan;
    }

    public List<DetailPengajuan> getDaftarDetail() {
        return daftarDetail;
    }

    public void setDaftarDetail(List<DetailPengajuan> daftarDetail) {
        this.daftarDetail = daftarDetail;
    }
}
