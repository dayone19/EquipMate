package dao;

import config.DatabaseConnection;
import model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** DAO pencatatan pengembalian dan daftar peminjaman yang masih berlangsung. */
public class PengembalianDAO {
    public List<Peminjaman> getPeminjamanAktif() throws SQLException {
        String sql = """
                SELECT pm.id_peminjaman, pm.id_pengajuan, pm.id_admin, pm.tanggal_pinjam, pm.tanggal_kembali,
                       pm.id_status_peminjaman, sp.nama_status, um.id AS id_user, um.nim, um.nama_lengkap,
                       pp.alasan_pengajuan, pp.tanggal_pengajuan, pp.tanggal_rencana_pinjam,
                       pp.tanggal_rencana_kembali, pp.id_status_pengajuan
                FROM peminjaman_barang pm
                JOIN status_peminjaman sp ON pm.id_status_peminjaman=sp.id_status_peminjaman
                JOIN pengajuan_peminjaman pp ON pm.id_pengajuan=pp.id_pengajuan
                JOIN users um ON pp.id_mahasiswa=um.nim
                WHERE LOWER(sp.nama_status)='dipinjam'
                ORDER BY pm.tanggal_kembali, pm.id_peminjaman
                """;
        List<Peminjaman> hasil = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Mahasiswa m = new Mahasiswa(rs.getString("nim"), rs.getString("nama_lengkap"));
                StatusPengajuan sp = new StatusPengajuan(rs.getInt("id_status_pengajuan"), "Disetujui");
                PengajuanPeminjaman p = new PengajuanPeminjaman(rs.getInt("id_pengajuan"), m, rs.getString("alasan_pengajuan"),
                        rs.getDate("tanggal_pengajuan").toLocalDate(), rs.getDate("tanggal_rencana_pinjam").toLocalDate(),
                        rs.getDate("tanggal_rencana_kembali").toLocalDate(), sp, null);
                Admin admin = new Admin(0, rs.getString("id_admin"), "", null, null, null, null);
                StatusPeminjaman status = new StatusPeminjaman(rs.getInt("id_status_peminjaman"), rs.getString("nama_status"));
                hasil.add(new Peminjaman(rs.getInt("id_peminjaman"), p, admin, rs.getDate("tanggal_pinjam").toLocalDate(),
                        rs.getDate("tanggal_kembali").toLocalDate(), status));
            }
        }
        return hasil;
    }

    public boolean exists(Connection c, int idPeminjaman) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM peminjaman_barang pm JOIN status_peminjaman sp ON pm.id_status_peminjaman=sp.id_status_peminjaman WHERE pm.id_peminjaman=? AND LOWER(sp.nama_status)='dipinjam' FOR UPDATE")) {
            ps.setInt(1, idPeminjaman);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public int insert(Connection c, Pengembalian p) throws SQLException {
        String sql = "INSERT INTO pengembalian_barang (id_peminjaman, id_admin, id_mahasiswa, tanggal_dikembalikan) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getPeminjaman().getIdPeminjaman()); ps.setString(2, p.getAdmin().getNim());
            ps.setString(3, p.getMahasiswa().getNim()); ps.setDate(4, Date.valueOf(p.getTanggalDikembalikan()));
            if (ps.executeUpdate() != 1) throw new SQLException("Data pengembalian gagal dibuat.");
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("ID pengembalian gagal dibuat.");
                return keys.getInt(1);
            }
        }
    }

    public boolean setSelesai(Connection c, int idPeminjaman) throws SQLException {
        String sql = "UPDATE peminjaman_barang SET id_status_peminjaman=(SELECT id_status_peminjaman FROM status_peminjaman WHERE LOWER(nama_status)='selesai') WHERE id_peminjaman=? AND id_status_peminjaman=(SELECT id_status_peminjaman FROM status_peminjaman WHERE LOWER(nama_status)='dipinjam')";
        try (PreparedStatement ps = c.prepareStatement(sql)) { ps.setInt(1, idPeminjaman); return ps.executeUpdate() == 1; }
    }
}
