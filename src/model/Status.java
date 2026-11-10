package model;

// Status Akun User apakah (Aktif/Nonaktif)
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

    @Override
    public String toString() {
        return namaStatus;
    }
}
