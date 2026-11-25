package model;

// Status pengajuan (Menunggu / Disetujui / Ditolak).
public class StatusPengajuan {
    private int idStatusPengajuan;
    private String namaStatus;

    public StatusPengajuan(int idStatusPengajuan, String namaStatus) {
        this.idStatusPengajuan = idStatusPengajuan;
        this.namaStatus = namaStatus;
    }

    public int getIdStatusPengajuan() {
        return idStatusPengajuan;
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