package dao;

import config.DatabaseConnection;
import model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// DAO unit fisik inventaris
public class DetailInventarisDAO {
    // Tandai unit yang sedang diajukan (menunggu) atau dipinjam
    private static final String JOIN_PENGGUNAAN_AKTIF = """
            LEFT JOIN (
                SELECT dp.id_unit,
                       MAX(CASE WHEN LOWER(sp.nama_status)='dipinjam' THEN 1 ELSE 0 END) AS ada_peminjaman,
                       MAX(CASE WHEN LOWER(sap.nama_status)='menunggu' THEN 1 ELSE 0 END) AS ada_pengajuan
                FROM detail_pengajuan dp
                JOIN pengajuan_peminjaman pp ON pp.id_pengajuan=dp.id_pengajuan
                JOIN status_pengajuan sap ON sap.id_status_pengajuan=pp.id_status_pengajuan
                LEFT JOIN peminjaman_barang pb ON pb.id_pengajuan=pp.id_pengajuan
                LEFT JOIN status_peminjaman sp ON sp.id_status_peminjaman=pb.id_status_peminjaman
                WHERE LOWER(sap.nama_status)='menunggu' OR LOWER(sp.nama_status)='dipinjam'
                GROUP BY dp.id_unit
            ) penggunaan ON penggunaan.id_unit=di.id_unit
            """;

    // Status efektif: dipinjam > diajukan > status tersimpan di unit
    private static final String SELECT_UNIT = """
            SELECT di.id_unit, di.kode_inventaris, di.nama_unit, di.gambar,
                   bi.id_barang, bi.nama, bi.tahun_masuk, bi.jumlah,
                   kb.id_kondisi, kb.jenis_kondisi,
                   status_efektif.id_status_barang, status_efektif.status_barang
            FROM detail_inventaris di
            JOIN barang_inventaris bi ON di.id_barang = bi.id_barang
            JOIN kondisi_barang kb ON di.id_kondisi = kb.id_kondisi
            """ + JOIN_PENGGUNAAN_AKTIF + """
            JOIN status_barang status_efektif ON status_efektif.id_status_barang=CASE
                WHEN COALESCE(penggunaan.ada_peminjaman,0)=1 THEN
                    (SELECT id_status_barang FROM status_barang WHERE LOWER(status_barang)='dipinjam')
                WHEN COALESCE(penggunaan.ada_pengajuan,0)=1 THEN
                    (SELECT id_status_barang FROM status_barang WHERE LOWER(status_barang)='diajukan')
                ELSE di.id_status_barang
            END
            """;

    public List<DetailInventaris> getAll() throws SQLException {
        return query(SELECT_UNIT, ps -> { });
    }

    public DetailInventaris getById(int idUnit) throws SQLException {
        List<DetailInventaris> hasil = query(SELECT_UNIT + " WHERE di.id_unit = ?", ps -> ps.setInt(1, idUnit));
        return hasil.isEmpty() ? null : hasil.get(0);
    }

