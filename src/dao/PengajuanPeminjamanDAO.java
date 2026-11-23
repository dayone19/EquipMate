package dao;

import config.DatabaseConnection;
import model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** DAO pengajuan peminjaman mahasiswa. SQL errors are propagated to the service. */
public class PengajuanPeminjamanDAO {
    private static final String SELECT = """
            SELECT pp.id_pengajuan, u.id AS id_user, u.nim, u.nama_lengkap,
                   pp.alasan_pengajuan, pp.tanggal_pengajuan,
                   pp.tanggal_rencana_pinjam, pp.tanggal_rencana_kembali,
                   pp.alasan_penolakan, sp.id_status_pengajuan, sp.nama_status
            FROM pengajuan_peminjaman pp
            JOIN users u ON pp.id_mahasiswa = u.nim
            JOIN status_pengajuan sp ON pp.id_status_pengajuan = sp.id_status_pengajuan
            """;

    public List<PengajuanPeminjaman> getAll() throws SQLException {
        List<PengajuanPeminjaman> hasil = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(SELECT + " ORDER BY pp.tanggal_pengajuan DESC, pp.id_pengajuan DESC"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) hasil.add(map(rs));
        }
        return hasil;
    }

    public PengajuanPeminjaman getById(int idPengajuan) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(SELECT + " WHERE pp.id_pengajuan=?")) {
            ps.setInt(1, idPengajuan);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    public int insert(Connection c, PengajuanPeminjaman p) throws SQLException {
        String sql = "INSERT INTO pengajuan_peminjaman (id_mahasiswa, alasan_pengajuan, tanggal_pengajuan, tanggal_rencana_pinjam, tanggal_rencana_kembali, id_status_pengajuan) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getMahasiswa().getNim());
            ps.setString(2, p.getAlasanPengajuan());
            ps.setDate(3, Date.valueOf(p.getTanggalPengajuan()));
            ps.setDate(4, Date.valueOf(p.getTanggalRencanaPinjam()));
            ps.setDate(5, Date.valueOf(p.getTanggalRencanaKembali()));
            ps.setInt(6, p.getStatus().getIdStatusPengajuan());
            if (ps.executeUpdate() != 1) throw new SQLException("Pengajuan tidak berhasil disimpan.");
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("ID pengajuan tidak berhasil dibuat.");
                int id = keys.getInt(1);
                p.setIdPengajuan(id);
                return id;
            }
        }
    }

    public int getStatusId(Connection c, String namaStatus) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id_status_pengajuan FROM status_pengajuan WHERE LOWER(nama_status)=LOWER(?)")) {
            ps.setString(1, namaStatus);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Status pengajuan '" + namaStatus + "' tidak ditemukan.");
                return rs.getInt(1);
            }
        }
    }

    public PengajuanPeminjaman getForUpdate(Connection c, int id) throws SQLException {
        String sql = SELECT + " WHERE pp.id_pengajuan=? FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    public boolean updateKeputusan(Connection c, int idPengajuan, String statusBaru, String alasanPenolakan) throws SQLException {
        String sql = "UPDATE pengajuan_peminjaman SET id_status_pengajuan=?, alasan_penolakan=? WHERE id_pengajuan=? AND id_status_pengajuan=?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, getStatusId(c, statusBaru));
            ps.setString(2, alasanPenolakan);
            ps.setInt(3, idPengajuan);
            ps.setInt(4, getStatusId(c, "Menunggu"));
            return ps.executeUpdate() == 1;
        }
    }

    public List<PengajuanPeminjaman> getByMahasiswa(String nim) throws SQLException {
        List<PengajuanPeminjaman> hasil = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(SELECT + " WHERE u.nim=? ORDER BY pp.tanggal_pengajuan DESC")) {
            ps.setString(1, nim);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) hasil.add(map(rs)); }
        }
        return hasil;
    }

    private static PengajuanPeminjaman map(ResultSet rs) throws SQLException {
        Mahasiswa m = new Mahasiswa(rs.getString("nim"), rs.getString("nama_lengkap"));
        StatusPengajuan status = new StatusPengajuan(rs.getInt("id_status_pengajuan"), rs.getString("nama_status"));
        Date pengajuan = rs.getDate("tanggal_pengajuan");
        Date pinjam = rs.getDate("tanggal_rencana_pinjam");
        Date kembali = rs.getDate("tanggal_rencana_kembali");
        return new PengajuanPeminjaman(rs.getInt("id_pengajuan"), m, rs.getString("alasan_pengajuan"),
                pengajuan == null ? null : pengajuan.toLocalDate(), pinjam == null ? null : pinjam.toLocalDate(),
                kembali == null ? null : kembali.toLocalDate(), status, rs.getString("alasan_penolakan"));
    }
}
