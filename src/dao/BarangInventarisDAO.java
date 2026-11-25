package dao;

import config.DatabaseConnection;
import model.BarangInventaris;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// DAO barang inventaris (induk dari unit fisik)
public class BarangInventarisDAO {
    public List<BarangInventaris> getAll() throws SQLException {
        String sql = "SELECT id_barang,nama,tahun_masuk,jumlah FROM barang_inventaris ORDER BY nama,tahun_masuk";
        List<BarangInventaris> hasil = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) hasil.add(map(rs));
        }
        return hasil;
    }

    public BarangInventaris getById(int id) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT id_barang,nama,tahun_masuk,jumlah FROM barang_inventaris WHERE id_barang=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    // Jumlah selalu mulai dari 0, lalu disinkronkan dari jumlah unit
    public boolean insert(Connection c, BarangInventaris barang) throws SQLException {
        String sql = "INSERT INTO barang_inventaris (nama,tahun_masuk,jumlah) VALUES (?,?,0)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, barang.getNama());
            ps.setInt(2, barang.getTahunMasuk());
            return ps.executeUpdate() == 1;
        }
    }

    public boolean update(Connection c, BarangInventaris barang) throws SQLException {
        String sql = "UPDATE barang_inventaris SET nama=?,tahun_masuk=? WHERE id_barang=?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, barang.getNama());
            ps.setInt(2, barang.getTahunMasuk());
            ps.setInt(3, barang.getIdBarang());
            return ps.executeUpdate() == 1;
        }
    }

    // Cari barang berdasarkan nama dan tahun (dikunci), buat baru jika belum ada
    public int cariAtauBuat(Connection c, String nama, int tahun) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id_barang FROM barang_inventaris WHERE nama=? AND tahun_masuk=? FOR UPDATE")) {
            ps.setString(1, nama); ps.setInt(2, tahun);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return rs.getInt(1); }
        }
        // ON DUPLICATE KEY mencegah duplikat jika ada insert bersamaan
        String sql = "INSERT INTO barang_inventaris (nama,tahun_masuk,jumlah) VALUES (?,?,0) ON DUPLICATE KEY UPDATE id_barang=LAST_INSERT_ID(id_barang)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nama); ps.setInt(2, tahun);
            if (ps.executeUpdate() != 1) throw new SQLException("Barang inventaris gagal dibuat.");
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("ID barang gagal dibuat.");
                return keys.getInt(1);
            }
        }
    }

    // Hitung ulang jumlah barang dari banyaknya unit di detail_inventaris
    public boolean sinkronkanJumlah(Connection c, int idBarang) throws SQLException {
        String sql = "UPDATE barang_inventaris SET jumlah=(SELECT COUNT(*) FROM detail_inventaris WHERE id_barang=?) WHERE id_barang=?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idBarang); ps.setInt(2, idBarang);
            return ps.executeUpdate() == 1;
        }
    }

    private static BarangInventaris map(ResultSet rs) throws SQLException {
        return new BarangInventaris(rs.getInt("id_barang"), rs.getString("nama"), rs.getInt("tahun_masuk"), rs.getInt("jumlah"));
    }
}