package view;

import model.Admin;
import model.User;
import service.AuthService;
import service.SesiPengguna;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;

/**
 * Navbar bersama.
 *  - new NavbarPanel()      -> otomatis: admin jika akun yang login admin, selain itu mahasiswa
 *                              (jadi DashboardFrame / ProfileFrame tidak perlu diubah)
 *  - new NavbarPanel(true)  -> navbar admin: Beranda, Pengajuan, Data Alat, Pengembalian, Kelola Akun, profil (Logout)
 *  - new NavbarPanel(false) -> navbar mahasiswa: Beranda, Panduan, Daftar Alat, profil (Profile + Logout)
 */
public class NavbarPanel extends JPanel {

    private final boolean admin;

    // menu mahasiswa
    private final NavLabel lblBeranda = new NavLabel("Beranda");
    private final NavLabel lblPanduan = new NavLabel("Panduan");
    private final NavLabel lblDaftarAlat = new NavLabel("Daftar Alat");
    // menu admin
    private final NavLabel lblPengajuan = new NavLabel("Pengajuan");
    private final NavLabel lblDataAlat = new NavLabel("Data Alat");
    private final NavLabel lblKelolaAkun = new NavLabel("Kelola Akun");
    private final NavLabel lblPengembalian = new NavLabel("Pengembalian");
    private final NavLabel lblRiwayat = new NavLabel("Riwayat");

    private final AvatarIcon avatar = new AvatarIcon();
    private final AuthService authService = new AuthService();

    // dropdown profil (muncul saat hover)
    private final JPopupMenu menuProfil = new JPopupMenu();
    private final Timer timerTutup = new Timer(250, e -> menuProfil.setVisible(false));

    /**
     * Diingat selama aplikasi berjalan: true setelah navbar admin pernah dipakai.
     * Dipakai kalau tidak ada sesi login (mis. frame dijalankan langsung dari IntelliJ), supaya
     * halaman bersama tetap menampilkan navbar admin setelah admin klik Beranda.
     */
    private static boolean sesiAdmin = false;

    /** Navbar otomatis: admin atau mahasiswa, sesuai akun yang sedang login. */
    public NavbarPanel() {
        this(tentukanAdmin());
    }

    /**
     * Jika ada sesi login, akun admin dikenali dari jenis class-nya (model.Admin); cadangannya
     * tipeAkun / jabatan bernilai "Admin". Jika tidak ada sesi login, pakai ingatan sesiAdmin.
     */
    private static boolean tentukanAdmin() {
        Object user = SesiPengguna.getPengguna();
        if (user == null) return sesiAdmin;
        boolean admin = user instanceof Admin;
        if (!admin) {
            User u = (User) user;
            admin = "admin".equalsIgnoreCase(String.valueOf(u.getTipeAkun()))
                    || "admin".equalsIgnoreCase(String.valueOf(u.getJabatan()));
        }
        sesiAdmin = admin;
        return admin;
    }

    public NavbarPanel(boolean admin) {
        super(new BorderLayout());
        this.admin = admin;
        if (admin) sesiAdmin = true;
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
        if (admin) {
            nav.add(lblBeranda, gbc);
            nav.add(lblPengajuan, gbc);
            nav.add(lblDataAlat, gbc);
            nav.add(lblPengembalian, gbc);
            nav.add(lblKelolaAkun, gbc);
            nav.add(lblRiwayat, gbc);
        } else {
            nav.add(lblBeranda, gbc);
            nav.add(lblPanduan, gbc);
            nav.add(lblDaftarAlat, gbc);
        }
        nav.add(avatar, gbc);
        add(nav, BorderLayout.EAST);

        // ===== Perpindahan halaman =====
        lblBeranda.addMouseListener(onClick(() -> {
            if (admin && !(getCurrentWindow() instanceof AdminDashboardFrame)) pindahKe(new AdminDashboardFrame());
            else if (!admin && !(getCurrentWindow() instanceof MahasiswaDashboardFrame)) pindahKe(new MahasiswaDashboardFrame());
        }));
        if (admin) {
            lblPengajuan.addMouseListener(onClick(() -> {
                if (!(getCurrentWindow() instanceof PengajuanAdminFrame)) pindahKe(new PengajuanAdminFrame());
            }));
            lblDataAlat.addMouseListener(onClick(() -> {
                if (!(getCurrentWindow() instanceof DataAlatAdminFrame)) pindahKe(new DataAlatAdminFrame());
            }));
            lblPengembalian.addMouseListener(onClick(() -> {
                if (!(getCurrentWindow() instanceof PengembalianFrame)) pindahKe(new PengembalianFrame());
            }));
            lblKelolaAkun.addMouseListener(onClick(() -> {
                if (!(getCurrentWindow() instanceof KelolaAkunFrame)) pindahKe(new KelolaAkunFrame());
            }));
            lblRiwayat.addMouseListener(onClick(() -> {
                if (!(getCurrentWindow() instanceof RiwayatAdminFrame)) pindahKe(new RiwayatAdminFrame());
            }));
        } else {
            lblPanduan.addMouseListener(onClick(() -> {
                if (!(getCurrentWindow() instanceof PanduanFrame)) pindahKe(new PanduanFrame());
            }));
            lblDaftarAlat.addMouseListener(onClick(() -> {
                if (!(getCurrentWindow() instanceof InventarisMahasiswaFrame)) pindahKe(new InventarisMahasiswaFrame());
            }));
        }

        buatMenuProfil();
    }

