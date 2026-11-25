package model;

// Hak akses pengguna (mis. Admin / Mahasiswa).
public class Role {
    private int idRole;
    private String namaRole;

    public Role(int idRole, String namaRole) {
        this.idRole = idRole;
        this.namaRole = namaRole;
    }

    public int getIdRole() {
        return idRole;
    }

    public String getNamaRole() {
        return namaRole;
    }

    // Menampilkan nama role saat dipakai di komponen UI
    @Override
    public String toString() {
        return namaRole;
    }
}
