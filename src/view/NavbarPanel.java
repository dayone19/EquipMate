package view;

import service.AuthService;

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

    // dropdown profil (muncul saat hover)
    private final JPopupMenu menuProfil = new JPopupMenu();
    private final Timer timerTutup = new Timer(250, e -> menuProfil.setVisible(false));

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
        lblDaftarAlat.addMouseListener(onClick(() -> {
            if (!(getCurrentWindow() instanceof InventarisMahasiswaFrame)) pindahKe(new InventarisMahasiswaFrame());
        }));

        buatMenuProfil();
    }

    // ===== Dropdown Profile / Logout (hover) =====
    private void buatMenuProfil() {
        timerTutup.setRepeats(false);

        menuProfil.setBackground(Theme.CREAM);
        menuProfil.setBorder(BorderFactory.createEmptyBorder());

        JMenuItem itemProfile = buatItemMenu("Profile");
        itemProfile.addActionListener(e -> {
            menuProfil.setVisible(false);
            if (!(getCurrentWindow() instanceof ProfileFrame)) pindahKe(new ProfileFrame());
        });

        JMenuItem itemLogout = buatItemMenu("Logout");
        itemLogout.addActionListener(e -> {
            menuProfil.setVisible(false);
            logout(); // fungsi logout lama
        });

        menuProfil.add(itemProfile);
        menuProfil.add(itemLogout);

        // tetap terbuka selama kursor di avatar / menu; tutup setelah keluar dari keduanya
        MouseAdapter hover = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                timerTutup.stop();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                timerTutup.restart();
            }
        };
        avatar.addMouseListener(hover);
        menuProfil.addMouseListener(hover);
        itemProfile.addMouseListener(hover);
        itemLogout.addMouseListener(hover);

        avatar.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                tampilkanMenuProfil();
            }
        });
    }

    private JMenuItem buatItemMenu(String teks) {
        JMenuItem item = new JMenuItem(teks);
        item.setFont(Theme.font(Font.BOLD, 18));
        item.setForeground(Theme.TITLE_GREEN);
        item.setBackground(Theme.CREAM);
        item.setOpaque(true);
        item.setHorizontalAlignment(SwingConstants.CENTER);
        item.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xD9, 0xE0, 0xC4)),
                new EmptyBorder(8, 18, 8, 18)));
        item.setPreferredSize(new Dimension(118, 42));
        return item;
    }

    private void tampilkanMenuProfil() {
        timerTutup.stop();
        if (menuProfil.isVisible()) return;
        // rata kanan dengan ikon avatar
        menuProfil.show(avatar, avatar.getWidth() - menuProfil.getPreferredSize().width, avatar.getHeight() + 4);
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