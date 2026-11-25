package dao;

import config.DatabaseConnection;
import model.DetailInventaris;
import model.DetailPengajuan;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// DAO relasi pengajuan dengan unit yang diminta
public class DetailPengajuanDAO {
    public List<DetailPengajuan> getAll() throws SQLException {
        return getByPengajuanId(null);
    }

    // idPengajuan null berarti ambil semua data
    public List<DetailPengajuan> getByPengajuanId(Integer idPengajuan) throws SQLException {
        String sql = "SELECT id_detail_pengajuan, id_pengajuan, id_unit FROM detail_pengajuan" +
                (idPengajuan == null ? "" : " WHERE id_pengajuan=?") + " ORDER BY id_detail_pengajuan";
        List<DetailPengajuan> hasil = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (idPengajuan != null) ps.setInt(1, idPengajuan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) hasil.add(new DetailPengajuan(rs.getInt("id_detail_pengajuan"),
                        rs.getInt("id_pengajuan"), new DetailInventaris(rs.getInt("id_unit"))));
            }
        }
        return hasil;
    }

    public boolean insert(Connection c, DetailPengajuan detail) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO detail_pengajuan (id_pengajuan, id_unit) VALUES (?, ?)")) {
            ps.setInt(1, detail.getIdPengajuan());
            ps.setInt(2, detail.getUnit().getIdUnit());
            return ps.executeUpdate() == 1;
        }
    }

    public List<Integer> getUnitIds(Connection c, int idPengajuan) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id_unit FROM detail_pengajuan WHERE id_pengajuan=? ORDER BY id_unit")) {
            ps.setInt(1, idPengajuan);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) ids.add(rs.getInt(1)); }
        }
        return ids;
    }

    public boolean delete(int idDetailPengajuan) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM detail_pengajuan WHERE id_detail_pengajuan=?")) {
            ps.setInt(1, idDetailPengajuan);
            return ps.executeUpdate() == 1;
        }
    }
}