package view;

import service.AuthService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Dialog mahasiswa untuk mengganti sandi dengan sandi yang diberikan admin. */
public final class LupaPasswordDialog extends JDialog {
    private static final Logger LOGGER = Logger.getLogger(LupaPasswordDialog.class.getName());
    private static final String GALAT_SISTEM = "Terjadi kesalahan pada sistem. Silakan coba lagi.";

    private final LoginFrame pemilik;
    private final AuthService authService = new AuthService();
    private final LoginFrame.HintTextField txtNim = new LoginFrame.HintTextField("masukkan nim");
    private final LoginFrame.HintPasswordField txtSandiSekarang = new LoginFrame.HintPasswordField("password dari admin");
    private final LoginFrame.HintPasswordField txtSandiBaru = new LoginFrame.HintPasswordField("8-64 karakter, huruf dan angka");
    private final LoginFrame.HintPasswordField txtKonfirmasi = new LoginFrame.HintPasswordField("ulangi password baru");
    private final JLabel lblGalat = new JLabel(" ");
    private final JButton btnSimpan = new JButton("Simpan");
    private final JButton btnBatal = new JButton("Batal");

    public LupaPasswordDialog(LoginFrame pemilik) {
        super(pemilik, "Forgot Password", Dialog.ModalityType.APPLICATION_MODAL);
        this.pemilik = pemilik;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(buatKonten());
        if (!pemilik.getTxtNim().getText().isBlank()) txtNim.setText(pemilik.getTxtNim().getText());
        btnSimpan.addActionListener(this::simpan);
        btnBatal.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(btnSimpan);
        pack();
        setMinimumSize(new Dimension(600, getPreferredSize().height));
        setLocationRelativeTo(pemilik);
    }

    private JComponent buatKonten() {
        JPanel root = new JPanel(new BorderLayout(12, 14));
        root.setBackground(Theme.CREAM);
        root.setBorder(new EmptyBorder(24, 28, 20, 28));
        JLabel judul = new JLabel("Ganti Password Mahasiswa");
        judul.setFont(Theme.font(Font.BOLD, 28));
        judul.setForeground(Theme.TITLE_GREEN);
        root.add(judul, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 7));
        form.setOpaque(false);
        form.add(labelField("NIM", txtNim));
        form.add(labelField("Password Sekarang", passwordField(txtSandiSekarang)));
        form.add(labelField("Password Baru", passwordField(txtSandiBaru)));
        form.add(labelField("Konfirmasi Password", passwordField(txtKonfirmasi)));
        root.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        lblGalat.setForeground(new Color(0xB0, 0x22, 0x22));
        lblGalat.setFont(Theme.font(Font.PLAIN, 14));
        footer.add(lblGalat, BorderLayout.NORTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actions.setOpaque(false);
        btnSimpan.setFont(Theme.font(Font.BOLD, 15));
        btnSimpan.setBackground(Theme.OLIVE);
        btnSimpan.setForeground(Color.WHITE);
        btnBatal.setFont(Theme.font(Font.PLAIN, 15));
        actions.add(btnBatal);
        actions.add(btnSimpan);
        footer.add(actions, BorderLayout.SOUTH);
        root.add(footer, BorderLayout.SOUTH);
        return root;
    }

    private JComponent labelField(String label, JComponent field) {
        JPanel cell = new JPanel(new BorderLayout(0, 4));
        cell.setOpaque(false);
        JLabel text = new JLabel(label);
        text.setFont(Theme.font(Font.BOLD, 15));
        text.setForeground(Theme.TITLE_GREEN);
        cell.add(text, BorderLayout.NORTH);
        field.setPreferredSize(new Dimension(520, 44));
        cell.add(field, BorderLayout.CENTER);
        return cell;
    }

    private JComponent passwordField(JPasswordField field) {
        JPanel bar = new JPanel(new BorderLayout(6, 0));
        bar.setOpaque(false);
        bar.add(field, BorderLayout.CENTER);
        bar.add(new EyeIcon(field), BorderLayout.EAST);
        return bar;
    }

    private void simpan(ActionEvent event) {
        String nim = txtNim.getText();
        char[] sandiSekarang = txtSandiSekarang.getPassword();
        char[] sandiBaru = txtSandiBaru.getPassword();
        char[] konfirmasi = txtKonfirmasi.getPassword();
        btnSimpan.setEnabled(false);
        btnBatal.setEnabled(false);
        lblGalat.setText(" ");
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                try {
                    authService.ubahSandiDenganSandiSekarang(nim, sandiSekarang, sandiBaru, konfirmasi);
                    return null;
                } finally {
                    Arrays.fill(sandiSekarang, '\0');
                    Arrays.fill(sandiBaru, '\0');
                    Arrays.fill(konfirmasi, '\0');
                }
            }

            @Override protected void done() {
                try {
                    get();
                    dispose();
                    pemilik.passwordBerhasilDiubah(nim.trim());
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (cause instanceof IllegalArgumentException) lblGalat.setText(cause.getMessage());
                    else {
                        LOGGER.log(Level.SEVERE, "Ganti password gagal karena kesalahan sistem.");
                        lblGalat.setText(GALAT_SISTEM);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    LOGGER.log(Level.SEVERE, "Ganti password terhenti sebelum selesai.");
                    lblGalat.setText(GALAT_SISTEM);
                } finally {
                    btnSimpan.setEnabled(true);
                    btnBatal.setEnabled(true);
                    txtSandiSekarang.setText("");
                    txtSandiBaru.setText("");
                    txtKonfirmasi.setText("");
                }
            }
        }.execute();
    }
}
