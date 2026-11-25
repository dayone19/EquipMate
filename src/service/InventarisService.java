package service;

import config.DatabaseConnection;
import dao.BarangInventarisDAO;
import dao.DetailInventarisDAO;
import model.Admin;
import model.BarangInventaris;
import model.DetailInventaris;
import model.KondisiBarang;
import model.StatusBarang;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class InventarisService {
    private final BarangInventarisDAO barangDAO;
    private final DetailInventarisDAO unitDAO;

    public InventarisService() { this(new BarangInventarisDAO(), new DetailInventarisDAO()); }

    public InventarisService(BarangInventarisDAO barangDAO, DetailInventarisDAO unitDAO) {
        this.barangDAO = Objects.requireNonNull(barangDAO);
        this.unitDAO = Objects.requireNonNull(unitDAO);
    }

    public List<BarangInventaris> getDaftarBarang() { return akses(barangDAO::getAll); }
    public BarangInventaris getBarang(int idBarang) { return akses(() -> barangDAO.getById(idBarang)); }
    public List<DetailInventaris> getDaftarUnit() { return akses(unitDAO::getAll); }
    public List<DetailInventaris> getDaftarUnit(int idBarang) { return akses(() -> unitDAO.getByIdBarang(idBarang)); }
    public int hitungTersedia() { return akses(() -> unitDAO.countByStatus("Tersedia")); }
    public int hitungDipinjam() { return akses(() -> unitDAO.countByStatus("Dipinjam")); }
    public int hitungMenunggu() { return akses(() -> unitDAO.countByStatus("Diajukan")); }

    /**
     * Data peminjam untuk unit yang sedang Dipinjam atau Diajukan.
     * Key: kode inventaris. Value: {nama lengkap, kelas, estimasi pengembalian}.
     */
    public Map<String, String[]> getPeminjamAktif() {
        final String sql =
                "SELECT di.kode_inventaris, u.nama_lengkap, u.kelas, " +
                        "COALESCE(pb.tanggal_kembali, pp.tanggal_rencana_kembali) AS estimasi " +
                        "FROM detail_inventaris di " +
                        "JOIN detail_pengajuan dp ON dp.id_unit = di.id_unit " +
                        "JOIN pengajuan_peminjaman pp ON pp.id_pengajuan = dp.id_pengajuan " +
                        "LEFT JOIN peminjaman_barang pb ON pb.id_pengajuan = pp.id_pengajuan " +
                        "JOIN users u ON u.nim = pp.id_mahasiswa " +
                        "WHERE (di.id_status_barang = 3 AND pp.id_status_pengajuan = 1) " +
                        "   OR (di.id_status_barang = 2 AND pb.id_status_peminjaman = 1) " +
                        "ORDER BY pp.id_pengajuan";
        return akses(() -> {
            Map<String, String[]> map = new HashMap<>();
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy");
            try (Connection c = DatabaseConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    java.sql.Date d = rs.getDate("estimasi");
                    map.put(rs.getString("kode_inventaris"), new String[]{
                            rs.getString("nama_lengkap"),
                            rs.getString("kelas"),
                            d == null ? "-" : d.toLocalDate().format(fmt)});
                }
            }
            return map;
        });
    }

    public void tambahUnit(Admin admin, String namaBarang, String namaUnit, String kode, String tahun, String namaKondisi, byte[] gambarMentah) {
        OtorisasiAdmin.pastikanAdminAktif(admin);
        String nama = ValidasiInventaris.namaBarang(namaBarang);
        String unitNama = ValidasiInventaris.namaUnit(namaUnit);
        String kodeBersih = ValidasiInventaris.kode(kode);
        int tahunMasuk = ValidasiInventaris.tahun(tahun);
        wajibKondisi(namaKondisi);
        byte[] gambar = PengolahGambarInventaris.normalisasi(gambarMentah);
        dalamTransaksi(c -> {
            KondisiBarang kondisi = unitDAO.getKondisiByName(c, namaKondisi.trim());
            if (kondisi == null) throw new IllegalArgumentException("Kondisi barang tidak ditemukan.");
            int idBarang = barangDAO.cariAtauBuat(c, nama, tahunMasuk);
            int idStatus = unitDAO.getStatusId(c, statusAwal(kondisi));
            DetailInventaris unit = new DetailInventaris(kodeBersih, unitNama, gambar,
                    new BarangInventaris(idBarang, nama, tahunMasuk, 0), kondisi, new StatusBarang(idStatus, statusAwal(kondisi)));
            if (!unitDAO.insert(c, unit)) throw new SQLException("Unit inventaris gagal ditambahkan.");
            sinkronkan(c, idBarang);
            return null;
        });
    }

    public void ubahUnit(Admin admin, int idUnit, String namaBarang, String namaUnit, String kode, String tahun, String namaKondisi, byte[] gambarMentahBaru) {
        OtorisasiAdmin.pastikanAdminAktif(admin);
        if (idUnit <= 0) throw new IllegalArgumentException("Unit inventaris tidak valid.");
        String nama = ValidasiInventaris.namaBarang(namaBarang);
        String unitNama = ValidasiInventaris.namaUnit(namaUnit);
        String kodeBersih = ValidasiInventaris.kode(kode);
        int tahunMasuk = ValidasiInventaris.tahun(tahun);
        wajibKondisi(namaKondisi);
        byte[] gambar = PengolahGambarInventaris.normalisasi(gambarMentahBaru);
        dalamTransaksi(c -> {
            DetailInventaris lama = unitDAO.getById(c, idUnit, true);
            if (lama == null) throw new IllegalArgumentException("Unit inventaris tidak ditemukan.");
            tolakJikaDipinjamAtauDiajukan(c, lama);
            KondisiBarang kondisi = unitDAO.getKondisiByName(c, namaKondisi.trim());
            if (kondisi == null) throw new IllegalArgumentException("Kondisi barang tidak ditemukan.");
            int idBarangLama = lama.getBarang().getIdBarang();
            int idBarangBaru = barangDAO.cariAtauBuat(c, nama, tahunMasuk);
            String statusNama = statusAwal(kondisi);
            int idStatus = unitDAO.getStatusId(c, statusNama);
            // Mengedit unit nonaktif dengan kondisi Baik memulihkannya menjadi Tersedia.
            DetailInventaris baru = new DetailInventaris(idUnit, kodeBersih, unitNama, gambar,
                    new BarangInventaris(idBarangBaru, nama, tahunMasuk, 0), kondisi, new StatusBarang(idStatus, statusNama));
            if (!unitDAO.update(c, baru)) throw new SQLException("Perubahan unit inventaris gagal disimpan.");
            if (idBarangLama != idBarangBaru) sinkronkan(c, idBarangLama);
            sinkronkan(c, idBarangBaru);
            return null;
        });
    }

    public void nonaktifkanUnit(Admin admin, int idUnit) {
        OtorisasiAdmin.pastikanAdminAktif(admin);
        if (idUnit <= 0) throw new IllegalArgumentException("Unit inventaris tidak valid.");
        dalamTransaksi(c -> {
            DetailInventaris unit = unitDAO.getById(c, idUnit, true);
            if (unit == null) throw new IllegalArgumentException("Unit inventaris tidak ditemukan.");
            tolakJikaDipinjamAtauDiajukan(c, unit);
            if (!unitDAO.nonaktifkan(c, idUnit)) throw new IllegalArgumentException("Unit hanya dapat dinonaktifkan jika berstatus Tersedia atau Tidak tersedia.");
            sinkronkan(c, unit.getBarang().getIdBarang());
            return null;
        });
    }

    private static void wajibKondisi(String nama) {
        if (nama == null || nama.trim().isEmpty()) throw new IllegalArgumentException("Pilih kondisi unit.");
    }

    private static String statusAwal(KondisiBarang kondisi) {
        return "Baik".equalsIgnoreCase(kondisi.getJenisKondisi()) ? "Tersedia" : "Tidak tersedia";
    }

    private void tolakJikaDipinjamAtauDiajukan(Connection c, DetailInventaris unit) throws SQLException {
        String status = unit.getStatusBarang().getStatusBarang();
        if ("Dipinjam".equalsIgnoreCase(status)) throw new IllegalArgumentException("Unit sedang dipinjam.");
        if ("Diajukan".equalsIgnoreCase(status)) throw new IllegalArgumentException("Unit sedang diajukan.");
        String penggunaanAktif = unitDAO.getPenggunaanAktifForUpdate(c, unit.getIdUnit());
        if ("Dipinjam".equalsIgnoreCase(penggunaanAktif)) throw new IllegalArgumentException("Unit sedang dipinjam.");
        if ("Diajukan".equalsIgnoreCase(penggunaanAktif)) throw new IllegalArgumentException("Unit sedang diajukan.");
    }

    private void sinkronkan(Connection c, int idBarang) throws SQLException {
        if (!barangDAO.sinkronkanJumlah(c, idBarang)) throw new SQLException("Jumlah unit barang gagal disinkronkan.");
    }

    private static <T> T akses(SqlSupplier<T> supplier) {
        try { return supplier.get(); }
        catch (SQLException e) { throw new IllegalStateException("Gagal mengakses data inventaris.", e); }
    }

    private static <T> T dalamTransaksi(Operasi<T> operasi) {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try { T hasil = operasi.jalankan(c); c.commit(); return hasil; }
            catch (SQLIntegrityConstraintViolationException e) {
                try { c.rollback(); } catch (SQLException rollbackError) { e.addSuppressed(rollbackError); }
                if (e.getErrorCode() == 1062) throw new IllegalArgumentException("Kode unik sudah dipakai.", e);
                throw new IllegalStateException("Gagal menyimpan data inventaris.", e);
            } catch (IllegalArgumentException e) {
                try { c.rollback(); } catch (SQLException rollbackError) { e.addSuppressed(rollbackError); }
                throw e;
            } catch (Exception e) {
                try { c.rollback(); } catch (SQLException rollbackError) { e.addSuppressed(rollbackError); }
                throw new IllegalStateException("Gagal menyimpan data inventaris.", e);
            }
        } catch (SQLException e) { throw new IllegalStateException("Gagal mengakses database inventaris.", e); }
    }

    @FunctionalInterface private interface SqlSupplier<T> { T get() throws SQLException; }
    @FunctionalInterface private interface Operasi<T> { T jalankan(Connection c) throws Exception; }
}