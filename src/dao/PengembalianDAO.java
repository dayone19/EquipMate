
package dao;

import config.DatabaseConnection;
import model.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;

import java.util.List;
import java.util.ArrayList;

public class PengembalianDAO {
//    Melihat seluruh pengembalian barang
    public List<Pengembalian> getAll() {
        List<Pengembalian> pengembalianList = new ArrayList<>();

        String sql = """
                SELECT
                    pb.id_pengembalian,
                    pm.id_peminjaman,
                    ua.nim AS id_admin,
                    um.nim AS id_mahasiswa,
                    pb.tanggal_dikembalikan
                FROM pengembalian_barang pb
                JOIN peminjaman_barang pm
                    ON pb.id_peminjaman = pm.id_peminjaman
                JOIN users ua
                    ON pb.id_admin = ua.nim
                JOIN users um
                    ON pb.id_mahasiswa = um.nim
                """;
        UserDAO userDAO = new UserDAO();

        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery();
        ) {
            while (rs.next()) {
                Peminjaman pinjam = new Peminjaman(
                        rs.getInt("id_peminjaman")
                );

                Admin admin = (Admin) userDAO.getByNim(
                        rs.getString("id_admin")
                );

                Mahasiswa mahasiswa = (Mahasiswa) userDAO.getByNim(
                        rs.getString("id_mahasiswa")
                );

                Pengembalian barang = new Pengembalian(
                        rs.getInt("id_pengembalian"),
                        pinjam,
                        admin,
                        mahasiswa,
                        rs.getDate("tanggal_dikembalikan").toLocalDate()
                );

                pengembalianList.add(barang);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return pengembalianList;
    }

//    Mencari berdasarkan id_pengembalian
    public Pengembalian getById(int idPengembalian) {
        Pengembalian pengembalian = null;

        String sql = """
                SELECT
                    pb.id_pengembalian,
                    pm.id_peminjaman,
                    ua.nim AS id_admin,
                    um.nim AS id_mahasiswa,
                    pb.tanggal_dikembalikan
                FROM pengembalian_barang pb
                JOIN peminjaman_barang pm
                    ON pb.id_peminjaman = pm.id_peminjaman
                JOIN users ua
                    ON pb.id_admin = ua.nim
                JOIN users um
                    ON pb.id_mahasiswa = um.nim
                WHERE pb.id_pengembalian = ?
                """;

        UserDAO userDAO = new UserDAO();

        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
        ) {
            ps.setInt(1, idPengembalian);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Peminjaman pinjam = new Peminjaman(
                            rs.getInt("id_peminjaman")
                    );

                    Admin admin = (Admin) userDAO.getByNim(
                            rs.getString("id_admin")
                    );

                    Mahasiswa mahasiswa = (Mahasiswa) userDAO.getByNim(
                            rs.getString("id_mahasiswa")
                    );

                    pengembalian = new Pengembalian(
                            rs.getInt("id_pengembalian"),
                            pinjam,
                            admin,
                            mahasiswa,
                            rs.getDate("tanggal_dikembalikan").toLocalDate()
                    );
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return pengembalian;
    }

//    Insert admin mencatat pengembalian dari mahasiswa
    public boolean insert(Pengembalian pengembalian) {
        String sql = """
                INSERT INTO pengembalian_barang (
                    id_peminjaman,
                    id_admin,
                    id_mahasiswa,
                    tanggal_dikembalikan
                )
                VALUES (?, ?, ?, ?)
                """;

        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
        ) {
            ps.setInt(1, pengembalian.getPeminjaman().getIdPeminjaman());
            ps.setString(2, pengembalian.getAdmin().getNim());
            ps.setString(3, pengembalian.getMahasiswa().getNim());
            ps.setDate(4, Date.valueOf(pengembalian.getTanggalDikembalikan()));

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

//    Admin mengubah data pengembalian
    public boolean update(Pengembalian pengembalian) {
        String sql = """
                UPDATE pengembalian_barang
                SET
                    id_peminjaman = ?,
                    id_admin = ?,
                    id_mahasiswa = ?,
                    tanggal_dikembalikan = ?
                WHERE id_pengembalian = ?
                """;

        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
        ) {
            ps.setInt(1, pengembalian.getPeminjaman().getIdPeminjaman());
            ps.setString(2, pengembalian.getAdmin().getNim());
            ps.setString(3, pengembalian.getMahasiswa().getNim());
            ps.setDate(4, Date.valueOf(pengembalian.getTanggalDikembalikan()));
            ps.setInt(5, pengembalian.getIdPengembalian());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

//    Admin menghapus data pengembalian
    public boolean delete(Pengembalian pengembalian) {
        String sql = """
                DELETE FROM pengembalian_barang
                WHERE id_pengembalian = ?
                """;

        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
        ) {
            ps.setInt(1, pengembalian.getIdPengembalian());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
