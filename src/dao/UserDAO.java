package dao;

import config.DatabaseConnection;
import model.*;//pakai semua model

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserDAO {
    //    ambil data user: null jika NIM tidak ada, SQLException jika database bermasalah
    public User getByNim(String nim) throws SQLException {
        String sql = """
               SELECT
                    u.id,
                    u.nim,
                    u.nama_lengkap,
                    u.kelas,
                    u.tahun_masuk,
                    u.kata_sandi,
                    r.id_role,
                    r.nama_role,
                    j.id_jabatan,
                    j.nama_jabatan,
                    s.id_status,
                    s.nama_status
               FROM users u
               JOIN role r
                    ON u.id_role = r.id_role
               JOIN jabatan j
                    ON u.id_jabatan = j.id_jabatan
               JOIN status s
                    ON u.id_status = s.id_status
               WHERE u.nim = ?
                """;

        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, nim);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Role role = new Role(
                            rs.getInt("id_role"),
                            rs.getString("nama_role")
                    );
                    Jabatan jabatan = new Jabatan(
                            rs.getInt("id_jabatan"),
                            rs.getString("nama_jabatan")
                    );
                    Status status = new Status(
                            rs.getInt("id_status"),
                            rs.getString("nama_status")
                    );

                    String namaRole = rs.getString("nama_role");

                    int id = rs.getInt("id");
                    String nimUser = rs.getString("nim");
                    String namaLengkap = rs.getString("nama_lengkap");
                    String kataSandi = rs.getString("kata_sandi");

                    User user;

                    if (namaRole.equalsIgnoreCase("Admin")) {
                        user = new Admin(
                                id,
                                nimUser,
                                namaLengkap,
                                kataSandi,
                                role,
                                jabatan,
                                status
                        );
                    } else {
                        user = new Mahasiswa(
                                id,
                                nimUser,
                                namaLengkap,
                                kataSandi,
                                role,
                                jabatan,
                                status,
                                rs.getString("kelas"),
                                rs.getInt("tahun_masuk")
                        );
                    }
                    return user;
                }
            }
        }
        return null; // NIM tidak ditemukan
    }
}