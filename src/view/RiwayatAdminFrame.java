package view;

import javax.swing.*;
import java.awt.*;

/** Jendela riwayat pinjaman yang hanya dapat dibuka oleh admin. */
public final class RiwayatAdminFrame extends JFrame {
    public RiwayatAdminFrame() {
        super("EquipMate - Riwayat");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout());
        root.add(new NavbarPanel(true), BorderLayout.NORTH);
        root.add(new RiwayatAdminPanel(), BorderLayout.CENTER);
        setContentPane(root);
        setSize(1280, 800);
        setLocationRelativeTo(null);
    }
}
