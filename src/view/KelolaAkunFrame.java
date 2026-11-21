package view;

import javax.swing.*;

/** Window untuk halaman admin Kelola Akun Mahasiswa. */
public class KelolaAkunFrame extends JFrame {

    public KelolaAkunFrame() {
        super("EquipMate - Kelola Akun Mahasiswa");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(new KelolaAkunPanel());
        setSize(1280, 800);
        setLocationRelativeTo(null);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new KelolaAkunFrame().setVisible(true));
    }
}
