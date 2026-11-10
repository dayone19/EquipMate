package model;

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

    @Override
    public String toString() {
        return namaJabatan;
    }
}