    // ===== Dropdown Profile / Logout (hover) =====
    private void buatMenuProfil() {
        timerTutup.setRepeats(false);

        menuProfil.setBackground(Theme.CREAM);
        menuProfil.setBorder(BorderFactory.createEmptyBorder());

        // tampilan hover: tetap terbuka selama kursor di avatar / menu; tutup setelah keluar dari keduanya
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

        // "Profile" hanya untuk mahasiswa (halaman riwayat peminjaman)
        if (!admin) {
            JMenuItem itemProfile = buatItemMenu("Profile");
            itemProfile.addActionListener(e -> {
                menuProfil.setVisible(false);
                if (!(getCurrentWindow() instanceof ProfileFrame)) pindahKe(new ProfileFrame());
            });
            itemProfile.addMouseListener(hover);
            menuProfil.add(itemProfile);
        }

        JMenuItem itemLogout = buatItemMenu("Logout");
        itemLogout.addActionListener(e -> {
            menuProfil.setVisible(false);
            logout(); // fungsi logout lama
        });
        itemLogout.addMouseListener(hover);
        menuProfil.add(itemLogout);

        avatar.addMouseListener(hover);
        menuProfil.addMouseListener(hover);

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
        sesiAdmin = false;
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
        // Admin yang pindah halaman tetap melihat navbar admin, meskipun halaman tujuan
        // (mis. DashboardFrame) membuat navbarnya sendiri dengan mode mahasiswa.
        boolean sudahDiganti = admin && gantiKeNavbarAdmin(target.getContentPane());
        target.setVisible(true);
        if (admin && !sudahDiganti) gantiKeNavbarAdmin(target.getContentPane());
        if (current != null) current.dispose();
    }

    /** Cari NavbarPanel di dalam halaman tujuan; kalau masih mode mahasiswa, ganti dengan navbar admin. */
    private static boolean gantiKeNavbarAdmin(Container wadah) {
        for (int i = 0; i < wadah.getComponentCount(); i++) {
            Component k = wadah.getComponent(i);
            if (k instanceof NavbarPanel) {
                if (!((NavbarPanel) k).admin) {
                    Object constraint = null;
                    LayoutManager lm = wadah.getLayout();
                    if (lm instanceof BorderLayout) constraint = ((BorderLayout) lm).getConstraints(k);
                    wadah.remove(i);
                    NavbarPanel baru = new NavbarPanel(true);
                    if (constraint != null) wadah.add(baru, constraint, i);
                    else wadah.add(baru, i);
                    wadah.revalidate();
                    wadah.repaint();
                }
                return true;
            }
            if (k instanceof Container && gantiKeNavbarAdmin((Container) k)) return true;
        }
        return false;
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
    public JLabel getLblPengajuan() { return lblPengajuan; }
    public JLabel getLblDataAlat() { return lblDataAlat; }
    public JLabel getLblKelolaAkun() { return lblKelolaAkun; }
    public JComponent getAvatar() { return avatar; }

    /** Menu di header. */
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
