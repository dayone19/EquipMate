package dao;

import config.DatabaseConnection;
import model.*;

import javax.xml.crypto.Data;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.List;
import java.util.ArrayList;

public class DetailInventarisDAO {
//    milih semua detail inventaris
    public List<DetailInventaris> getAll() {
        List<DetailInventaris> daftarUnit = new ArrayList<>();

        String sql = """
                SELECT 
                    di.*,
                    bi.nama,
                    bi.tahun_masuk,
                    bi.jumlah,
                    kb.jenis_kondisi,
                    sb.status_barang
                FROM detail_inventaris di
                JOIN barang_inventaris bi
                    ON di.id_barang = bi.id_barang
                JOIN kondisi_barang kb
                    ON di.id_kondisi = kb.id_kondisi
                JOIN status_barang sb 
                    ON di.id_status_barang = sb.id_status_barang
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery();
        )
        {
            while (rs.next()) {
                BarangInventaris barang = new BarangInventaris(
                        rs.getInt("id_barang"),
                        rs.getString("nama"),
                        rs.getInt("tahun_masuk"),
                        rs.getInt("jumlah")
                );

                KondisiBarang kondisi = new KondisiBarang(
                        rs.getInt("id_kondisi"),
                        rs.getString("jenis_kondisi")
                );

                StatusBarang status = new StatusBarang(
                        rs.getInt("id_status_barang"),
                        rs.getString("status_barang")
                );

                DetailInventaris unit = new DetailInventaris(
                        rs.getInt("id_unit"),
                        rs.getString("kode_inventaris"),
                        barang,
                        kondisi,
                        status
                );

                daftarUnit.add(unit);
            }
        }catch (SQLException e) {
            e.printStackTrace();
        }

        return daftarUnit;
    }

//    pilih detail inventaris dari id_unit
    public DetailInventaris getById(int idUnit) {
        DetailInventaris unit = null;

        String sql = """
                SELECT 
                    di.*,
                    bi.nama,
                    bi.tahun_masuk,
                    bi.jumlah,
                    kb.jenis_kondisi,
                    sb.status_barang
                FROM detail_inventaris di
                JOIN barang_inventaris bi
                    ON di.id_barang = bi.id_barang
                JOIN kondisi_barang kb
                    ON di.id_kondisi = kb.id_kondisi
                JOIN status_barang sb 
                    ON di.id_status_barang = sb.id_status_barang
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
        )
        {
            ps.setInt(1, idUnit);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BarangInventaris barang = new BarangInventaris(
                            rs.getInt("id_barang"),
                            rs.getString("nama"),
                            rs.getInt("tahun_masuk"),
                            rs.getInt("jumlah")
                    );

                    KondisiBarang kondisi = new KondisiBarang(
                            rs.getInt("id_kondisi"),
                            rs.getString("jenis_kondisi")
                    );

                    StatusBarang status = new StatusBarang(
                            rs.getInt("id_status_barang"),
                            rs.getString("status_barang")
                    );

                    unit = new DetailInventaris(
                            rs.getInt("id_unit"),
                            rs.getString("kode_inventaris"),
                            barang,
                            kondisi,
                            status
                    );
                }
            }
        }catch (SQLException e) {
            e.printStackTrace();
        }
        return unit;
    }

//    ngambil semua detail barang dari id barang nya
    public List<DetailInventaris> getByIdBarang(int idBarang) {
        List<DetailInventaris> daftarUnit = new ArrayList<>();

        String sql = """
                SELECT 
                    di.*,
                    bi.nama,
                    bi.tahun_masuk,
                    bi.jumlah,
                    kb.jenis_kondisi,
                    sb.status_barang
                FROM detail_inventaris di
                JOIN barang_inventaris bi
                    ON di.id_barang = bi.id_barang
                JOIN kondisi_barang kb
                    ON di.id_kondisi = kb.id_kondisi
                JOIN status_barang sb 
                    ON di.id_status_barang = sb.id_status_barang
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
        )
        {
            ps.setInt(1, idBarang);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BarangInventaris barang = new BarangInventaris(
                            rs.getInt("id_barang"),
                            rs.getString("nama"),
                            rs.getInt("tahun_masuk"),
                            rs.getInt("jumlah")
                    );

                    KondisiBarang kondisi = new KondisiBarang(
                            rs.getInt("id_kondisi"),
                            rs.getString("jenis_kondisi")
                    );

                    StatusBarang status = new StatusBarang(
                            rs.getInt("id_status_barang"),
                            rs.getString("status_barang")
                    );

                    DetailInventaris unit = new DetailInventaris(
                            rs.getInt("id_unit"),
                            rs.getString("kode_inventaris"),
                            barang,
                            kondisi,
                            status
                    );

                    daftarUnit.add(unit);
                }
            }
        }catch (SQLException e) {
            e.printStackTrace();
        }
        return daftarUnit;
    }

//    admin tambah detail barang, jadi ini di case id barang nya sama, tapi kode inventaris nya yg ditambah
    public boolean insert(DetailInventaris unit) {
        String sql = """
                INSERT INTO detail_inventaris
                (kode_inventaris, id_barang, id_kondisi, id_status_barang)
                VALUES (?, ?, ?, ?)
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ) {
            ps.setString(1, unit.getKodeInventaris());
            ps.setInt(2, unit.getBarang().getIdBarang());
            ps.setInt(3, unit.getKondisi().getIdKondisi());
            ps.setInt(4, unit.getStatusBarang().getIdStatusBarang());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

//  admin update detail barang
    public boolean update(DetailInventaris unit) {
        String sql = """
                UPDATE detail_inventaris
                SET kode_inventaris = ?,
                    id_barang = ?,
                    id_status_barang = ?
                WHERE id_unit = ?
                """;

        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
                ) {
            ps.setString(1, unit.getKodeInventaris());
            ps.setInt(2, unit.getBarang().getIdBarang());
            ps.setInt(3, unit.getKondisi().getIdKondisi());
            ps.setInt(4, unit.getStatusBarang().getIdStatusBarang());
            ps.setInt(5, unit.getIdUnit());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

//    untuk admin delete detail_inventaris
    public boolean delete(DetailInventaris unit) {
        String sql = """
                DELETE FROM detail_inventaris
                WHERE id_unit = ?
                """;
        try (
                Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ) {
            ps.setInt(1, unit.getIdUnit());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

}
