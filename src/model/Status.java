package model;

// Status akun pengguna (Aktif / Nonaktif).
public class Status {
    private int idStatus;
    private String namaStatus;

    public Status(int idStatus, String namaStatus) {
        this.idStatus = idStatus;
        this.namaStatus = namaStatus;
    }

    public int getIdStatus() {
        return idStatus;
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