package view;

import javax.swing.*;

/** Window admin untuk pengelolaan pengembalian. */
public class PengembalianFrame extends JFrame {
    public PengembalianFrame() {
        super("EquipMate - Pengembalian");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(new PengembalianPanel());
        setSize(1280, 800);
        setLocationRelativeTo(null);
    }
}
