package dao;

import config.DatabaseConnection;
import model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// DAO pencatatan pengembalian dan pembacaan daftar pinjaman aktif
public class PengembalianDAO {
    // Satu baris per unit pada peminjaman berstatus "Dipinjam"
    private static final String DAFTAR_AKTIF = """
            SELECT pm.id_peminjaman,pm.id_pengajuan,pm.id_admin,pm.tanggal_pinjam,pm.tanggal_kembali,
                   pm.id_status_peminjaman,sp.nama_status AS status_peminjaman,
                   m.nim,m.nama_lengkap,pp.alasan_pengajuan,pp.tanggal_pengajuan,
                   pp.tanggal_rencana_pinjam,pp.tanggal_rencana_kembali,pp.id_status_pengajuan,
                   dp.id_detail_pengajuan,di.id_unit,di.kode_inventaris,di.gambar,
                   COALESCE(NULLIF(di.nama_unit,''),bi.nama) AS nama_unit,
                   bi.id_barang,bi.nama AS nama_barang,bi.tahun_masuk,bi.jumlah,
                   kb.id_kondisi,kb.jenis_kondisi,sb.id_status_barang,sb.status_barang
            FROM peminjaman_barang pm
            JOIN status_peminjaman sp ON sp.id_status_peminjaman=pm.id_status_peminjaman
            JOIN pengajuan_peminjaman pp ON pp.id_pengajuan=pm.id_pengajuan
            JOIN users m ON m.nim=pp.id_mahasiswa
            JOIN detail_pengajuan dp ON dp.id_pengajuan=pp.id_pengajuan
            JOIN detail_inventaris di ON di.id_unit=dp.id_unit
            JOIN barang_inventaris bi ON bi.id_barang=di.id_barang
            JOIN kondisi_barang kb ON kb.id_kondisi=di.id_kondisi
            JOIN status_barang sb ON sb.id_status_barang=di.id_status_barang
            WHERE LOWER(sp.nama_status)='dipinjam'
            """;

    public List<Peminjaman> getPeminjamanAktif() throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(
                DAFTAR_AKTIF + " ORDER BY pm.tanggal_kembali,pm.id_peminjaman,di.id_unit")) {
            try (ResultSet rs = ps.executeQuery()) { return kelompokkan(rs); }
        }
    }

    // Ambil satu peminjaman aktif dan kunci barisnya untuk proses pengembalian
    public Peminjaman getPeminjamanAktif(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(DAFTAR_AKTIF + " AND pm.id_peminjaman=? ORDER BY di.id_unit FOR UPDATE")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                List<Peminjaman> hasil = kelompokkan(rs);
                return hasil.isEmpty() ? null : hasil.get(0);
            }
        }
    }

    // Gabungkan baris per unit menjadi satu objek Peminjaman
    private static List<Peminjaman> kelompokkan(ResultSet rs) throws SQLException {
        Map<Integer, Peminjaman> map = new LinkedHashMap<>();
        while (rs.next()) {
            int id = rs.getInt("id_peminjaman");
            Peminjaman pinjaman = map.get(id);
            if (pinjaman == null) {
                Mahasiswa mahasiswa = new Mahasiswa(rs.getString("nim"), rs.getString("nama_lengkap"));
                // Peminjaman hanya ada jika pengajuan sudah disetujui
                StatusPengajuan statusPengajuan = new StatusPengajuan(rs.getInt("id_status_pengajuan"), "Disetujui");
                PengajuanPeminjaman pengajuan = new PengajuanPeminjaman(rs.getInt("id_pengajuan"), mahasiswa,
                        rs.getString("alasan_pengajuan"), tanggal(rs.getDate("tanggal_pengajuan")),
                        tanggal(rs.getDate("tanggal_rencana_pinjam")), tanggal(rs.getDate("tanggal_rencana_kembali")),
                        statusPengajuan, null);
                Admin admin = new Admin(0, rs.getString("id_admin"), "", null, null, null, null);
                StatusPeminjaman status = new StatusPeminjaman(rs.getInt("id_status_peminjaman"), rs.getString("status_peminjaman"));
                pinjaman = new Peminjaman(id, pengajuan, admin, tanggal(rs.getDate("tanggal_pinjam")),
                        tanggal(rs.getDate("tanggal_kembali")), status);
                map.put(id, pinjaman);
            }
            int unitId = rs.getInt("id_unit");
            DetailInventaris unit = new DetailInventaris(unitId, rs.getString("kode_inventaris"),
                    rs.getString("nama_unit"), rs.getBytes("gambar"),
                    new BarangInventaris(rs.getInt("id_barang"), rs.getString("nama_barang"), rs.getInt("tahun_masuk"), rs.getInt("jumlah")),
                    new KondisiBarang(rs.getInt("id_kondisi"), rs.getString("jenis_kondisi")),
                    new StatusBarang(rs.getInt("id_status_barang"), rs.getString("status_barang")));
            pinjaman.getPengajuan().tambahDetail(new DetailPengajuan(rs.getInt("id_detail_pengajuan"),
                    rs.getInt("id_pengajuan"), unit));
        }
        return new ArrayList<>(map.values());
    }

    private static java.time.LocalDate tanggal(Date d) { return d == null ? null : d.toLocalDate(); }

    // Cek peminjaman masih berstatus "Dipinjam" (dikunci)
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

    // Tandai peminjaman selesai, hanya jika masih "Dipinjam"
    public boolean setSelesai(Connection c, int idPeminjaman) throws SQLException {
        String sql = "UPDATE peminjaman_barang SET id_status_peminjaman=(SELECT id_status_peminjaman FROM status_peminjaman WHERE LOWER(nama_status)='selesai') WHERE id_peminjaman=? AND id_status_peminjaman=(SELECT id_status_peminjaman FROM status_peminjaman WHERE LOWER(nama_status)='dipinjam')";
        try (PreparedStatement ps = c.prepareStatement(sql)) { ps.setInt(1, idPeminjaman); return ps.executeUpdate() == 1; }
    }
}
