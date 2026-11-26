package dao;

import config.DatabaseConnection;
import model.DetailRiwayat;
import model.HasilHalaman;
import model.RiwayatMahasiswa;
import model.RiwayatPeminjaman;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Query riwayat dengan satu JOIN per halaman; gambar unit tidak diambil
public class RiwayatDAO {
    private static final String PAGE_SIZE_SQL = " LIMIT ? OFFSET ? ";

    // Riwayat peminjaman untuk admin; status kosong = semua status
    // polaCari berisi pola LIKE yang sudah di-escape dengan '!'
    public HasilHalaman<RiwayatPeminjaman> getRiwayatAdmin(String status, String polaCari,
                                                           int halaman, int ukuranHalaman) throws SQLException {
        // Subquery "halaman" memilih peminjaman untuk satu halaman, lalu di-JOIN ke detailnya
        String sql = """
                SELECT halaman.total_data, pm.id_peminjaman, pp.id_pengajuan,
                       m.nim AS nim_mahasiswa, m.nama_lengkap AS nama_mahasiswa,
                       pm.tanggal_pinjam, pp.tanggal_rencana_kembali,
                       sp.nama_status AS status_peminjaman,
                       penyetuju.nama_lengkap AS nama_admin_penyetuju,
                       rb.id_pengembalian, rb.tanggal_dikembalikan,
                       penerima.nama_lengkap AS nama_admin_penerima,
                       di.id_unit, di.kode_inventaris,di.gambar,
                       COALESCE(NULLIF(di.nama_unit,''), bi.nama) AS nama_unit,
                       COALESCE(kembali.jenis_kondisi, kondisi_unit.jenis_kondisi) AS kondisi_unit
                FROM (
                    SELECT pm0.id_peminjaman, COUNT(*) OVER() AS total_data
                    FROM peminjaman_barang pm0
                    JOIN status_peminjaman sp0 ON sp0.id_status_peminjaman=pm0.id_status_peminjaman
                    JOIN pengajuan_peminjaman pp0 ON pp0.id_pengajuan=pm0.id_pengajuan
                    JOIN users m0 ON m0.nim=pp0.id_mahasiswa
                    WHERE (?='' OR LOWER(sp0.nama_status)=LOWER(?))
                      AND (?='' OR LOWER(m0.nama_lengkap) LIKE LOWER(?) ESCAPE '!'
                           OR m0.nim LIKE ? ESCAPE '!'
                           OR EXISTS (
                               SELECT 1 FROM detail_pengajuan dp0
                               JOIN detail_inventaris di0 ON di0.id_unit=dp0.id_unit
                               JOIN barang_inventaris bi0 ON bi0.id_barang=di0.id_barang
                               WHERE dp0.id_pengajuan=pp0.id_pengajuan
                                 AND (di0.kode_inventaris LIKE ? ESCAPE '!'
                                      OR di0.nama_unit LIKE ? ESCAPE '!'
                                      OR bi0.nama LIKE ? ESCAPE '!')
                           ))
                    ORDER BY pm0.tanggal_pinjam DESC, pm0.id_peminjaman DESC
                    """ + PAGE_SIZE_SQL + """
                ) halaman
                JOIN peminjaman_barang pm ON pm.id_peminjaman=halaman.id_peminjaman
                JOIN status_peminjaman sp ON sp.id_status_peminjaman=pm.id_status_peminjaman
                JOIN pengajuan_peminjaman pp ON pp.id_pengajuan=pm.id_pengajuan
                JOIN users m ON m.nim=pp.id_mahasiswa
                JOIN users penyetuju ON penyetuju.nim=pm.id_admin
                LEFT JOIN (
                    SELECT id_peminjaman, MAX(id_pengembalian) AS id_pengembalian
                    FROM pengembalian_barang
                    GROUP BY id_peminjaman
                ) pengembalian_terakhir ON pengembalian_terakhir.id_peminjaman=pm.id_peminjaman
                LEFT JOIN pengembalian_barang rb ON rb.id_pengembalian=pengembalian_terakhir.id_pengembalian
                LEFT JOIN users penerima ON penerima.nim=rb.id_admin
                JOIN detail_pengajuan dp ON dp.id_pengajuan=pp.id_pengajuan
                JOIN detail_inventaris di ON di.id_unit=dp.id_unit
                JOIN barang_inventaris bi ON bi.id_barang=di.id_barang
                JOIN kondisi_barang kondisi_unit ON kondisi_unit.id_kondisi=di.id_kondisi
                LEFT JOIN detail_pengembalian dr ON dr.id_pengembalian=rb.id_pengembalian AND dr.id_unit=di.id_unit
                LEFT JOIN kondisi_barang kembali ON kembali.id_kondisi=dr.id_kondisi
                ORDER BY pm.tanggal_pinjam DESC, pm.id_peminjaman DESC,
                         rb.id_pengembalian, di.id_unit
                """;
        Map<Integer, RiwayatPeminjaman> hasil = new LinkedHashMap<>();
        long total = 0;
        long offset = (long) (halaman - 1) * ukuranHalaman;
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, status);
            ps.setString(i++, status);
            // Penanda pencarian kosong/tidak
            ps.setString(i++, polaCari.isEmpty() ? "" : "x");
            ps.setString(i++, polaCari);
            ps.setString(i++, polaCari);
            ps.setString(i++, polaCari);
            ps.setString(i++, polaCari);
            ps.setString(i++, polaCari);
            ps.setInt(i++, ukuranHalaman);
            ps.setLong(i, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id_peminjaman");
                    total = rs.getLong("total_data");
                    RiwayatPeminjaman baris = hasil.get(id);
                    if (baris == null) {
                        LocalDate rencanaKembali = tanggal(rs.getDate("tanggal_rencana_kembali"));
                        LocalDate kembali = tanggal(rs.getDate("tanggal_dikembalikan"));
                        String namaPenerima = rs.getString("nama_admin_penerima");
                        String statusPeminjaman = rs.getString("status_peminjaman");
                        // Terlambat: belum kembali tapi lewat rencana, atau kembali setelah rencana
                        boolean terlambat = rencanaKembali != null && (kembali == null
                                ? LocalDate.now().isAfter(rencanaKembali) : kembali.isAfter(rencanaKembali));
                        baris = new RiwayatPeminjaman(id, rs.getString("nim_mahasiswa"),
                                rs.getString("nama_mahasiswa"), tanggal(rs.getDate("tanggal_pinjam")),
                                rencanaKembali, kembali, rs.getString("nama_admin_penyetuju"),
                                namaPenerima, statusPeminjaman, terlambat);
                        hasil.put(id, baris);
                    }
                    int idUnit = rs.getInt("id_unit");
                    if (!rs.wasNull() && !sudahAdaUnit(baris, idUnit)) {
                        baris.tambahUnit(new DetailRiwayat(idUnit, rs.getString("kode_inventaris"),
                                rs.getString("nama_unit"), rs.getString("kondisi_unit"), rs.getBytes("gambar")));
                    }
                }
            }
        }
        return new HasilHalaman<>(new ArrayList<>(hasil.values()), total);
    }

    // Riwayat pengajuan milik satu mahasiswa
    public HasilHalaman<RiwayatMahasiswa> getRiwayatSaya(String nim, int halaman,
                                                         int ukuranHalaman) throws SQLException {
        String sql = """
                SELECT halaman.total_data, pp.id_pengajuan,
                       COALESCE(pm.tanggal_pinjam, pp.tanggal_rencana_pinjam) AS tanggal_pinjam,
                       COALESCE(rb.tanggal_dikembalikan, pp.tanggal_rencana_kembali) AS tanggal_kembali,
                       CASE WHEN LOWER(sap.nama_status)='disetujui' THEN
                            CASE WHEN LOWER(spm.nama_status)='dipinjam' THEN 'Dipinjam'
                                 WHEN LOWER(spm.nama_status)='selesai' THEN 'Selesai'
                                 ELSE sap.nama_status END
                            ELSE sap.nama_status END AS status_tampilan,
                       pp.alasan_penolakan, di.id_unit, di.kode_inventaris,di.gambar,
                       COALESCE(NULLIF(di.nama_unit,''), bi.nama) AS nama_unit,
                       CASE WHEN LOWER(spm.nama_status)='selesai'
                            THEN COALESCE(kembali.jenis_kondisi, kondisi_unit.jenis_kondisi)
                            ELSE kondisi_unit.jenis_kondisi END AS kondisi_unit
                FROM (
                    SELECT pp0.id_pengajuan, COUNT(*) OVER() AS total_data
                    FROM pengajuan_peminjaman pp0
                    WHERE pp0.id_mahasiswa=?
                    ORDER BY pp0.tanggal_pengajuan DESC, pp0.id_pengajuan DESC
                    """ + PAGE_SIZE_SQL + """
                ) halaman
                JOIN pengajuan_peminjaman pp ON pp.id_pengajuan=halaman.id_pengajuan
                JOIN users m ON m.nim=pp.id_mahasiswa
                JOIN status_pengajuan sap ON sap.id_status_pengajuan=pp.id_status_pengajuan
                LEFT JOIN (
                    SELECT id_pengajuan, MAX(id_peminjaman) AS id_peminjaman
                    FROM peminjaman_barang
                    GROUP BY id_pengajuan
                ) peminjaman_terakhir ON peminjaman_terakhir.id_pengajuan=pp.id_pengajuan
                LEFT JOIN peminjaman_barang pm ON pm.id_peminjaman=peminjaman_terakhir.id_peminjaman
                LEFT JOIN status_peminjaman spm ON spm.id_status_peminjaman=pm.id_status_peminjaman
                LEFT JOIN (
                    SELECT id_peminjaman, MAX(id_pengembalian) AS id_pengembalian
                    FROM pengembalian_barang
                    GROUP BY id_peminjaman
                ) pengembalian_terakhir ON pengembalian_terakhir.id_peminjaman=pm.id_peminjaman
                LEFT JOIN pengembalian_barang rb ON rb.id_pengembalian=pengembalian_terakhir.id_pengembalian
                LEFT JOIN detail_pengajuan dp ON dp.id_pengajuan=pp.id_pengajuan
                LEFT JOIN detail_inventaris di ON di.id_unit=dp.id_unit
                LEFT JOIN barang_inventaris bi ON bi.id_barang=di.id_barang
                LEFT JOIN kondisi_barang kondisi_unit ON kondisi_unit.id_kondisi=di.id_kondisi
                LEFT JOIN detail_pengembalian dr ON dr.id_pengembalian=rb.id_pengembalian AND dr.id_unit=di.id_unit
                                               AND dr.id_unit=di.id_unit
                LEFT JOIN kondisi_barang kembali ON kembali.id_kondisi=dr.id_kondisi
                ORDER BY pp.tanggal_pengajuan DESC, pp.id_pengajuan DESC, di.id_unit
                """;
        Map<Integer, RiwayatMahasiswa> hasil = new LinkedHashMap<>();
        long total = 0;
        long offset = (long) (halaman - 1) * ukuranHalaman;
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nim);
            ps.setInt(2, ukuranHalaman);
            ps.setLong(3, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id_pengajuan");
                    total = rs.getLong("total_data");
                    RiwayatMahasiswa baris = hasil.get(id);
                    if (baris == null) {
                        baris = new RiwayatMahasiswa(id, tanggal(rs.getDate("tanggal_pinjam")),
                                tanggal(rs.getDate("tanggal_kembali")), rs.getString("status_tampilan"),
                                rs.getString("alasan_penolakan"));
                        hasil.put(id, baris);
                    }
                    int idUnit = rs.getInt("id_unit");
                    if (!rs.wasNull() && !sudahAdaUnit(baris, idUnit)) {
                        baris.tambahUnit(new DetailRiwayat(idUnit, rs.getString("kode_inventaris"),
                                rs.getString("nama_unit"), rs.getString("kondisi_unit"), rs.getBytes("gambar")));
                    }
                }
            }
        }
        return new HasilHalaman<>(new ArrayList<>(hasil.values()), total);
    }

    private static boolean sudahAdaUnit(RiwayatPeminjaman riwayat, int idUnit) {
        for (DetailRiwayat unit : riwayat.getUnit()) if (unit.getIdUnit() == idUnit) return true;
        return false;
    }

    private static boolean sudahAdaUnit(RiwayatMahasiswa riwayat, int idUnit) {
        for (DetailRiwayat unit : riwayat.getUnit()) if (unit.getIdUnit() == idUnit) return true;
        return false;
    }

    private static LocalDate tanggal(Date date) { return date == null ? null : date.toLocalDate(); }
}
