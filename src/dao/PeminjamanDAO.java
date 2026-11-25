package dao;

import model.Admin;
import model.Peminjaman;

import java.sql.*;

// DAO pembuatan catatan peminjaman saat admin menyetujui pengajuan
public class PeminjamanDAO {
    // Mengembalikan id peminjaman yang baru dibuat
    public int insert(Connection c, Peminjaman p) throws SQLException {
        String sql = "INSERT INTO peminjaman_barang (id_pengajuan, id_admin, tanggal_pinjam, tanggal_kembali, id_status_peminjaman) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getPengajuan().getIdPengajuan());
            ps.setString(2, p.getAdmin().getNim());
            ps.setDate(3, Date.valueOf(p.getTanggalPinjam()));
            ps.setDate(4, Date.valueOf(p.getTanggalKembali()));
            ps.setInt(5, p.getStatus().getIdStatusPeminjaman());
            if (ps.executeUpdate() != 1) throw new SQLException("Data peminjaman tidak berhasil dibuat.");
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("ID peminjaman tidak berhasil dibuat.");
                return keys.getInt(1);
            }
        }
    }

    public int getStatusId(Connection c, String status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id_status_peminjaman FROM status_peminjaman WHERE LOWER(nama_status)=LOWER(?)")) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Status peminjaman '" + status + "' tidak ditemukan.");
                return rs.getInt(1);
            }
        }
    }
}
