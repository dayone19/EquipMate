package dao;

import config.DatabaseConnection;
import model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// DAO pengajuan peminjaman mahasiswa; SQLException diteruskan ke service
public class PengajuanPeminjamanDAO {
    private static final String SELECT = """
            SELECT pp.id_pengajuan, u.nim, u.nama_lengkap,
                   pp.alasan_pengajuan, pp.tanggal_pengajuan,
                   pp.tanggal_rencana_pinjam, pp.tanggal_rencana_kembali,
                   pp.alasan_penolakan, sp.id_status_pengajuan, sp.nama_status
            FROM pengajuan_peminjaman pp
            JOIN users u ON pp.id_mahasiswa = u.nim
            JOIN status_pengajuan sp ON pp.id_status_pengajuan = sp.id_status_pengajuan
            """;

    // Ambil semua pengajuan beserta unitnya dalam satu query, lalu dikelompokkan per pengajuan
    public List<PengajuanPeminjaman> getAll() throws SQLException {
        String sql = """
                SELECT pp.id_pengajuan,u.nim,u.nama_lengkap,pp.alasan_pengajuan,pp.tanggal_pengajuan,
                       pp.tanggal_rencana_pinjam,pp.tanggal_rencana_kembali,pp.alasan_penolakan,
                       sap.id_status_pengajuan,sap.nama_status AS status_pengajuan,
                       spm.nama_status AS status_peminjaman,
                       dp.id_detail_pengajuan,di.id_unit,di.kode_inventaris,
                       COALESCE(NULLIF(di.nama_unit,''),bi.nama) AS nama_unit,di.gambar,
                       bi.id_barang,bi.nama AS nama_barang,bi.tahun_masuk,bi.jumlah,
                       kb.id_kondisi,kb.jenis_kondisi,sb.id_status_barang,sb.status_barang
                FROM pengajuan_peminjaman pp
                JOIN users u ON u.nim=pp.id_mahasiswa
                JOIN status_pengajuan sap ON sap.id_status_pengajuan=pp.id_status_pengajuan
                LEFT JOIN (
                    SELECT id_pengajuan,MAX(id_peminjaman) AS id_peminjaman
                    FROM peminjaman_barang GROUP BY id_pengajuan
                ) pm_terakhir ON pm_terakhir.id_pengajuan=pp.id_pengajuan
                LEFT JOIN peminjaman_barang pm ON pm.id_peminjaman=pm_terakhir.id_peminjaman
                LEFT JOIN status_peminjaman spm ON spm.id_status_peminjaman=pm.id_status_peminjaman
                LEFT JOIN detail_pengajuan dp ON dp.id_pengajuan=pp.id_pengajuan
                LEFT JOIN detail_inventaris di ON di.id_unit=dp.id_unit
                LEFT JOIN barang_inventaris bi ON bi.id_barang=di.id_barang
                LEFT JOIN kondisi_barang kb ON kb.id_kondisi=di.id_kondisi
                LEFT JOIN status_barang sb ON sb.id_status_barang=di.id_status_barang
                ORDER BY pp.tanggal_pengajuan DESC,pp.id_pengajuan DESC,di.id_unit
                """;
        Map<Integer, PengajuanPeminjaman> dikelompokkan = new LinkedHashMap<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id_pengajuan");
                PengajuanPeminjaman pengajuan = dikelompokkan.get(id);
                if (pengajuan == null) {
                    pengajuan = mapPengajuanDenganDetail(rs);
                    pengajuan.setStatusPeminjaman(rs.getString("status_peminjaman"));
                    dikelompokkan.put(id, pengajuan);
                }
                int idUnit = rs.getInt("id_unit");
                if (!rs.wasNull() && !sudahAdaUnit(pengajuan, idUnit)) {
                    pengajuan.tambahDetail(new model.DetailPengajuan(rs.getInt("id_detail_pengajuan"), id,
                            new model.DetailInventaris(idUnit, rs.getString("kode_inventaris"), rs.getString("nama_unit"), rs.getBytes("gambar"),
                                    new model.BarangInventaris(rs.getInt("id_barang"), rs.getString("nama_barang"), rs.getInt("tahun_masuk"), rs.getInt("jumlah")),
                                    new model.KondisiBarang(rs.getInt("id_kondisi"), rs.getString("jenis_kondisi")),
                                    new model.StatusBarang(rs.getInt("id_status_barang"), rs.getString("status_barang")))));
                }
            }
        }
        return new ArrayList<>(dikelompokkan.values());
    }

    private static PengajuanPeminjaman mapPengajuanDenganDetail(ResultSet rs) throws SQLException {
        Mahasiswa mahasiswa = new Mahasiswa(rs.getString("nim"), rs.getString("nama_lengkap"));
        StatusPengajuan status = new StatusPengajuan(rs.getInt("id_status_pengajuan"), rs.getString("status_pengajuan"));
        return new PengajuanPeminjaman(rs.getInt("id_pengajuan"), mahasiswa, rs.getString("alasan_pengajuan"),
                tanggal(rs.getDate("tanggal_pengajuan")), tanggal(rs.getDate("tanggal_rencana_pinjam")),
                tanggal(rs.getDate("tanggal_rencana_kembali")), status, rs.getString("alasan_penolakan"));
    }

    // Hindari unit ganda akibat JOIN
    private static boolean sudahAdaUnit(PengajuanPeminjaman pengajuan, int idUnit) {
        for (model.DetailPengajuan detail : pengajuan.getDaftarDetail()) {
            if (detail.getUnit().getIdUnit() == idUnit) return true;
        }
        return false;
    }

    private static java.time.LocalDate tanggal(Date tanggal) { return tanggal == null ? null : tanggal.toLocalDate(); }

    public PengajuanPeminjaman getById(int idPengajuan) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(SELECT + " WHERE pp.id_pengajuan=?")) {
            ps.setInt(1, idPengajuan);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    public int insert(Connection c, PengajuanPeminjaman p) throws SQLException {
        String sql = "INSERT INTO pengajuan_peminjaman (id_mahasiswa, alasan_pengajuan, tanggal_pengajuan, tanggal_rencana_pinjam, tanggal_rencana_kembali, id_status_pengajuan) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getMahasiswa().getNim());
            ps.setString(2, p.getAlasanPengajuan());
            ps.setDate(3, Date.valueOf(p.getTanggalPengajuan()));
            ps.setDate(4, Date.valueOf(p.getTanggalRencanaPinjam()));
            ps.setDate(5, Date.valueOf(p.getTanggalRencanaKembali()));
            ps.setInt(6, p.getStatus().getIdStatusPengajuan());
            if (ps.executeUpdate() != 1) throw new SQLException("Pengajuan tidak berhasil disimpan.");
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("ID pengajuan tidak berhasil dibuat.");
                int id = keys.getInt(1);
                p.setIdPengajuan(id);
                return id;
            }
        }
    }

    public int getStatusId(Connection c, String namaStatus) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id_status_pengajuan FROM status_pengajuan WHERE LOWER(nama_status)=LOWER(?)")) {
            ps.setString(1, namaStatus);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Status pengajuan '" + namaStatus + "' tidak ditemukan.");
                return rs.getInt(1);
            }
        }
    }

    public PengajuanPeminjaman getForUpdate(Connection c, int id) throws SQLException {
        String sql = SELECT + " WHERE pp.id_pengajuan=? FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    // Keputusan hanya berlaku jika pengajuan masih berstatus "Menunggu"
    public boolean updateKeputusan(Connection c, int idPengajuan, String statusBaru, String alasanPenolakan) throws SQLException {
        String sql = "UPDATE pengajuan_peminjaman SET id_status_pengajuan=?, alasan_penolakan=? WHERE id_pengajuan=? AND id_status_pengajuan=?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, getStatusId(c, statusBaru));
            ps.setString(2, alasanPenolakan);
            ps.setInt(3, idPengajuan);
            ps.setInt(4, getStatusId(c, "Menunggu"));
            return ps.executeUpdate() == 1;
        }
    }

    public List<PengajuanPeminjaman> getByMahasiswa(String nim) throws SQLException {
        List<PengajuanPeminjaman> hasil = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(SELECT + " WHERE u.nim=? ORDER BY pp.tanggal_pengajuan DESC")) {
            ps.setString(1, nim);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) hasil.add(map(rs)); }
        }
        return hasil;
    }

    private static PengajuanPeminjaman map(ResultSet rs) throws SQLException {
        Mahasiswa m = new Mahasiswa(rs.getString("nim"), rs.getString("nama_lengkap"));
        StatusPengajuan status = new StatusPengajuan(rs.getInt("id_status_pengajuan"), rs.getString("nama_status"));
        Date pengajuan = rs.getDate("tanggal_pengajuan");
        Date pinjam = rs.getDate("tanggal_rencana_pinjam");
        Date kembali = rs.getDate("tanggal_rencana_kembali");
        return new PengajuanPeminjaman(rs.getInt("id_pengajuan"), m, rs.getString("alasan_pengajuan"),
                pengajuan == null ? null : pengajuan.toLocalDate(), pinjam == null ? null : pinjam.toLocalDate(),
                kembali == null ? null : kembali.toLocalDate(), status, rs.getString("alasan_penolakan"));
    }
}
