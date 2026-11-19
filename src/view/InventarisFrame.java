package view;

import javax.swing.*;

/** Window untuk halaman Daftar Alat (dipakai NavbarPanel untuk pindah halaman). */
public class InventarisFrame extends JFrame {

    public InventarisFrame() {
        super("EquipMate - Daftar Alat");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(new InventarisPanel());
        setSize(1280, 800);
        setLocationRelativeTo(null);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new InventarisFrame().setVisible(true));
    }
}
