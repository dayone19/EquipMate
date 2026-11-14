package dao;

import model.DetailInventaris;
import java.util.List;

public class TestDetailInventarisDAO {
    public static void main(String[] args) {

        DetailInventarisDAO dao = new DetailInventarisDAO();

        List<DetailInventaris> daftarUnit = dao.getAll();

        if (daftarUnit.isEmpty()) {
            System.out.println("Data inventaris tidak ditemukan.");
        } else {
            System.out.println("===== DAFTAR DETAIL INVENTARIS =====");

            for (DetailInventaris unit : daftarUnit) {
                System.out.println("ID Unit          : " + unit.getIdUnit());
                System.out.println("Kode Inventaris  : " + unit.getKodeInventaris());
                System.out.println("ID Barang        : " + unit.getBarang().getIdBarang());
                System.out.println("Nama Barang      : " + unit.getBarang().getNama());
                System.out.println("Tahun Masuk      : " + unit.getBarang().getTahunMasuk());
                System.out.println("Jumlah Barang    : " + unit.getBarang().getJumlah());
                System.out.println("ID Kondisi       : " + unit.getKondisi().getIdKondisi());
                System.out.println("Kondisi          : " + unit.getKondisi().getJenisKondisi());
                System.out.println("ID Status        : " + unit.getStatusBarang().getIdStatusBarang());
                System.out.println("Status           : " + unit.getStatusBarang().getStatusBarang());
                System.out.println("Bisa Dipinjam    : " + unit.isTersedia());
                System.out.println("--------------------------------------");
            }

            System.out.println("Total Unit Inventaris: " + daftarUnit.size());
        }
    }
}