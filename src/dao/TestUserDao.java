package dao;

import model.User;

import java.sql.SQLException;

public class TestUserDao {
    public static void main(String[] args) {
        UserDAO userDAO = new UserDAO();

        try {
            User user = userDAO.getByNim("251402007");

            if (user != null) {
                System.out.println("Data ditemukan!");
                System.out.println("NIM: " + user.getNim());
                System.out.println("Nama: " + user.getNamaLengkap());
                System.out.println("Role: " + user.getRole().getNamaRole());
                System.out.println("Tipe Akun: " + user.getTipeAkun());
            } else {
                System.out.println("Data tidak ditemukan!");
            }
        } catch (SQLException e) {
            System.err.println("Gagal mengakses database: " + e.getMessage());
        }
    }
}