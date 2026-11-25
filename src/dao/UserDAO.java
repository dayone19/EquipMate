package dao;

import config.DatabaseConnection;
import model.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// DAO akun pengguna (admin dan mahasiswa)
public class UserDAO {
    private static final String SELECT_USER = """
            SELECT u.nim,u.nama_lengkap,u.kelas,u.tahun_masuk,u.kata_sandi,
                   r.id_role,r.nama_role,j.id_jabatan,j.nama_jabatan,s.id_status,s.nama_status
            FROM users u JOIN role r ON u.id_role=r.id_role
            JOIN jabatan j ON u.id_jabatan=j.id_jabatan
            JOIN status s ON u.id_status=s.id_status
            """;

    public User getByNim(String nim) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(SELECT_USER + " WHERE u.nim=?")) {
            ps.setString(1, nim);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapUser(rs) : null; }
        }
    }

    // id_role 2 = mahasiswa
    public List<Mahasiswa> getAllMahasiswa() throws SQLException {
        List<Mahasiswa> hasil = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(SELECT_USER + " WHERE r.id_role=2 ORDER BY u.nama_lengkap"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) hasil.add((Mahasiswa) mapUser(rs));
        }
        return hasil;
    }

    public List<Status> getAllStatus() throws SQLException {
        List<Status> hasil = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT id_status,nama_status FROM status ORDER BY id_status");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) hasil.add(new Status(rs.getInt(1), rs.getString(2)));
        }
        return hasil;
    }

    public boolean existsByNim(String nim) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT 1 FROM users WHERE nim=?")) {
            ps.setString(1, nim);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public boolean existsByNim(Connection c, String nim) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM users WHERE nim=?")) {
            ps.setString(1, nim);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public Mahasiswa getMahasiswaByNim(Connection c, String nim, boolean forUpdate) throws SQLException {
        String sql = SELECT_USER + " WHERE u.nim=? AND r.id_role=2" + (forUpdate ? " FOR UPDATE" : "");
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nim);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? (Mahasiswa) mapUser(rs) : null; }
        }
    }

    // Cek apakah jabatan sudah dipakai mahasiswa aktif lain di kelas dan angkatan yang sama
    public boolean jabatanAktifDipakai(Connection c, String kelas, int tahun, int idJabatan, String kecualiNim) throws SQLException {
        String sql = """
                SELECT u.nim FROM users u JOIN status s ON u.id_status=s.id_status
                WHERE u.id_role=2 AND u.kelas=? AND u.tahun_masuk=? AND u.id_jabatan=?
                  AND LOWER(s.nama_status)='aktif' AND (? IS NULL OR u.nim<>?)
                FOR UPDATE
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, kelas); ps.setInt(2, tahun); ps.setInt(3, idJabatan);
            ps.setString(4, kecualiNim); ps.setString(5, kecualiNim);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    // Role diambil dari tabel role agar akun baru pasti berperan mahasiswa
    public boolean insertMahasiswa(Connection c, Mahasiswa m, String hashSandi, int statusId) throws SQLException {
        String sql = """
                INSERT INTO users(nim,nama_lengkap,kelas,tahun_masuk,kata_sandi,id_role,id_jabatan,id_status)
                SELECT ?,?,?,?,?,r.id_role,?,? FROM role r
                WHERE LOWER(r.nama_role)='mahasiswa' AND r.id_role=2
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, m.getNim()); ps.setString(2, m.getNamaLengkap()); ps.setString(3, m.getKelas());
            ps.setInt(4, m.getTahunMasuk()); ps.setString(5, hashSandi); ps.setInt(6, m.getJabatan().getIdJabatan()); ps.setInt(7, statusId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean updateMahasiswa(Connection c, Mahasiswa m) throws SQLException {
        String sql = "UPDATE users SET nama_lengkap=?,kelas=?,tahun_masuk=?,id_jabatan=?,id_status=? WHERE nim=? AND id_role=2";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, m.getNamaLengkap()); ps.setString(2, m.getKelas()); ps.setInt(3, m.getTahunMasuk());
            ps.setInt(4, m.getJabatan().getIdJabatan()); ps.setInt(5, m.getStatus().getIdStatus()); ps.setString(6, m.getNim());
            return ps.executeUpdate() == 1;
        }
    }

    public boolean setStatusMahasiswa(Connection c, String nim, int statusId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET id_status=? WHERE nim=? AND id_role=2")) {
            ps.setInt(1, statusId); ps.setString(2, nim);
            return ps.executeUpdate() == 1;
        }
    }

    // Sandi hanya bisa diubah untuk mahasiswa berstatus aktif
    public boolean ubahSandiMahasiswa(Connection c, String nim, String hashBaru) throws SQLException {
        String sql = "UPDATE users SET kata_sandi=? WHERE nim=? AND id_role=2 AND id_status=(SELECT id_status FROM status WHERE LOWER(nama_status)=LOWER(?))";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, hashBaru);
            ps.setString(2, nim);
            ps.setString(3, "Aktif");
            return ps.executeUpdate() == 1;
        }
    }

    // Ubah sandi hanya jika hash lama belum berubah (cegah update bersamaan)
    public boolean ubahSandiJikaMasihSama(Connection c, String nim, String hashLama, String hashBaru) throws SQLException {
        String sql = "UPDATE users SET kata_sandi=? WHERE nim=? AND id_role=2 AND kata_sandi=?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, hashBaru);
            ps.setString(2, nim);
            ps.setString(3, hashLama);
            return ps.executeUpdate() == 1;
        }
    }

    public Status getStatusByName(Connection c, String nama) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id_status,nama_status FROM status WHERE LOWER(nama_status)=LOWER(?)")) {
            ps.setString(1, nama);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? new Status(rs.getInt(1), rs.getString(2)) : null; }
        }
    }

    public Status getStatusById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id_status,nama_status FROM status WHERE id_status=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? new Status(rs.getInt(1), rs.getString(2)) : null; }
        }
    }

    public boolean isAktif(Connection c, String nim) throws SQLException {
        String sql = "SELECT 1 FROM users u JOIN status s ON u.id_status=s.id_status WHERE u.nim=? AND u.id_role=2 AND LOWER(s.nama_status)='aktif' FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nim);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public boolean punyaPengajuanMenunggu(Connection c, String nim) throws SQLException {
        String sql = "SELECT 1 FROM pengajuan_peminjaman pp JOIN status_pengajuan sp ON pp.id_status_pengajuan=sp.id_status_pengajuan WHERE pp.id_mahasiswa=? AND LOWER(sp.nama_status)='menunggu' LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nim);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public boolean punyaPeminjamanAktif(Connection c, String nim) throws SQLException {
        String sql = "SELECT 1 FROM pengajuan_peminjaman pp JOIN peminjaman_barang pb ON pb.id_pengajuan=pp.id_pengajuan JOIN status_peminjaman sp ON pb.id_status_peminjaman=sp.id_status_peminjaman WHERE pp.id_mahasiswa=? AND LOWER(sp.nama_status)='dipinjam' LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nim);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    // Kunci semua baris mahasiswa agar pengecekan jabatan tidak lolos bersamaan
    public void kunciBarisMahasiswa(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT nim FROM users WHERE id_role=2 FOR UPDATE"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) { rs.getString(1); }
        }
    }

    private static User mapUser(ResultSet rs) throws SQLException {
        Role role = new Role(rs.getInt("id_role"), rs.getString("nama_role"));
        Jabatan jabatan = new Jabatan(rs.getInt("id_jabatan"), rs.getString("nama_jabatan"));
        Status status = new Status(rs.getInt("id_status"), rs.getString("nama_status"));
        if ("Admin".equalsIgnoreCase(role.getNamaRole())) {
            return new Admin(0, rs.getString("nim"), rs.getString("nama_lengkap"), rs.getString("kata_sandi"), role, jabatan, status);
        }
        return new Mahasiswa(0, rs.getString("nim"), rs.getString("nama_lengkap"), rs.getString("kata_sandi"),
                role, jabatan, status, rs.getString("kelas"), rs.getInt("tahun_masuk"));
    }
}