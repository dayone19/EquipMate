package dao;

//config db biar tersambung ke db
import config.DatabaseConnection;
import model.*; //pakai semua model

//repesentasi query di java sql
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.List;
import java.util.ArrayList;

public class BarangInventarisDAO {
//    ngambil semua data invetnaris
    public List<BarangInventaris> getAll() {
        List<BarangInventaris> daftarBarang = new ArrayList<>();

        String sql = """
                SELECT * FROM barang_inventaris
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery();
                )
        {
            while (rs.next()) {
                BarangInventaris barang = new BarangInventaris(
                    rs.getInt("id_barang"),
                    rs.getString("nama"),
                    rs.getInt("tahun_masuk"),
                    rs.getInt("jumlah")
                );
                daftarBarang.add(barang);
            }
        }catch (SQLException e) {
            e.printStackTrace();
        }
        return daftarBarang;
    }

// ngambil 1 barang berdasarkan id
// ini dipakai kalau user klik barang yg mau dipinjam,
// lalu masuk ke halaman sesuai id barang nya
    public BarangInventaris getById(int idBarang) {
        BarangInventaris barang = null;

        String sql = """
                SELECT * FROM barang_inventaris
                WHERE id_barang = ?
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
                ) {
            ps.setInt(1, idBarang);//input id dari user yg mau dicari

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    barang = new BarangInventaris(
                            rs.getInt("id_barang"),
                            rs.getString("nama"),
                            rs.getInt("tahun_masuk"),
                            rs.getInt("jumlah")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return barang;
    }

//    untuk admin mau nambah barang
//    pakai boolean untuk tau proses penyimpanan berhasil apa ga
    public boolean insert(BarangInventaris barang) {
        String sql = """
                INSERT INTO barang_inventaris (nama, tahun_masuk, jumlah)
                VALUES (?, ?, ?)
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ) {
            ps.setString(1, barang.getNama());
            ps.setInt(2, barang.getTahunMasuk());
            ps.setInt(3, barang.getJumlah());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

//    untuk admin update barang
//    pakai boolen juga biar tau prose update nya berhasil atau ga
    public boolean update(BarangInventaris barang) {
        String sql = """
                UPDATE barang_inventaris
                SET nama = ?, tahun_masuk = ?, jumlah = ?
                WHERE id_barang = ?
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
                ) {
            ps.setString(1, barang.getNama());
            ps.setInt(2, barang.getTahunMasuk());
            ps.setInt(3, barang.getJumlah());
            ps.setInt(4, barang.getIdBarang());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

//    untuk admin hapus barang
    public boolean delete(int idBarang) {
        String sql = """
                DELETE FROM barang_inventaris
                WHERE id_barang = ?
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
                ) {
            ps.setInt(1, idBarang);

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
