package dao;

import config.DatabaseConnection;
import model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Akses data unit fisik inventaris. */
public class DetailInventarisDAO {
    private static final String SELECT_UNIT = """
            SELECT di.id_unit, di.kode_inventaris, di.nama_unit, di.gambar,
                   bi.id_barang, bi.nama, bi.tahun_masuk, bi.jumlah,
                   kb.id_kondisi, kb.jenis_kondisi,
                   sb.id_status_barang, sb.status_barang
            FROM detail_inventaris di
            JOIN barang_inventaris bi ON di.id_barang = bi.id_barang
            JOIN kondisi_barang kb ON di.id_kondisi = kb.id_kondisi
            JOIN status_barang sb ON di.id_status_barang = sb.id_status_barang
            """;

    public List<DetailInventaris> getAll() throws SQLException {
        return query(SELECT_UNIT, ps -> { });
    }

    public DetailInventaris getById(int idUnit) throws SQLException {
        List<DetailInventaris> hasil = query(SELECT_UNIT + " WHERE di.id_unit = ?", ps -> ps.setInt(1, idUnit));
        return hasil.isEmpty() ? null : hasil.get(0);
    }

    public List<DetailInventaris> getByIdBarang(int idBarang) throws SQLException {
        return query(SELECT_UNIT + " WHERE di.id_barang = ? ORDER BY di.kode_inventaris", ps -> ps.setInt(1, idBarang));
    }

    public int countByStatus(String status) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM detail_inventaris di
                JOIN status_barang sb ON di.id_status_barang = sb.id_status_barang
                JOIN kondisi_barang kb ON di.id_kondisi = kb.id_kondisi
                WHERE LOWER(sb.status_barang) = LOWER(?)
                  AND (? <> 'Tersedia' OR LOWER(kb.jenis_kondisi) = 'baik')
                """;
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, status);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    /** Read and lock a unit in the caller's transaction. */
    public String[] getStatusKondisiForUpdate(Connection c, int idUnit) throws SQLException {
        String sql = """
                SELECT sb.status_barang, kb.jenis_kondisi
                FROM detail_inventaris di
                JOIN status_barang sb ON di.id_status_barang=sb.id_status_barang
                JOIN kondisi_barang kb ON di.id_kondisi=kb.id_kondisi
                WHERE di.id_unit=? FOR UPDATE
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idUnit);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new String[]{rs.getString(1), rs.getString(2)} : null;
            }
        }
    }

    public boolean updateStatus(Connection c, int idUnit, String statusTujuan) throws SQLException {
        String sql = """
                UPDATE detail_inventaris
                SET id_status_barang=(SELECT id_status_barang FROM status_barang WHERE LOWER(status_barang)=LOWER(?))
                WHERE id_unit=?
                  AND id_status_barang=(SELECT id_status_barang FROM status_barang WHERE LOWER(status_barang)='tersedia')
                  AND id_kondisi=(SELECT id_kondisi FROM kondisi_barang WHERE LOWER(jenis_kondisi)='baik')
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, statusTujuan); ps.setInt(2, idUnit);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean ubahStatus(Connection c, int idUnit, String statusAsal, String statusTujuan) throws SQLException {
        String sql = """
                UPDATE detail_inventaris
                SET id_status_barang=(SELECT id_status_barang FROM status_barang WHERE LOWER(status_barang)=LOWER(?))
                WHERE id_unit=? AND id_status_barang=(SELECT id_status_barang FROM status_barang WHERE LOWER(status_barang)=LOWER(?))
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, statusTujuan); ps.setInt(2, idUnit); ps.setString(3, statusAsal);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean catatKondisiKembali(Connection c, int idUnit, int idKondisi) throws SQLException {
        String sql = """
                UPDATE detail_inventaris di
                JOIN kondisi_barang kb ON kb.id_kondisi=?
                SET di.id_kondisi=?,
                    di.id_status_barang=(SELECT sb.id_status_barang FROM status_barang sb
                        WHERE LOWER(sb.status_barang)=CASE WHEN LOWER(kb.jenis_kondisi)='baik' THEN 'tersedia' ELSE 'tidak tersedia' END)
                WHERE di.id_unit=?
                  AND di.id_status_barang=(SELECT id_status_barang FROM status_barang WHERE LOWER(status_barang)='dipinjam')
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idKondisi); ps.setInt(2, idKondisi); ps.setInt(3, idUnit);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean insert(DetailInventaris unit) throws SQLException {
        String sql = "INSERT INTO detail_inventaris (kode_inventaris, nama_unit, gambar, id_barang, id_kondisi, id_status_barang) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, unit.getKodeInventaris()); ps.setString(2, unit.getNamaUnit()); ps.setBytes(3, unit.getGambar());
            ps.setInt(4, unit.getBarang().getIdBarang()); ps.setInt(5, unit.getKondisi().getIdKondisi()); ps.setInt(6, unit.getStatusBarang().getIdStatusBarang());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean update(DetailInventaris unit) throws SQLException {
        String sql = "UPDATE detail_inventaris SET kode_inventaris=?, nama_unit=?, gambar=?, id_barang=?, id_kondisi=?, id_status_barang=? WHERE id_unit=?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, unit.getKodeInventaris()); ps.setString(2, unit.getNamaUnit()); ps.setBytes(3, unit.getGambar());
            ps.setInt(4, unit.getBarang().getIdBarang()); ps.setInt(5, unit.getKondisi().getIdKondisi()); ps.setInt(6, unit.getStatusBarang().getIdStatusBarang()); ps.setInt(7, unit.getIdUnit());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int idUnit) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM detail_inventaris WHERE id_unit=?")) {
            ps.setInt(1, idUnit); return ps.executeUpdate() > 0;
        }
    }

    private List<DetailInventaris> query(String sql, Binder binder) throws SQLException {
        List<DetailInventaris> units = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BarangInventaris b = new BarangInventaris(rs.getInt("id_barang"), rs.getString("nama"), rs.getInt("tahun_masuk"), rs.getInt("jumlah"));
                    KondisiBarang k = new KondisiBarang(rs.getInt("id_kondisi"), rs.getString("jenis_kondisi"));
                    StatusBarang s = new StatusBarang(rs.getInt("id_status_barang"), rs.getString("status_barang"));
                    units.add(new DetailInventaris(rs.getInt("id_unit"), rs.getString("kode_inventaris"), rs.getString("nama_unit"), rs.getBytes("gambar"), b, k, s));
                }
            }
        }
        return units;
    }

    @FunctionalInterface private interface Binder { void bind(PreparedStatement ps) throws SQLException; }
}
