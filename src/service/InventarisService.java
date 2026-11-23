package service;

import dao.BarangInventarisDAO;
import dao.DetailInventarisDAO;
import model.BarangInventaris;
import model.DetailInventaris;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

public class InventarisService {
    private final BarangInventarisDAO barangDAO;
    private final DetailInventarisDAO unitDAO;

    public InventarisService() { this(new BarangInventarisDAO(), new DetailInventarisDAO()); }

    public InventarisService(BarangInventarisDAO barangDAO, DetailInventarisDAO unitDAO) {
        this.barangDAO = Objects.requireNonNull(barangDAO);
        this.unitDAO = Objects.requireNonNull(unitDAO);
    }

    public List<BarangInventaris> getDaftarBarang() { return akses(() -> barangDAO.getAll()); }
    public BarangInventaris getBarang(int idBarang) { return akses(() -> barangDAO.getById(idBarang)); }
    public List<DetailInventaris> getDaftarUnit() { return akses(() -> unitDAO.getAll()); }
    public List<DetailInventaris> getDaftarUnit(int idBarang) { return akses(() -> unitDAO.getByIdBarang(idBarang)); }
    public int hitungTersedia() { return akses(() -> unitDAO.countByStatus("Tersedia")); }
    public int hitungDipinjam() { return akses(() -> unitDAO.countByStatus("Dipinjam")); }
    public int hitungMenunggu() { return akses(() -> unitDAO.countByStatus("Diajukan")); }

    private static <T> T akses(SqlSupplier<T> supplier) {
        try { return supplier.get(); }
        catch (SQLException e) { throw new IllegalStateException("Gagal mengakses data inventaris", e); }
    }

    @FunctionalInterface private interface SqlSupplier<T> { T get() throws SQLException; }
}
