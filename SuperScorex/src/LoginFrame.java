import org.bouncycastle.crypto.generators.SCrypt;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;

public class LoginFrame extends JFrame {

    private static final Color BG_DARK = new Color(15, 23, 42);
    private static final Color CARD_BG = new Color(30, 41, 59);
    private static final Color INPUT_BG = new Color(15, 23, 42);
    private static final Color BORDER_COLOR = new Color(51, 65, 85);
    private static final Color TEXT_PRIMARY = new Color(241, 245, 249);
    private static final Color TEXT_MUTED = new Color(148, 163, 184);
    private static final Color ACCENT = new Color(16, 185, 129);
    private static final Color ERROR_COLOR = new Color(248, 113, 113);

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JLabel statusLabel;

    public LoginFrame() {
        super("SuperScorex - Autentificare");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        buildUI();
        pack();
        setLocationRelativeTo(null);
        getRootPane().setDefaultButton(loginButton);
    }

    private void buildUI() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(BG_DARK);
        root.setBorder(new EmptyBorder(36, 36, 36, 36));

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(CARD_BG);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(28, 30, 24, 30)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel title = new JLabel("SuperScorex");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(TEXT_PRIMARY);
        gbc.insets = new Insets(0, 0, 4, 0);
        card.add(title, gbc);

        gbc.gridy++;
        JLabel subtitle = new JLabel("Administrare campionat");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(TEXT_MUTED);
        gbc.insets = new Insets(0, 0, 22, 0);
        card.add(subtitle, gbc);

        gbc.gridy++;
        JLabel userLabel = new JLabel("Utilizator");
        userLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        userLabel.setForeground(TEXT_PRIMARY);
        gbc.insets = new Insets(0, 0, 6, 0);
        card.add(userLabel, gbc);

        gbc.gridy++;
        usernameField = createInput(new JTextField());
        gbc.insets = new Insets(0, 0, 14, 0);
        card.add(usernameField, gbc);

        gbc.gridy++;
        JLabel passLabel = new JLabel("Parolă");
        passLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        passLabel.setForeground(TEXT_PRIMARY);
        gbc.insets = new Insets(0, 0, 6, 0);
        card.add(passLabel, gbc);

        gbc.gridy++;
        passwordField = (JPasswordField) createInput(new JPasswordField());
        gbc.insets = new Insets(0, 0, 8, 0);
        card.add(passwordField, gbc);

        gbc.gridy++;
        char defaultEcho = passwordField.getEchoChar();
        JCheckBox showPass = new JCheckBox("Afișează parola");
        showPass.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        showPass.setForeground(TEXT_MUTED);
        showPass.setOpaque(false);
        showPass.setFocusPainted(false);
        showPass.addActionListener(e ->
                passwordField.setEchoChar(showPass.isSelected() ? (char) 0 : defaultEcho)
        );
        gbc.insets = new Insets(0, -3, 18, 0);
        card.add(showPass, gbc);

        gbc.gridy++;
        loginButton = new JButton("Autentificare");
        loginButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        loginButton.setForeground(BG_DARK);
        loginButton.setBackground(ACCENT);
        loginButton.setOpaque(true);
        loginButton.setBorderPainted(false);
        loginButton.setFocusPainted(false);
        loginButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        loginButton.setPreferredSize(new Dimension(300, 40));
        loginButton.addActionListener(e -> handleLogin());
        gbc.insets = new Insets(0, 0, 12, 0);
        card.add(loginButton, gbc);

        gbc.gridy++;
        statusLabel = new JLabel(" ");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(ERROR_COLOR);
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(statusLabel, gbc);

        root.add(card);
        setContentPane(root);
    }

    private JTextField createInput(JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(TEXT_PRIMARY);
        field.setBackground(INPUT_BG);
        field.setPreferredSize(new Dimension(300, 38));
        field.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(4, 10, 4, 10)
        ));
        return field;
    }

    private void handleLogin() {
        String username = usernameField.getText().trim();
        char[] passChars = passwordField.getPassword();

        if (username.isEmpty() || passChars.length == 0) {
            Arrays.fill(passChars, '\0');
            statusLabel.setText("Completează utilizatorul și parola.");
            return;
        }

        String password = new String(passChars);
        Arrays.fill(passChars, '\0');

        loginButton.setEnabled(false);
        loginButton.setText("Se verifică...");
        statusLabel.setText(" ");

        SwingWorker<String[], Void> worker = new SwingWorker<>() {
            @Override
            protected String[] doInBackground() throws SQLException {
                return checkCredentials(username, password);
            }

            @Override
            protected void done() {
                loginButton.setEnabled(true);
                loginButton.setText("Autentificare");
                try {
                    String[] user = get();
                    if (user == null) {
                        statusLabel.setText("Utilizator sau parolă greșită.");
                        return;
                    }
                    String dbUser = user[0];
                    String role = user[1];

                    if ("user".equalsIgnoreCase(role)) {
                        statusLabel.setText("Acces refuzat (cont fără drepturi admin).");
                        return;
                    }

                    dispose();
                    new AdminFrame(dbUser, role).setVisible(true);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    statusLabel.setText("Eroare BD: " + cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private String[] checkCredentials(String username, String plainPassword) throws SQLException {
        String sql = "SELECT username, password_hash, role "
                + "FROM Users "
                + "WHERE username = ? AND is_active = 1";

        try (Connection conn = DatabaseConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String storedHash = rs.getString("password_hash");
                if (!verifyScrypt(plainPassword, storedHash)) {
                    return null;
                }
                return new String[]{rs.getString("username"), rs.getString("role")};
            }
        }
    }

    private boolean verifyScrypt(String plainPassword, String storedHash) {
        if (plainPassword == null || storedHash == null) {
            return false;
        }
        String[] parts = storedHash.split("\\$");
        if (parts.length != 6 || !"scrypt".equals(parts[0])) {
            return false;
        }
        try {
            int n = Integer.parseInt(parts[1]);
            int r = Integer.parseInt(parts[2]);
            int p = Integer.parseInt(parts[3]);
            byte[] salt = parts[4].getBytes(StandardCharsets.UTF_8);
            byte[] expected = hexToBytes(parts[5]);
            byte[] actual = SCrypt.generate(
                    plainPassword.getBytes(StandardCharsets.UTF_8),
                    salt,
                    n,
                    r,
                    p,
                    expected.length
            );
            return MessageDigest.isEqual(actual, expected);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static byte[] hexToBytes(String hex) {
        int len = hex.length();
        if (len % 2 != 0) {
            throw new IllegalArgumentException("Lungime hex invalidă");
        }
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            int hi = Character.digit(hex.charAt(i), 16);
            int lo = Character.digit(hex.charAt(i + 1), 16);
            if (hi == -1 || lo == -1) {
                throw new IllegalArgumentException("Caracter hex invalid");
            }
            data[i / 2] = (byte) ((hi << 4) + lo);
        }
        return data;
    }
}