    public DetailInventaris getById(Connection c, int idUnit, boolean forUpdate) throws SQLException {
        String sql = SELECT_UNIT + " WHERE di.id_unit=?" + (forUpdate ? " FOR UPDATE" : "");
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idUnit);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    public KondisiBarang getKondisiById(Connection c, int idKondisi) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id_kondisi,jenis_kondisi FROM kondisi_barang WHERE id_kondisi=?")) {
            ps.setInt(1, idKondisi);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? new KondisiBarang(rs.getInt(1), rs.getString(2)) : null; }
        }
    }

    public KondisiBarang getKondisiByName(Connection c, String nama) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id_kondisi,jenis_kondisi FROM kondisi_barang WHERE LOWER(jenis_kondisi)=LOWER(?)")) {
            ps.setString(1, nama);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? new KondisiBarang(rs.getInt(1), rs.getString(2)) : null; }
        }
    }

    public int getStatusId(Connection c, String namaStatus) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id_status_barang FROM status_barang WHERE LOWER(status_barang)=LOWER(?)")) {
            ps.setString(1, namaStatus);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Status unit tidak ditemukan.");
                return rs.getInt(1);
            }
        }
    }

    public List<DetailInventaris> getByIdBarang(int idBarang) throws SQLException {
        return query(SELECT_UNIT + " WHERE di.id_barang = ? ORDER BY di.kode_inventaris", ps -> ps.setInt(1, idBarang));
    }

    // "Tersedia" hanya dihitung untuk unit berkondisi baik
    public int countByStatus(String status) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM detail_inventaris di
                JOIN status_barang sb ON di.id_status_barang=sb.id_status_barang
                JOIN kondisi_barang kb ON di.id_kondisi=kb.id_kondisi
                """ + JOIN_PENGGUNAAN_AKTIF + """
                WHERE LOWER(CASE
                    WHEN COALESCE(penggunaan.ada_peminjaman,0)=1 THEN 'Dipinjam'
                    WHEN COALESCE(penggunaan.ada_pengajuan,0)=1 THEN 'Diajukan'
                    ELSE sb.status_barang
                END)=LOWER(?)
                  AND (? <> 'Tersedia' OR LOWER(kb.jenis_kondisi)='baik')
                """;
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, status);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    // Baca dan kunci unit dalam transaksi pemanggil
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

    // Cek apakah unit sedang dipinjam/diajukan; "Dipinjam" diprioritaskan
    public String getPenggunaanAktifForUpdate(Connection c, int idUnit) throws SQLException {
        String sql = """
                SELECT CASE WHEN LOWER(sp.nama_status)='dipinjam' THEN 'Dipinjam' ELSE 'Diajukan' END
                FROM detail_pengajuan dp
                JOIN pengajuan_peminjaman pp ON pp.id_pengajuan=dp.id_pengajuan
                JOIN status_pengajuan sap ON sap.id_status_pengajuan=pp.id_status_pengajuan
                LEFT JOIN peminjaman_barang pb ON pb.id_pengajuan=pp.id_pengajuan
                LEFT JOIN status_peminjaman sp ON sp.id_status_peminjaman=pb.id_status_peminjaman
                WHERE dp.id_unit=?
                  AND (LOWER(sap.nama_status)='menunggu' OR LOWER(sp.nama_status)='dipinjam')
                ORDER BY CASE WHEN LOWER(sp.nama_status)='dipinjam' THEN 0 ELSE 1 END
                LIMIT 1 FOR UPDATE
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idUnit);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getString(1) : null; }
        }
    }

    // Ubah status hanya jika unit masih tersedia dan berkondisi baik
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

    // Ubah status hanya jika status saat ini sama dengan statusAsal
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

    // Saat dikembalikan: kondisi baik jadi "Tersedia", selain itu "Tidak tersedia"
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

    public boolean insert(Connection c, DetailInventaris unit) throws SQLException {
        String sql = "INSERT INTO detail_inventaris (kode_inventaris, nama_unit, gambar, id_barang, id_kondisi, id_status_barang) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, unit.getKodeInventaris()); ps.setString(2, unit.getNamaUnit());
            if (unit.getGambar() == null) ps.setNull(3, Types.BLOB); else ps.setBytes(3, unit.getGambar());
            ps.setInt(4, unit.getBarang().getIdBarang()); ps.setInt(5, unit.getKondisi().getIdKondisi()); ps.setInt(6, unit.getStatusBarang().getIdStatusBarang());
            return ps.executeUpdate() > 0;
        }
    }

    // Gambar lama dipertahankan jika gambar baru null
    public boolean update(Connection c, DetailInventaris unit) throws SQLException {
        String sql = "UPDATE detail_inventaris SET kode_inventaris=?, nama_unit=?, gambar=COALESCE(?, gambar), id_barang=?, id_kondisi=?, id_status_barang=? WHERE id_unit=?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, unit.getKodeInventaris()); ps.setString(2, unit.getNamaUnit()); ps.setBytes(3, unit.getGambar());
            ps.setInt(4, unit.getBarang().getIdBarang()); ps.setInt(5, unit.getKondisi().getIdKondisi()); ps.setInt(6, unit.getStatusBarang().getIdStatusBarang()); ps.setInt(7, unit.getIdUnit());
            return ps.executeUpdate() > 0;
        }
    }

    // Soft delete: status jadi "Dihapus", hanya untuk unit tersedia/tidak tersedia
    public boolean nonaktifkan(Connection c, int idUnit) throws SQLException {
        String sql = "UPDATE detail_inventaris SET id_status_barang=(SELECT id_status_barang FROM status_barang WHERE LOWER(status_barang)='dihapus') WHERE id_unit=? AND id_status_barang IN (SELECT id_status_barang FROM status_barang WHERE LOWER(status_barang) IN ('tersedia','tidak tersedia'))";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idUnit);
            return ps.executeUpdate() == 1;
        }
    }

    private List<DetailInventaris> query(String sql, Binder binder) throws SQLException {
        List<DetailInventaris> units = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    units.add(map(rs));
                }
            }
        }
        return units;
    }

    private static DetailInventaris map(ResultSet rs) throws SQLException {
        BarangInventaris b = new BarangInventaris(rs.getInt("id_barang"), rs.getString("nama"), rs.getInt("tahun_masuk"), rs.getInt("jumlah"));
        KondisiBarang k = new KondisiBarang(rs.getInt("id_kondisi"), rs.getString("jenis_kondisi"));
        StatusBarang s = new StatusBarang(rs.getInt("id_status_barang"), rs.getString("status_barang"));
        return new DetailInventaris(rs.getInt("id_unit"), rs.getString("kode_inventaris"), rs.getString("nama_unit"), rs.getBytes("gambar"), b, k, s);
    }

    @FunctionalInterface private interface Binder { void bind(PreparedStatement ps) throws SQLException; }
}