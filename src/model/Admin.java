package model;

// Staff TU (Admin)
public class Admin extends User {

    public Admin(int id, String nim, String namaLengkap, String kataSandi, Role role, Jabatan jabatan, Status status) {
        super(id, nim, namaLengkap, kataSandi, role, jabatan, status);
    }

    @Override
    public String getTipeAkun() {
        return "Admin";
    }
}
