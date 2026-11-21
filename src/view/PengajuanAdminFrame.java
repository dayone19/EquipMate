package view;

import javax.swing.*;

/** Window untuk halaman admin Pengajuan. */
public class PengajuanAdminFrame extends JFrame {

    public PengajuanAdminFrame() {
        super("EquipMate - Pengajuan");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(new PengajuanAdminPanel());
        setSize(1280, 800);
        setLocationRelativeTo(null);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new PengajuanAdminFrame().setVisible(true));
    }
}