package model;

// Jabatan pengguna (mis. Ketua, Wakil Ketua, Sekretaris).
public class Jabatan {
    private int idJabatan;
    private String namaJabatan;

    public Jabatan(int idJabatan, String namaJabatan) {
        this.idJabatan = idJabatan;
        this.namaJabatan = namaJabatan;
    }

    public int getIdJabatan() {
        return idJabatan;
    }

    public String getNamaJabatan() {
        return namaJabatan;
    }

    // Menampilkan nama jabatan saat dipakai di komponen UI
    @Override
    public String toString() {
        return namaJabatan;
    }
}
