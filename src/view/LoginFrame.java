package view;

import model.Admin;
import model.Mahasiswa;
import model.User;
import service.AuthService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.io.InputStream;
import java.net.URL;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class LoginFrame extends JFrame {

    // ====== Warna ======
    private static final Color OLIVE        = new Color(0x56, 0x63, 0x25);
    private static final Color TITLE_GREEN  = new Color(0x3A, 0x4A, 0x10);
    private static final Color CREAM        = new Color(0xF8, 0xFF, 0xE5);
    private static final Color CREAM_HOVER  = new Color(0xEC, 0xF5, 0xD2);
    private static final Color PANEL_BG     = new Color(0xDB, 0xE0, 0xC2);
    private static final Color HINT_GRAY    = new Color(0x8A, 0x8A, 0x8A);

    // Warna tambahan untuk efek tombol (bayangan, tab non-aktif, dll)
    private static final Color CREAM_SHADOW   = new Color(0xA9, 0xB5, 0x7C);
    private static final Color CREAM_PRESSED  = new Color(0xDD, 0xE6, 0xBE); // warna saat ditekan
    private static final Color TAB_SOFT       = new Color(0xE6, 0xEC, 0xCB); // tab non-aktif (krem agak redup, tidak kontras)
    private static final Color TAB_SOFT_TEXT  = new Color(0x5C, 0x6B, 0x2E); // teks tab non-aktif
    private static final int   BTN_DEPTH      = 3; // tebal bayangan tombol

    // ====== Skala ukuran (1.0 = asli, makin kecil makin mungil) ======
    private static final double SCALE = 0.8;
    private static int s(int v) { return (int) Math.round(v * SCALE); }

    // ====== Font ======
    private static final boolean JOSEFIN_INSTALLED = Arrays.asList(
            GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()
    ).contains("Josefin Sans");
    private static final Font FONT_REGULAR = loadFont("/fonts/JosefinSans-Regular.ttf");
    private static final Font FONT_BOLD = loadFont("/fonts/JosefinSans-Bold.ttf");

    // ====== Komponen ======
    private final TabButton btnAdmin = new TabButton("ADMIN");
    private final TabButton btnMahasiswa = new TabButton("MAHASISWA");
    private final HintTextField txtNim = new HintTextField("masukkan nim");
    private final HintPasswordField txtPassword = new HintPasswordField("masukkan password");
    private final LinkLabel lblForgot = new LinkLabel("Forgot password?");
    private final RoundedButton btnLogin = new RoundedButton("Login");

    // ====== Logika login ======
    private static final Logger LOGGER = Logger.getLogger(LoginFrame.class.getName());
    private final AuthService authService = new AuthService();

    public LoginFrame() {
        super("EquipMate - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 720);
        setMinimumSize(new Dimension(1200, 700));
        setLocationRelativeTo(null);

        BackgroundPanel root = new BackgroundPanel("/image/BackgroundLogin.png");
        root.setLayout(new BorderLayout());
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildCenter(), BorderLayout.CENTER);
        setContentPane(root);

        btnAdmin.setActive(true);
        btnAdmin.addActionListener(e -> {
            btnAdmin.setActive(true);
            btnMahasiswa.setActive(false);
        });
        btnMahasiswa.addActionListener(e -> {
            btnMahasiswa.setActive(true);
            btnAdmin.setActive(false);
        });

        btnLogin.addActionListener(e -> prosesLogin());
        getRootPane().setDefaultButton(btnLogin); // tombol Enter = Login

        // supaya kolom NIM tidak langsung fokus (placeholder & tampilan sama seperti desain)
        root.setFocusable(true);
        SwingUtilities.invokeLater(root::requestFocusInWindow);
    }

    // ================= PROSES LOGIN =================
    // Dijalankan di thread terpisah karena hash password sengaja dibuat lambat
    // dan akses database tidak boleh membekukan jendela.
    private void prosesLogin() {
        final String nim = txtNim.getText();
        final char[] password = txtPassword.getPassword();
        final Class<? extends User> tipeAkun = btnAdmin.isActive() ? Admin.class : Mahasiswa.class;

        btnLogin.setEnabled(false);
        new SwingWorker<User, Void>() {
            @Override
            protected User doInBackground() {
                try {
                    return authService.login(nim, password, tipeAkun);
                } finally {
                    Arrays.fill(password, '\0'); // hapus password dari memori
                }
            }

            @Override
            protected void done() {
                btnLogin.setEnabled(true);
                try {
                    get(); // sesi sudah dimulai oleh AuthService.login
                    txtPassword.setText("");
                    // TODO: arahkan ke dashboard sesuai tipe akun jika desain Admin/Mahasiswa sudah terpisah
                    new DashboardFrame().setVisible(true);
                    LoginFrame.this.dispose();
                } catch (ExecutionException e) {
                    tampilkanGagalLogin(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void tampilkanGagalLogin(Throwable penyebab) {
        if (penyebab instanceof IllegalArgumentException) {
            JOptionPane.showMessageDialog(this, penyebab.getMessage(),
                    "Login gagal", JOptionPane.WARNING_MESSAGE);
        } else {
            LOGGER.log(Level.SEVERE, "Login gagal karena kesalahan sistem", penyebab);
            JOptionPane.showMessageDialog(this,
                    "Terjadi kesalahan pada sistem. Silakan coba lagi.",
                    "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
        txtPassword.setText("");
        txtPassword.requestFocusInWindow();
    }

    // ================= HEADER =================
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(OLIVE);
        header.setPreferredSize(new Dimension(0, s(92)));
        header.setBorder(new EmptyBorder(0, s(48), 0, 0));

        JLabel logo = new JLabel("EquipMate");
        logo.setForeground(Color.WHITE);
        logo.setFont(font(Font.BOLD, 38));
        header.add(logo, BorderLayout.WEST);
        return header;
    }

    // ================= CENTER =================
    private JPanel buildCenter() {
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 0, 40, 0); // geser sedikit ke atas, seperti di desain
        center.add(buildStage(), gbc);          // tanpa weight -> otomatis di tengah
        return center;
    }

    // teks di kiri, login di kanan //
    private JPanel buildStage() {
        JPanel stage = new JPanel(null);
        stage.setOpaque(false);
        stage.setPreferredSize(new Dimension(s(1150), s(436)));

        // Judul //
        stage.add(textLabel("Sistem Peminjaman", Font.BOLD, 56, 0, 36, 640, 67));
        stage.add(textLabel("Peralatan Kampus", Font.BOLD, 56, 0, 103, 640, 67));

        // Sub-judul //
        String[] sub = {
                "Selamat datang! Masuk untuk",
                "mengakses sistem informasi",
                "dan peminjaman fasilitas",
                "pembelajaran Fasilkom-TI!"
        };
        for (int i = 0; i < sub.length; i++) {
            stage.add(textLabel(sub[i], Font.PLAIN, 34, 0, 186 + i * 43, 640, 43));
        }

        JPanel card = buildLoginCard();
        card.setBounds(s(678), 0, s(472), s(436));
        stage.add(card);
        return stage;
    }

    // Card Login //
    private JPanel buildLoginCard() {
        // radius dikecilkan dari 24 -> 10 supaya sudut tidak terlalu tumpul
        RoundedPanel card = new RoundedPanel(10, OLIVE);
        card.setLayout(null);

        // Tab ADMIN / MAHASISWA
        btnAdmin.setBounds(s(11), s(11), s(218), s(71));
        btnMahasiswa.setBounds(s(240), s(11), s(219), s(71));
        card.add(btnAdmin);
        card.add(btnMahasiswa);

        // Panel form //
        RoundedPanel form = new RoundedPanel(8, PANEL_BG);
        form.setLayout(null);
        form.setBounds(s(11), s(95), s(448), s(328));

        form.add(textLabel("NIM", Font.BOLD, 24, 25, 17, 400, 30));
        txtNim.setBounds(s(17), s(57), s(416), s(54));
        form.add(txtNim);

        form.add(textLabel("Password", Font.BOLD, 24, 25, 122, 400, 30));
        txtPassword.setBounds(s(17), s(162), s(416), s(54));
        form.add(txtPassword);

        lblForgot.setBounds(s(25), s(222), s(134), s(26));
        form.add(lblForgot);

        btnLogin.setBounds(s(114), s(265), s(219), s(37));
        form.add(btnLogin);

        card.add(form);
        return card;
    }

    private JLabel textLabel(String text, int style, int size, int x, int y, int w, int h) {
        JLabel l = new JLabel(text);
        l.setFont(font(style, size));
        l.setForeground(TITLE_GREEN);
        l.setBounds(s(x), s(y), s(w), s(h));
        return l;
    }

    // ================= GETTER (untuk dipakai nanti) =================
    public JTextField getTxtNim() { return txtNim; }
    public JPasswordField getTxtPassword() { return txtPassword; }
    public JButton getBtnLogin() { return btnLogin; }
    public JButton getBtnAdmin() { return btnAdmin; }
    public JButton getBtnMahasiswa() { return btnMahasiswa; }
    public JLabel getLblForgot() { return lblForgot; }

    // ================= FONT =================
    private static Font loadFont(String path) {
        try (InputStream in = LoginFrame.class.getResourceAsStream(path)) {
            if (in == null) return null;
            Font f = Font.createFont(Font.TRUETYPE_FONT, in);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
            return f;
        } catch (Exception e) {
            return null;
        }
    }

    private static Font font(int style, int size) {
        Font base = (style == Font.BOLD) ? FONT_BOLD : FONT_REGULAR;
        if (base != null) return base.deriveFont((float) s(size));
        String family = JOSEFIN_INSTALLED ? "Josefin Sans" : Font.SANS_SERIF;
        return new Font(family, style, s(size));
    }

    // ================= CUSTOM COMPONENTS =================

    // Background //
    private static class BackgroundPanel extends JPanel {
        private Image image;

        BackgroundPanel(String resourcePath) {
            URL url = LoginFrame.class.getResource(resourcePath);
            if (url != null) image = new ImageIcon(url).getImage();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            if (image != null) {
                int iw = image.getWidth(this), ih = image.getHeight(this);
                double scale = Math.max((double) getWidth() / iw, (double) getHeight() / ih);
                int w = (int) (iw * scale), h = (int) (ih * scale);
                g2.drawImage(image, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, this);
            } else {
                g2.setColor(new Color(0xDDE4CF));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }

            g2.setColor(new Color(255, 255, 255, 185));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bg;

        RoundedPanel(int radius, Color bg) {
            this.radius = radius;
            this.bg = bg;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius * 2f, radius * 2f));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Button login //
    // Efek: tombol timbul (ada bayangan bawah), hover berubah warna, ditekan -> tombol "turun"
    private static class RoundedButton extends JButton {
        RoundedButton(String text) {
            super(text);
            setFont(font(Font.BOLD, 19));
            setForeground(TITLE_GREEN);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            boolean pressed = getModel().isArmed() && getModel().isPressed();
            boolean hover = getModel().isRollover();
            int faceH = getHeight() - BTN_DEPTH;
            int offset = pressed ? BTN_DEPTH : 0;

            // bayangan bawah
            g2.setColor(CREAM_SHADOW);
            g2.fill(new RoundRectangle2D.Float(0, BTN_DEPTH, getWidth(), faceH, 8, 8));

            // permukaan tombol
            Color face = pressed ? CREAM_PRESSED : (hover ? CREAM_HOVER : CREAM);
            if (!isEnabled()) face = CREAM_SHADOW;
            g2.setColor(face);
            g2.fill(new RoundRectangle2D.Float(0, offset, getWidth(), faceH, 8, 8));

            // teks ikut bergeser
            g2.translate(0, offset - BTN_DEPTH / 2);
            super.paintComponent(g2);
            g2.dispose();
        }
    }

    // Button tab admin/mhsw //
    // Efek: dua tab sama-sama krem (beda tipis), tab aktif lebih terang + garis kecil di bawah teks,
    //       hover sedikit lebih terang, ditekan -> permukaan tab "turun" & sedikit menggelap
    private static class TabButton extends JButton {
        private boolean active;

        TabButton(String text) {
            super(text);
            setFont(font(Font.BOLD, 21));
            setForeground(TITLE_GREEN);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        void setActive(boolean active) {
            this.active = active;
            setForeground(active ? TITLE_GREEN : TAB_SOFT_TEXT);
            repaint();
        }

        boolean isActive() {
            return active;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            boolean pressed = getModel().isArmed() && getModel().isPressed();
            boolean hover = getModel().isRollover();
            int faceH = getHeight() - BTN_DEPTH;
            int offset = pressed ? BTN_DEPTH : 0;

            // bayangan bawah (sama untuk kedua tab, supaya posisinya rata)
            g2.setColor(CREAM_SHADOW);
            g2.fill(new RoundRectangle2D.Float(0, BTN_DEPTH, getWidth(), faceH, 8, 8));

            // permukaan tab
            Color face;
            if (pressed) {
                face = CREAM_PRESSED;
            } else if (hover) {
                face = CREAM_HOVER;
            } else {
                face = active ? CREAM : TAB_SOFT;
            }
            g2.setColor(face);
            g2.fill(new RoundRectangle2D.Float(0, offset, getWidth(), faceH, 8, 8));

            // garis kecil penanda tab aktif (di bawah teks)
            if (active) {
                int barW = getWidth() * 2 / 5;
                int barH = 3;
                int barY = offset + faceH - barH - 7;
                g2.setColor(OLIVE);
                g2.fill(new RoundRectangle2D.Float((getWidth() - barW) / 2f, barY, barW, barH, 3, 3));
            }

            // teks ikut bergeser
            g2.translate(0, offset - BTN_DEPTH / 2);
            super.paintComponent(g2);
            g2.dispose();
        }
    }

    // Fprgot password //
    private static class LinkLabel extends JLabel {
        LinkLabel(String text) {
            super(text);
            setFont(font(Font.PLAIN, 16));
            setForeground(TITLE_GREEN);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            int w = getFontMetrics(getFont()).stringWidth(getText());
            g.setColor(OLIVE);
            g.fillRect(0, getHeight() - 3, w, 2);
        }
    }

    // Isi NIM //
    private static class HintTextField extends JTextField {
        private final String hint;

        HintTextField(String hint) {
            this.hint = hint;
            setOpaque(false);
            setBorder(new EmptyBorder(0, s(20), 0, s(20)));
            setFont(font(Font.PLAIN, 20));
            setForeground(TITLE_GREEN);
            setCaretColor(TITLE_GREEN);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8));
            g2.dispose();
            super.paintComponent(g);
            paintHint(g, this, hint, getText().isEmpty());
        }
    }

    // Isi password //
    private static class HintPasswordField extends JPasswordField {
        private final String hint;

        HintPasswordField(String hint) {
            this.hint = hint;
            setOpaque(false);
            setBorder(new EmptyBorder(0, s(20), 0, s(20)));
            setFont(font(Font.PLAIN, 20));
            setForeground(TITLE_GREEN);
            setCaretColor(TITLE_GREEN);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8));
            g2.dispose();
            super.paintComponent(g);
            paintHint(g, this, hint, getPassword().length == 0);
        }
    }

    private static void paintHint(Graphics g, JTextField c, String hint, boolean empty) {
        if (!empty) return;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(HINT_GRAY);
        g2.setFont(c.getFont());
        Insets in = c.getInsets();
        FontMetrics fm = g2.getFontMetrics();
        int y = (c.getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(hint, in.left, y);
        g2.dispose();
    }

    // ================= MAIN SEMENTARA (kalau mau liat design nya, klik segitiga hijau di sebelah line 382) =================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}