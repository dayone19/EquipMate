package dao;

import config.DatabaseConnection;
import model.KondisiBarang;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** DAO kondisi unit yang direkam saat pengembalian. */
public class DetailPengembalianDAO {
    public List<Integer> getKondisiId() throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT id_kondisi FROM kondisi_barang ORDER BY id_kondisi"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) ids.add(rs.getInt(1));
        }
        return ids;
    }

    public List<KondisiBarang> getKondisiSemua() throws SQLException {
        List<KondisiBarang> hasil = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT id_kondisi, jenis_kondisi FROM kondisi_barang ORDER BY id_kondisi"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) hasil.add(new KondisiBarang(rs.getInt(1), rs.getString(2)));
        }
        return hasil;
    }

    public KondisiBarang getKondisi(Connection c, int idKondisi) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id_kondisi, jenis_kondisi FROM kondisi_barang WHERE id_kondisi=?")) {
            ps.setInt(1, idKondisi);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new KondisiBarang(rs.getInt(1), rs.getString(2)) : null;
            }
        }
    }

    public boolean insert(Connection c, int idPengembalian, int idUnit, int idKondisi) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO detail_pengembalian (id_pengembalian, id_unit, id_kondisi) VALUES (?, ?, ?)")) {
            ps.setInt(1, idPengembalian); ps.setInt(2, idUnit); ps.setInt(3, idKondisi);
            return ps.executeUpdate() == 1;
        }
    }
}
