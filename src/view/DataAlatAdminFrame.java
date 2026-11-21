package view;

import javax.swing.*;

/** Window untuk halaman admin Data Alat (Daftar Alat dengan Tambah / Edit / Hapus). */
public class DataAlatAdminFrame extends JFrame {

    public DataAlatAdminFrame() {
        super("EquipMate - Data Alat");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(new DataAlatAdminPanel());
        setSize(1280, 800);
        setLocationRelativeTo(null);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new DataAlatAdminFrame().setVisible(true));
    }
}