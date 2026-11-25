package dao;

import config.DatabaseConnection;
import model.Jabatan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// DAO jabatan yang boleh dipakai akun mahasiswa
public class JabatanDAO {
    private static final String[] JABATAN_MAHASISWA = {"Ketua", "Wakil ketua", "Sekretaris"};

    public List<Jabatan> getMahasiswa() throws SQLException {
        String sql = "SELECT id_jabatan,nama_jabatan FROM jabatan WHERE LOWER(nama_jabatan) IN (LOWER(?),LOWER(?),LOWER(?)) ORDER BY id_jabatan";
        List<Jabatan> hasil = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < JABATAN_MAHASISWA.length; i++) ps.setString(i + 1, JABATAN_MAHASISWA[i]);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) hasil.add(new Jabatan(rs.getInt(1), rs.getString(2))); }
        }
        return hasil;
    }

    // Validasi id jabatan: hanya jabatan mahasiswa yang diterima
    public Jabatan getMahasiswaById(Connection c, int id) throws SQLException {
        String sql = "SELECT id_jabatan,nama_jabatan FROM jabatan WHERE id_jabatan=? AND LOWER(nama_jabatan) IN (LOWER(?),LOWER(?),LOWER(?))";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            for (int i = 0; i < JABATAN_MAHASISWA.length; i++) ps.setString(i + 2, JABATAN_MAHASISWA[i]);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? new Jabatan(rs.getInt(1), rs.getString(2)) : null; }
        }
    }
}
