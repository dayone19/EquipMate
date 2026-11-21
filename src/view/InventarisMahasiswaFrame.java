package view;

import javax.swing.*;

/** Window untuk halaman Daftar Alat (dipakai NavbarPanel untuk pindah halaman). */
public class InventarisMahasiswaFrame extends JFrame {

    public InventarisMahasiswaFrame() {
        super("EquipMate - Daftar Alat");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(new InventarisMahasiswaPanel());
        setSize(1280, 800);
        setLocationRelativeTo(null);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new InventarisMahasiswaFrame().setVisible(true));
    }
}
