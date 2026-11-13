package view;

import model.User;
import service.AuthService;
import service.SesiPengguna;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;

public class NavbarPanel extends JPanel {

    private final NavLabel lblBeranda = new NavLabel("Beranda");
    private final NavLabel lblPanduan = new NavLabel("Panduan");
    private final NavLabel lblDaftarAlat = new NavLabel("Daftar Alat");
    private final AvatarIcon avatar = new AvatarIcon();
    private final AuthService authService = new AuthService();

    public NavbarPanel() {
        super(new BorderLayout());
        setBackground(Theme.OLIVE);
        setPreferredSize(new Dimension(0, 92));
        setBorder(new EmptyBorder(0, 48, 0, 32));

        JLabel logo = new JLabel("EquipMate");
        logo.setForeground(Color.WHITE);
        logo.setFont(Theme.font(Font.BOLD, 38));
        add(logo, BorderLayout.WEST);

        JPanel nav = new JPanel(new GridBagLayout());
        nav.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 36, 0, 0);
        nav.add(lblBeranda, gbc);
        nav.add(lblPanduan, gbc);
        nav.add(lblDaftarAlat, gbc);
        nav.add(avatar, gbc);
        add(nav, BorderLayout.EAST);

        // ===== Perpindahan halaman =====
        lblBeranda.addMouseListener(onClick(() -> {
            if (!(getCurrentWindow() instanceof DashboardFrame)) pindahKe(new DashboardFrame());
        }));
        lblPanduan.addMouseListener(onClick(() -> {
            if (!(getCurrentWindow() instanceof PanduanFrame)) pindahKe(new PanduanFrame());
        }));
        // TODO: lblDaftarAlat -> buka halaman Daftar Alat kalau desainnya sudah ada
        avatar.addMouseListener(onClick(this::tampilkanMenuProfil));
    }

    // ===== Menu profil & logout =====
    private void tampilkanMenuProfil() {
        User user = SesiPengguna.getPengguna();

        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(Theme.CREAM);
        menu.setBorder(BorderFactory.createLineBorder(Theme.OLIVE));

        JLabel lblNama = new JLabel(user != null ? user.getNamaLengkap() : "Belum login");
        lblNama.putClientProperty("html.disable", Boolean.TRUE); // nama dari database tampil sebagai teks biasa
        lblNama.setFont(Theme.font(Font.BOLD, 17));
        lblNama.setForeground(Theme.TITLE_GREEN);
        lblNama.setBorder(new EmptyBorder(10, 16, 0, 16));

        JLabel lblPeran = new JLabel(user != null ? user.getTipeAkun() + " - " + user.getJabatan() : " ");
        lblPeran.putClientProperty("html.disable", Boolean.TRUE);
        lblPeran.setFont(Theme.font(Font.PLAIN, 14));
        lblPeran.setForeground(Theme.OLIVE);
        lblPeran.setBorder(new EmptyBorder(0, 16, 8, 16));

        JMenuItem itemLogout = new JMenuItem("Logout");
        itemLogout.setFont(Theme.font(Font.BOLD, 16));
        itemLogout.setForeground(Theme.TITLE_GREEN);
        itemLogout.setBackground(Theme.CREAM);
        itemLogout.setBorder(new EmptyBorder(8, 16, 8, 16));
        itemLogout.addActionListener(e -> logout());

        menu.add(lblNama);
        menu.add(lblPeran);
        menu.addSeparator();
        menu.add(itemLogout);

        // rata kanan dengan ikon avatar
        menu.show(avatar, avatar.getWidth() - menu.getPreferredSize().width, avatar.getHeight() + 4);
    }

    private void logout() {
        int pilihan = JOptionPane.showConfirmDialog(getCurrentWindow(),
                "Yakin ingin keluar dari akun ini?", "Logout",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (pilihan != JOptionPane.YES_OPTION) {
            return;
        }
        authService.logout();
        pindahKe(new LoginFrame());
    }

    private Window getCurrentWindow() {
        return SwingUtilities.getWindowAncestor(this);
    }

    // pindah halaman //
    private void pindahKe(JFrame target) {
        Window current = getCurrentWindow();
        if (current != null) {
            target.setBounds(current.getBounds());
            if (current instanceof Frame) {
                target.setExtendedState(((Frame) current).getExtendedState());
            }
        }
        target.setVisible(true);
        if (current != null) current.dispose();
    }

    private static MouseAdapter onClick(Runnable action) {
        return new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                action.run();
            }
        };
    }

    // Getter supaya nanti tiap menu bisa dipasangi aksi klik dari luar
    public JLabel getLblBeranda() { return lblBeranda; }
    public JLabel getLblPanduan() { return lblPanduan; }
    public JLabel getLblDaftarAlat() { return lblDaftarAlat; }
    public JComponent getAvatar() { return avatar; }

    /** Menu di header (Beranda / Panduan / Daftar Alat). */
    private static class NavLabel extends JLabel {
        NavLabel(String text) {
            super(text);
            setFont(Theme.font(Font.BOLD, 22));
            setForeground(Color.WHITE);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    setForeground(new Color(0xD9, 0xE6, 0xAA));
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    setForeground(Color.WHITE);
                }
            });
        }
    }

    // ikon profil //
    private static class AvatarIcon extends JComponent {
        AvatarIcon() {
            setPreferredSize(new Dimension(54, 54));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int s = Math.min(getWidth(), getHeight());

            g2.setColor(Theme.CREAM);
            g2.fill(new Ellipse2D.Double(0, 0, s, s));

            g2.setClip(new Ellipse2D.Double(0, 0, s, s));
            g2.setColor(Theme.OLIVE);
            double head = s * 0.36;
            g2.fill(new Ellipse2D.Double((s - head) / 2, s * 0.17, head, head));
            double body = s * 0.70;
            g2.fill(new Ellipse2D.Double((s - body) / 2, s * 0.58, body, s * 0.62));
            g2.dispose();
        }
    }
}