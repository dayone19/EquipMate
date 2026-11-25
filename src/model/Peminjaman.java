package model;

import java.time.LocalDate;

// Peminjaman yang tercatat setelah pengajuan disetujui oleh Admin.
public class Peminjaman {
    private int idPeminjaman;
    private PengajuanPeminjaman pengajuan;
    private Admin admin;
    private LocalDate tanggalPinjam;
    private LocalDate tanggalKembali; // batas tanggal pengembalian
    private StatusPeminjaman status;

    public Peminjaman(int idPeminjaman, PengajuanPeminjaman pengajuan, Admin admin, LocalDate tanggalPinjam, LocalDate tanggalKembali, StatusPeminjaman status) {
        this.idPeminjaman = idPeminjaman;
        this.pengajuan = pengajuan;
        this.admin = admin;
        this.tanggalPinjam = tanggalPinjam;
        this.tanggalKembali = tanggalKembali;
        this.status = status;
    }

    // Untuk data baru yang belum punya ID (ID diisi dari database)
    public Peminjaman(PengajuanPeminjaman pengajuan, Admin admin, LocalDate tanggalPinjam, LocalDate tanggalKembali, StatusPeminjaman status) {
        this(0, pengajuan, admin, tanggalPinjam, tanggalKembali, status);
    }

    // Konstruktor ringkas (ID saja) untuk DAO
    public Peminjaman(int idPeminjaman) {
        this.idPeminjaman = idPeminjaman;
    }

    public int getIdPeminjaman() {
        return idPeminjaman;
    }

    public void setIdPeminjaman(int idPeminjaman) {
        this.idPeminjaman = idPeminjaman;
    }

    public PengajuanPeminjaman getPengajuan() {
        return pengajuan;
    }

    public Admin getAdmin() {
        return admin;
    }

    public LocalDate getTanggalPinjam() {
        return tanggalPinjam;
    }

    public LocalDate getTanggalKembali() {
        return tanggalKembali;
    }

    public StatusPeminjaman getStatus() {
        return status;
    }

    public void setStatus(StatusPeminjaman status) {
        this.status = status;
    }
}
