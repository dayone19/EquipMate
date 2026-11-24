package service;

import model.Admin;

/** Pemeriksaan otorisasi untuk operasi administrasi. */
public final class OtorisasiAdmin {
    private OtorisasiAdmin() { }

    public static void pastikanAdminAktif(Admin admin) {
        if (admin == null || !(SesiPengguna.getPengguna() instanceof Admin)
                || !admin.isAktif() || !SesiPengguna.getPengguna().isAktif()
                || admin.getNim() == null
                || !admin.getNim().equals(SesiPengguna.getPengguna().getNim())) {
            throw new IllegalArgumentException("Aksi ini hanya dapat dilakukan oleh admin yang sedang login.");
        }
    }
}
