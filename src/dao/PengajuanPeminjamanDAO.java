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

public class PengajuanPeminjamanDAO {
    //    mampilkan semua pengajuan
    public List<PengajuanPeminjaman> getAll() {
        List<PengajuanPeminjaman> pengajuanPeminjamen = new ArrayList<>();

        String sql = """
                SELECT
                    pp.id_pengajuan,
                    u.nim,
                    u.nama_lengkap,
                    pp.tanggal_pengajuan,
                    pp.tanggal_rencana_pinjam,
                    pp.tanggal_rencana_kembali,
                    sp.id_status_pengajuan,
                    sp.nama_status,
                    pp.alasan_pengajuan
                FROM pengajuan_peminjaman pp
                JOIN users u 
                    ON pp.id_mahasiswa = u.id
                JOIN status_pengajuan sp
                    ON pp.id_status_pengajuan = sp.id_status_pengajuan
                """;
        try(
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery();
        ) {
            while (rs.next()) {
                Mahasiswa mahasiswa = new Mahasiswa(
                        rs.getString("nim"),
                        rs.getString("nama_lengkap")
                );

                StatusPengajuan statusPengajuan = new StatusPengajuan(
                        rs.getInt("id_status_pengajuan"),
                        rs.getString("nama_status")
                );

                PengajuanPeminjaman pp = new PengajuanPeminjaman(
                        rs.getInt("id_pengajuan"),
                        mahasiswa,
                        rs.getString("alasan_pengajuan"),
                        rs.getDate("tanggal_pengajuan").toLocalDate(),
                        rs.getDate("tanggal_rencana_pinjam").toLocalDate(),
                        rs.getDate("tanggal_rencana_kembali").toLocalDate(),
                        statusPengajuan,
                        null
                );

                pengajuanPeminjamen.add(pp);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return pengajuanPeminjamen;
    }

    //    ngambil berdasarkan id pengajuan
    public PengajuanPeminjaman getById(int idPengajuan) {
        PengajuanPeminjaman pengajuan = null;
        String sql = """
                SELECT
                    pp.id_pengajuan,
                    u.nim,
                    u.nama_lengkap,
                    pp.tanggal_pengajuan,
                    pp.tanggal_rencana_pinjam,
                    pp.tanggal_rencana_kembali,
                    sp.id_status_pengajuan,
                    sp.nama_status,
                    pp.alasan_pengajuan
                FROM pengajuan_peminjaman pp
                JOIN users u 
                    ON pp.id_mahasiswa = u.id
                JOIN status_pengajuan sp
                    ON pp.id_status_pengajuan = sp.id_status_pengajuan
                WHERE pp.id_pengajuan = ?
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
        ) {
            ps.setInt(1, idPengajuan);

            try (ResultSet rs = ps.executeQuery()){
                if (rs.next()) {
                    Mahasiswa mahasiswa = new Mahasiswa(
                            rs.getString("nim"),
                            rs.getString("nama_lengkap")
                    );

                    StatusPengajuan statusPengajuan = new StatusPengajuan(
                            rs.getInt("id_status_pengajuan"),
                            rs.getString("nama_status")
                    );

                    pengajuan = new PengajuanPeminjaman(
                            rs.getInt("id_pengajuan"),
                            mahasiswa,
                            rs.getString("alasan_pengajuan"),
                            rs.getDate("tanggal_pengajuan").toLocalDate(),
                            rs.getDate("tanggal_rencana_pinjam").toLocalDate(),
                            rs.getDate("tanggal_rencana_kembali").toLocalDate(),
                            statusPengajuan,
                            null
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return pengajuan;
    }

    // mahasiswa tambah pengajuan
    public boolean insert(PengajuanPeminjaman pengajuan)  {
        String sql = """
                INSERT INTO pengajuan_peminjaman
                (id_mahasiswa, tanggal_pengajuan, tanggal_rencana_pinjam, tanggal_rencana_kembali, id_status_pengajuan, alasan_penolakan)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
        ) {
            ps.setInt(1, pengajuan.getMahasiswa().getId());
            ps.setDate(2, Date.valueOf(pengajuan.getTanggalPengajuan()));
            ps.setDate(3, Date.valueOf(pengajuan.getTanggalRencanaPinjam()));
            ps.setDate(4, Date.valueOf(pengajuan.getTanggalRencanaKembali()));
            ps.setInt(5, pengajuan.getStatus().getIdStatusPengajuan());
            ps.setString(6, pengajuan.getAlasanPenolakan());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    //    mahasiswa dan admin edit
    public boolean update(PengajuanPeminjaman pengajuan) {
        String sql = """
                UPDATE pengajuan_peminjaman
                SET
                    tanggal_rencana_pinjam = ?,
                    tanggal_rencana_kembali = ?,
                    id_status_pengajuan = ?,
                    alasan_penolakan = ?
                WHERE id_pengajuan = ?
                """;
        try(
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
        ) {

            ps.setDate(3, Date.valueOf(pengajuan.getTanggalRencanaPinjam()));
            ps.setDate(4, Date.valueOf(pengajuan.getTanggalRencanaKembali()));
            ps.setInt(5, pengajuan.getStatus().getIdStatusPengajuan());
            ps.setString(6, pengajuan.getAlasanPenolakan());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    //    admin dan mahasiswa bisa hapus pengajuan
    public boolean delete(PengajuanPeminjaman pengajuan) {
        String sql = """
                DELETE FROM pengajuan_peminjaman
                WHERE id_pengajuan = ?
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
        ) {
            ps.setInt(1, pengajuan.getIdPengajuan());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}

