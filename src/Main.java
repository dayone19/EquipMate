import view.LoginFrame;

import javax.swing.SwingUtilities;

/** Entry point aplikasi EquipMate. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
