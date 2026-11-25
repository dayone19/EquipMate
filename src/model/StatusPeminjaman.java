package model;

// Status peminjaman (Dipinjam / Selesai).
public class StatusPeminjaman {
    private int idStatusPeminjaman;
    private String namaStatus;

    public StatusPeminjaman(int idStatusPeminjaman, String namaStatus) {
        this.idStatusPeminjaman = idStatusPeminjaman;
        this.namaStatus = namaStatus;
    }

    public int getIdStatusPeminjaman() {
        return idStatusPeminjaman;
    }

    public String getNamaStatus() {
        return namaStatus;
    }

    // Menampilkan nama status saat dipakai di komponen UI
    @Override
    public String toString() {
        return namaStatus;
    }
}