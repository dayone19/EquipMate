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

public class DetailPengembalianDAO {
//    admin liat semua detail pengembalian
    public List<DetailPengembalian> getAll() {
        List<DetailPengembalian> detailPengembalian = new ArrayList<>();

        String sql = """
                SELECT
                    dp.id_detail_pengembalian,
                    p.id_pengembalian,
                    di.id_unit,
                    k.id_kondisi,
                    k.jenis_kondisi
                FROM detail_pengembalian dp
                JOIN pengembalian_barang p 
                    ON db.id_pengembalian = p.id_pengembalian
                JOIN detail_inventaris di
                    ON dp.id_unit = di.id_unit
                JOIN kondisi_barang k 
                    ON dp.id_kondisi = k.id_kondisi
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

                KondisiBarang kondisi = new KondisiBarang(
                        rs.getInt("id_kondisi"),
                        rs.getString("jenis_kondisi")
                );

                DetailPengembalian detail = new DetailPengembalian(
                        rs.getInt("id_detail_pengembalian"),
                        rs.getInt("id_pengembalian"),
                        unit,
                        kondisi
                );

                detailPengembalian.add(detail);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return detailPengembalian;
    }

//    lihat berdasarkan id
    public Pengembalian getById(int idDetailPengembalian) {
        Pengembalian detailPengembalian = null;

        String sql = """
                SELECT
                    dp.id_detail_pengembalian,
                    p.id_pengembalian,
                    di.id_unit,
                    k.id_kondisi,
                    k.jenis_kondisi
                FROM detail_pengembalian dp
                JOIN pengembalian_barang p 
                    ON db.id_pengembalian = p.id_pengembalian
                JOIN detail_inventaris di
                    ON dp.id_unit = di.id_unit
                JOIN kondisi_barang k 
                    ON dp.id_kondisi = k.id_kondisi
                """;

        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
        ) {
            ps.setInt(1, idDetailPengembalian);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    DetailInventaris unit = new DetailInventaris(
                            rs.getInt("id_unit")
                    );

                    KondisiBarang kondisi = new KondisiBarang(
                            rs.getInt("id_kondisi"),
                            rs.getString("jenis_kondisi")
                    );

                    DetailPengembalian detail = new DetailPengembalian(
                            rs.getInt("id_detail_pengembalian"),
                            rs.getInt("id_pengembalian"),
                            unit,
                            kondisi
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return detailPengembalian;
    }

//    admin insert ke datail pengembalian
    public boolean insert(Pengembalian pengembalian) {
        String sql = """
                INSERT INTO detail_pengembalian (id_pengembalian, id_unit, id_kondisi)
                VALUES (?, ?, ?)
                """;

        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ) {
            for (DetailPengembalian detail : pengembalian.getDaftarDetail()) {
                ps.setInt(1, pengembalian.getIdPengembalian());
                ps.setInt(2, detail.getUnit().getIdUnit());
                ps.setInt(3, detail.getKondisi().getIdKondisi());

                ps.executeUpdate();
            }

            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

//    admin update
    public boolean update(DetailPengembalian detail) {
        String sql = """
                UPDATE detail_pengembalian
                SET id_pengembalian = ?, id_unit = ?, id_kondisi = ?
                WHERE id_detail_pengembalian = ?
                """;

        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
             ) {
            ps.setInt(1, detail.getIdPengembalian());
            ps.setInt(2, detail.getUnit().getIdUnit());
            ps.setInt(3, detail.getKondisi().getIdKondisi());
            ps.setInt(4, detail.getIdDetailPengembalian());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

//    admin delete
    public boolean delete(DetailPengembalian detail) {
        String sql = """
                DELETE FROM detail_pengembalian
                WHERE id_detail_pengembalian = ?
                """;

        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
            ) {
            ps.setInt(1, detail.getIdDetailPengembalian());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
