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

public class DetailPengajuanDAO {
//    lihat semua pengajuan
    public List<DetailPengajuan> getAll() {
        List<DetailPengajuan> detailPengajuan = new ArrayList<>();

        String sql = """
                    SELECT
                        dp.id_detail_pengajuan,
                        dp.id_pengajuan,
                        di.id_unit
                    FROM detail_pengajuan dp
                    JOIN detail_inventaris di
                        ON dp.id_unit = di.id_unit
                    """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery();
        ) {
            while (rs.next()) {
                DetailInventaris unit = new DetailInventaris(
                        rs.getInt("id_unit")
                );

                DetailPengajuan detail = new DetailPengajuan(
                        rs.getInt("id_detail_pengajuan"),
                        rs.getInt("id_pengajuan"),
                        unit
                );

                detailPengajuan.add(detail);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return detailPengajuan;
    }

    //    lihat detail dari id pengajuan
    public List<DetailPengajuan> getByPengajuanId(int idPengajuan) {
        List<DetailPengajuan> detailPengajuan = new ArrayList<>();

        String sql = """
                SELECT
                    dp.id_detail_pengajuan,
                    dp.id_pengajuan,
                    dp.id_unit
                FROM detail_pengajuan dp
                WHERE dp.id_pengajuan = ?
                """;

        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
        ) {
            ps.setInt(1, idPengajuan);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetailInventaris unit = new DetailInventaris(
                            rs.getInt("id_unit")
                    );

                    DetailPengajuan detail = new DetailPengajuan(
                            rs.getInt("id_detail_pengajuan"),
                            rs.getInt("id_pengajuan"),
                            unit
                    );

                    detailPengajuan.add(detail);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return detailPengajuan;
    }

// insert (ter-insert waktu mahasiswa udah pengajuan)
    public boolean insert(DetailPengajuan detail) {
        String sql = """
                INSERT INTO detail_pengajuan (id_pengajuan, id_unit)
                VALUES (?, ?)
                """;

        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
        ) {
            ps.setInt(1, detail.getIdPengajuan());
            ps.setInt(2, detail.getUnit().getIdUnit());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

//  admin  delete detail pengajuan
    public boolean delete(DetailPengajuan detail) {
        String sql = """
                DELETE FORM detail_pengajuan
                WHERE id_detail_pengajuan = ?
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ) {
            ps.setInt(1, detail.getIdDetailPengajuan());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

}
