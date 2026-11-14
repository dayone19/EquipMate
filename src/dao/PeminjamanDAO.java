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

public class PeminjamanDAO {
//    nampilkan semia peminjaman yg lagi berlangsung
    public List<Peminjaman> getAll() {
        List<Peminjaman> peminjamanList = new ArrayList<>();

        String sql = """
                SELECT
                    pb.id_peminjaman,
                    pb.id_pengajuan,
                    pb.id_admin,
                    pb.tanggal_pinjam,
                    pb.tanggal_kembali,
                    pb.id_status_peminjaman
                    sp.nama_status
                FROM peminjaman_barang pb
                JOIN status_peminjaman sp
                    ON pb.id_status_peminjaman = sp.id_peminjaman
                """;
        UserDAO userDAO = new UserDAO();
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery();
        ) {
            while (rs.next()) {
                PengajuanPeminjaman pengajuan = new PengajuanPeminjaman(
                        rs.getInt("id_pengajuan")
                );

                Admin admin = (Admin) userDAO.getByNim(
                        rs.getString("id_admin")
                );

                StatusPeminjaman status = new StatusPeminjaman(
                        rs.getInt("id_status_peminjaman"),
                        rs.getString("nama_status")
                );

                Peminjaman peminjaman = new Peminjaman(
                        rs.getInt("id_peminjaman"),
                        pengajuan,
                        admin,
                        rs.getDate("tanggal_pinjam").toLocalDate(),
                        rs.getDate("tanggal_kembali").toLocalDate(),
                        status
                );

                peminjamanList.add(peminjaman);
            }
        }catch (SQLException e) {
            e.printStackTrace();
        }
        return peminjamanList;
    }

//    melihat peminjaman dari id_peminjaman
    public Peminjaman getById(int idPeminjaman) {
        Peminjaman pinjam = null;

        String sql = """
                SELECT
                    pb.id_peminjaman,
                    pb.id_pengajuan,
                    pb.id_admin,
                    pb.tanggal_pinjam,
                    pb.tanggal_kembali,
                    pb.id_status_peminjaman
                    sp.nama_status
                FROM peminjaman_barang pb
                JOIN status_peminjaman sp
                    ON pb.id_status_peminjaman = sp.id_peminjaman
                """;
        UserDAO userDAO = new UserDAO();
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ) {
            ps.setInt(1, idPeminjaman);

            try (ResultSet rs = ps.executeQuery()){
                if (rs.next()) {
                    PengajuanPeminjaman pengajuan = new PengajuanPeminjaman(
                            rs.getInt("id_pengajuan")
                    );

                    Admin admin = (Admin) userDAO.getByNim(
                            rs.getString("id_admin")
                    );

                    StatusPeminjaman status = new StatusPeminjaman(
                            rs.getInt("id_status_peminjaman"),
                            rs.getString("nama_status")
                    );

                    Peminjaman peminjaman = new Peminjaman(
                            rs.getInt("id_peminjaman"),
                            pengajuan,
                            admin,
                            rs.getDate("tanggal_pinjam").toLocalDate(),
                            rs.getDate("tanggal_kembali").toLocalDate(),
                            status
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return pinjam;
    }

//    insert ke peminjaman. ini ter-insert kalau pengajuan udah disetujui
    public boolean insert(Peminjaman pinjam) {
        String sql = """
                INSERT INTO peminjaman (id_pengajuan, id_admin, tanggal_pinjam, tanggal_kembali, id_status_peminjaman)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ) {
            ps.setInt(1, pinjam.getPengajuan().getIdPengajuan());
            ps.setString(2, pinjam.getAdmin().getNim());
            ps.setDate(3, Date.valueOf(pinjam.getTanggalPinjam()));
            ps.setDate(4, Date.valueOf(pinjam.getTanggalKembali()));
            ps.setInt(5, pinjam.getStatus().getIdStatusPeminjaman());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

//    admin edit peminjaman
    public boolean update(Peminjaman pinjam) {
        String sql = """
                UPDATE peminjaman_barang
                SET
                    id_pengajuan = ?
                    id_admin = ?
                    tanggal_pinjam = ?
                    tanggal_kembali =?
                WHERE id_peminjaman = ?
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ) {
            ps.setInt(1, pinjam.getPengajuan().getIdPengajuan());
            ps.setString(2, pinjam.getAdmin().getNim());
            ps.setDate(3, Date.valueOf(pinjam.getTanggalPinjam()));
            ps.setDate(4, Date.valueOf(pinjam.getTanggalKembali()));
            ps.setInt(5, pinjam.getStatus().getIdStatusPeminjaman());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

//    admin hapus peminjaman
    public boolean delete(Peminjaman pinjam) {
        String sql = """
                DELETE peminjaman_barang
                WHERE id_peminjaman = ?
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ) {
            ps.setInt(1, pinjam.getIdPeminjaman());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
