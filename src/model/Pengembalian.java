package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Pencatatan pengembalian barang dari suatu peminjaman.
public class Pengembalian {
    private int idPengembalian;
    private Peminjaman peminjaman;
    private Admin admin;
    private Mahasiswa mahasiswa;
    private LocalDate tanggalDikembalikan;
    private List<DetailPengembalian> daftarDetail = new ArrayList<>();

    public Pengembalian(int idPengembalian, Peminjaman peminjaman, Admin admin, Mahasiswa mahasiswa, LocalDate tanggalDikembalikan) {
        this.idPengembalian = idPengembalian;
        this.peminjaman = peminjaman;
        this.admin = admin;
        this.mahasiswa = mahasiswa;
        this.tanggalDikembalikan = tanggalDikembalikan;
    }

    // Untuk data baru yang belum punya ID (ID diisi dari database)
    public Pengembalian(Peminjaman peminjaman, Admin admin, Mahasiswa mahasiswa, LocalDate tanggalDikembalikan) {
        this(0, peminjaman, admin, mahasiswa, tanggalDikembalikan);
    }

    public void tambahDetail(DetailPengembalian detail) {
        daftarDetail.add(detail);
    }

    public int getIdPengembalian() {
        return idPengembalian;
    }

    public void setIdPengembalian(int idPengembalian) {
        this.idPengembalian = idPengembalian;
    }

    public Peminjaman getPeminjaman() {
        return peminjaman;
    }

    public Admin getAdmin() {
        return admin;
    }

    public Mahasiswa getMahasiswa() {
        return mahasiswa;
    }

    public LocalDate getTanggalDikembalikan() {
        return tanggalDikembalikan;
    }

    public List<DetailPengembalian> getDaftarDetail() {
        return daftarDetail;
    }

    public void setDaftarDetail(List<DetailPengembalian> daftarDetail) {
        this.daftarDetail = daftarDetail;
    }
}
