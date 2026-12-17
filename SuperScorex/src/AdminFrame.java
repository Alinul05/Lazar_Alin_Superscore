import org.bouncycastle.crypto.generators.SCrypt;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;

public class AdminFrame extends JFrame {

    private static final Color BG_DARK = new Color(15, 23, 42);
    private static final Color CARD_BG = new Color(30, 41, 59);
    private static final Color INPUT_BG = new Color(15, 23, 42);
    private static final Color BORDER_COLOR = new Color(51, 65, 85);
    private static final Color TEXT_PRIMARY = new Color(241, 245, 249);
    private static final Color TEXT_MUTED = new Color(148, 163, 184);
    private static final Color ACCENT = new Color(16, 185, 129);
    private static final Color DANGER = new Color(239, 68, 68);
    private static final Color BTN_NEUTRAL = new Color(51, 65, 85);
    private static final Color GOLD = new Color(250, 204, 21);
    private static final Color SILVER = new Color(203, 213, 225);
    private static final Color BRONZE = new Color(251, 146, 60);

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    private static final String[] DEFAULT_AWARDS = {
            "Gheata de Aur (Golden Boot)",
            "Cel mai bun jucător al sezonului (Player of the Season)",
            "Cel mai bun pasator (Playmaker Award)",
            "Mănușa de Aur (Golden Glove)",
            "Cel mai bun tânăr jucător (Young Player of the Season)",
            "Golul sezonului (Goal of the Season)",
            "Parada sezonului (Save of the Season)",
            "Jucătorul fair-play (Fair Play Award)",
            "Balonul de Aur (Ballon d'Or)"
    };

    private final String currentUsername;
    private final String currentRole;
    private final int currentLevel;

    private CardLayout cardLayout;
    private JPanel contentPanel;
    private final ArrayList<JButton> navButtons = new ArrayList<>();
    private boolean suppressFilterEvents = false;

    // 1. Echipe (Team)
    private DefaultTableModel teamsModel;
    private JTable teamsTable;
    private final ArrayList<Integer> teamRowStadiumIds = new ArrayList<>();
    private final ArrayList<Integer> teamRowSeasonIds = new ArrayList<>();
    private int selectedTeamId = -1;
    private JTextField teamNameField, teamPointsField, teamPosField, teamRatingField, teamXiField;
    private JComboBox<ComboItem> teamStadiumCombo, teamSeasonCombo;

    // 2. Top marcatori & Clasamente statistici (Players + Stats)
    private DefaultTableModel topScorersModel;
    private JTable topScorersTable;
    private JComboBox<String> rankingCategoryCombo, rankingLimitCombo;
    private JComboBox<ComboItem> statsPlayerCombo;
    private JTextField statsGamesField, statsGoalsField, statsAssistsField, statsCleanSheetsField;
    private final ArrayList<int[]> statsRowValues = new ArrayList<>();

    // 3. Trofee individuale (Individual_Awards)
    private DefaultTableModel awardsModel;
    private JTable awardsTable;
    private int selectedAwardId = -1;
    private final ArrayList<Integer> awardRowPlayerIds = new ArrayList<>();
    private final ArrayList<Integer> awardRowSeasonIds = new ArrayList<>();
    private JComboBox<ComboItem> awardSeasonFilterCombo;
    private JComboBox<String> awardNameCombo;
    private JComboBox<ComboItem> awardPlayerCombo, awardSeasonCombo;
    private JTextField awardValueField, awardNotesField;

    // 4. Transferuri (Transfers)
    private DefaultTableModel transfersModel;
    private JComboBox<ComboItem> transferPlayerCombo, transferTeamCombo, transferSeasonCombo;
    private JTextField transferDateField, transferSumField;

    // 5. Meciuri (Fixtures)
    private DefaultTableModel fixturesModel;
    private JTable fixturesTable;
    private JComboBox<ComboItem> fixtureSeasonCombo, fixtureHomeCombo, fixtureAwayCombo, fixtureRefCombo;
    private JTextField fixtureDateField, fixtureTimeField;

    // 6. Arbitri (Referee)
    private DefaultTableModel refModel;
    private JTable refTable;
    private int selectedRefId = -1;
    private JTextField refNameField, refMatchesField;
    private JComboBox<ComboItem> refChampCombo;

    // 7. Utilizatori (Users)
    private DefaultTableModel usersModel;
    private JTable usersTable;
    private JTextField userNameField;
    private JPasswordField userPassField;
    private JComboBox<String> userRoleCombo;

    private record ComboItem(int id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    public AdminFrame(String username, String role) {
        super("SuperScorex — Panou de administrare");
        this.currentUsername = username;
        this.currentRole = role.toLowerCase();
        this.currentLevel = roleLevel(this.currentRole);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1220, 740);
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);

        if (currentLevel < 2) {
            showWarning("Contul tău nu are drepturi de administrare.");
            dispose();
            new LoginFrame().setVisible(true);
            return;
        }

        buildUI();
        if (!navButtons.isEmpty()) {
            String firstKey = (String) navButtons.get(0).getClientProperty("cardKey");
            selectSection(firstKey);
        }
    }

    private static int roleLevel(String role) {
        return switch (role.toLowerCase()) {
            case "superadmin" -> 5;
            case "admin" -> 4;
            case "moderator" -> 3;
            case "editor" -> 2;
            case "user" -> 1;
            default -> 0;
        };
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(BG_DARK);

        root.add(buildTopBar(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setBackground(BG_DARK);
        body.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(CARD_BG);
        sidebar.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(14, 12, 14, 12)
        ));
        sidebar.setPreferredSize(new Dimension(216, 0));

        JLabel navTitle = new JLabel("SECȚIUNI");
        navTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        navTitle.setForeground(TEXT_MUTED);
        navTitle.setBorder(new EmptyBorder(0, 8, 10, 0));
        navTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(navTitle);

        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setOpaque(false);

        if (currentLevel >= 2) {
            addSection(sidebar, "TEAMS", "Echipe", buildTeamsPanel());
            addSection(sidebar, "TOP_SCORERS", "Top marcatori", buildTopScorersPanel());
            addSection(sidebar, "AWARDS", "Trofee individuale", buildAwardsPanel());
            addSection(sidebar, "TRANSFERS", "Transferuri", buildTransfersPanel());
        }
        if (currentLevel >= 3) {
            addSection(sidebar, "FIXTURES", "Meciuri", buildFixturesPanel());
        }
        if (currentLevel >= 4) {
            addSection(sidebar, "REFEREES", "Arbitri", buildRefereesPanel());
        }
        if (currentLevel >= 5) {
            addSection(sidebar, "USERS", "Utilizatori", buildUsersPanel());
        }

        sidebar.add(Box.createVerticalGlue());

        body.add(sidebar, BorderLayout.WEST);
        body.add(contentPanel, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);

        setContentPane(root);
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(CARD_BG);
        bar.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(12, 20, 12, 20)
        ));

        JLabel title = new JLabel("SuperScorex — Administrare campionat");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_PRIMARY);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);

        JLabel userLabel = new JLabel(currentUsername + "  [" + currentRole.toUpperCase() + "]");
        userLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        userLabel.setForeground(ACCENT);

        JButton logoutBtn = createStyledButton("Deconectare", BTN_NEUTRAL, TEXT_PRIMARY);
        logoutBtn.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });

        right.add(userLabel);
        right.add(logoutBtn);

        bar.add(title, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void addSection(JPanel sidebar, String key, String label, JPanel panel) {
        JButton btn = createStyledButton(label, CARD_BG, TEXT_PRIMARY);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setPreferredSize(new Dimension(190, 40));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.putClientProperty("cardKey", key);
        btn.addActionListener(e -> selectSection(key));

        navButtons.add(btn);
        sidebar.add(btn);
        sidebar.add(Box.createVerticalStrut(6));
        contentPanel.add(panel, key);
    }

    private void selectSection(String key) {
        cardLayout.show(contentPanel, key);
        for (JButton btn : navButtons) {
            boolean active = key.equals(btn.getClientProperty("cardKey"));
            btn.setBackground(active ? ACCENT : CARD_BG);
            btn.setForeground(active ? BG_DARK : TEXT_PRIMARY);
            btn.repaint();
        }
        switch (key) {
            case "TEAMS" -> loadTeams();
            case "TOP_SCORERS" -> loadTopScorers();
            case "AWARDS" -> loadAwards();
            case "TRANSFERS" -> loadTransfers();
            case "FIXTURES" -> loadFixtures();
            case "REFEREES" -> loadReferees();
            case "USERS" -> loadUsers();
        }
    }

    // ==================== 1. ECHIPE (Team) ====================

    private JPanel buildTeamsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        panel.add(buildSectionHeader("Administrare echipe (Team)"), BorderLayout.NORTH);

        teamsModel = new DefaultTableModel(
                new String[]{"ID", "Echipă", "Puncte", "Poziție", "Rating", "Stadion", "Sezon", "Starting XI"}, 0
        );
        teamsTable = new JTable(teamsModel);
        styleTable(teamsTable);
        teamsTable.getColumnModel().getColumn(0).setMaxWidth(55);
        teamsTable.getColumnModel().getColumn(2).setMaxWidth(70);
        teamsTable.getColumnModel().getColumn(3).setMaxWidth(70);
        teamsTable.getColumnModel().getColumn(4).setMaxWidth(70);
        teamsTable.getColumnModel().getColumn(6).setMaxWidth(70);

        teamsTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = teamsTable.getSelectedRow();
            if (row < 0) return;
            selectedTeamId = (int) teamsModel.getValueAt(row, 0);
            teamNameField.setText(String.valueOf(teamsModel.getValueAt(row, 1)));
            teamPointsField.setText(String.valueOf(teamsModel.getValueAt(row, 2)));
            teamPosField.setText(String.valueOf(teamsModel.getValueAt(row, 3)));
            teamRatingField.setText(String.valueOf(teamsModel.getValueAt(row, 4)));
            teamXiField.setText(String.valueOf(teamsModel.getValueAt(row, 7)));

            Integer stadiumId = teamRowStadiumIds.get(row);
            selectComboById(teamStadiumCombo, stadiumId != null ? stadiumId : -1);

            Integer seasonId = teamRowSeasonIds.get(row);
            selectComboById(teamSeasonCombo, seasonId != null ? seasonId : -1);
        });

        panel.add(wrapTable(teamsTable), BorderLayout.CENTER);

        JPanel form = createFormCard();
        GridBagConstraints g = baseGbc();

        teamNameField = createInput();
        teamPointsField = createInput();
        teamPosField = createInput();
        teamRatingField = createInput();
        teamStadiumCombo = new JComboBox<>();
        teamSeasonCombo = new JComboBox<>();
        styleCombo(teamStadiumCombo);
        styleCombo(teamSeasonCombo);
        teamXiField = createInput();

        addField(form, g, 0, 0, "Nume echipă", teamNameField, 1);
        addField(form, g, 1, 0, "Puncte", teamPointsField, 1);
        addField(form, g, 2, 0, "Poziție", teamPosField, 1);
        addField(form, g, 3, 0, "Rating", teamRatingField, 1);

        addField(form, g, 0, 1, "Stadion", teamStadiumCombo, 1);
        addField(form, g, 1, 1, "Sezon", teamSeasonCombo, 1);
        addField(form, g, 2, 1, "Starting XI", teamXiField, 2);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        JButton addBtn = createStyledButton("Adaugă echipă", ACCENT, BG_DARK);
        addBtn.addActionListener(e -> addTeam());
        JButton saveBtn = createStyledButton("Salvează modificările", BTN_NEUTRAL, TEXT_PRIMARY);
        saveBtn.addActionListener(e -> updateSelectedTeam());
        JButton clearBtn = createStyledButton("Golește formular", BTN_NEUTRAL, TEXT_PRIMARY);
        clearBtn.addActionListener(e -> clearTeamForm());
        JButton deleteBtn = createStyledButton("Șterge echipa selectată", DANGER, TEXT_PRIMARY);
        deleteBtn.addActionListener(e -> deleteSelectedTeam());

        btns.add(addBtn);
        btns.add(saveBtn);
        btns.add(clearBtn);
        btns.add(deleteBtn);

        g.gridx = 0;
        g.gridy = 4;
        g.gridwidth = 4;
        g.insets = new Insets(6, 4, 0, 4);
        form.add(btns, g);

        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private void clearTeamForm() {
        teamsTable.clearSelection();
        selectedTeamId = -1;
        teamNameField.setText("");
        teamPointsField.setText("0");
        teamPosField.setText(String.valueOf(teamsModel.getRowCount() + 1));
        teamRatingField.setText("75");
        teamXiField.setText("");
        if (teamStadiumCombo.getItemCount() > 0) teamStadiumCombo.setSelectedIndex(0);
        if (teamSeasonCombo.getItemCount() > 0) teamSeasonCombo.setSelectedIndex(0);
        teamNameField.requestFocusInWindow();
    }

    private void loadTeams() {
        String sql = """
                SELECT t.team_id, t.team_name, t.points, t.position, t.rating,
                       t.stadium_id, COALESCE(s.stadium_name, '-') AS stadium_name,
                       t.season_id, COALESCE(se.year, 0) AS season_year,
                       COALESCE(t.starting_xi, '') AS starting_xi
                FROM Team t
                LEFT JOIN Stadiums s ON s.id = t.stadium_id
                LEFT JOIN Season se ON se.season_id = t.season_id
                ORDER BY t.position ASC, t.points DESC, t.team_name ASC
                """;
        teamsModel.setRowCount(0);
        teamRowStadiumIds.clear();
        teamRowSeasonIds.clear();
        selectedTeamId = -1;

        try (Connection conn = DatabaseConfig.openConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int year = rs.getInt("season_year");
                    teamRowStadiumIds.add(rs.getObject("stadium_id", Integer.class));
                    teamRowSeasonIds.add(rs.getObject("season_id", Integer.class));
                    teamsModel.addRow(new Object[]{
                            rs.getInt("team_id"),
                            rs.getString("team_name"),
                            rs.getInt("points"),
                            rs.getInt("position"),
                            rs.getInt("rating"),
                            rs.getString("stadium_name"),
                            year > 0 ? String.valueOf(year) : "-",
                            rs.getString("starting_xi")
                    });
                }
            }

            teamStadiumCombo.removeAllItems();
            teamStadiumCombo.addItem(new ComboItem(-1, "(Fără stadion)"));
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, stadium_name FROM Stadiums ORDER BY stadium_name ASC");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    teamStadiumCombo.addItem(new ComboItem(rs.getInt(1), rs.getString(2)));
                }
            }

            teamSeasonCombo.removeAllItems();
            teamSeasonCombo.addItem(new ComboItem(-1, "(Fără sezon)"));
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT season_id, CONCAT('Sezon ', year) FROM Season ORDER BY year DESC");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    teamSeasonCombo.addItem(new ComboItem(rs.getInt(1), rs.getString(2)));
                }
            }

            teamNameField.setText("");
            teamPointsField.setText("0");
            teamPosField.setText(String.valueOf(teamsModel.getRowCount() + 1));
            teamRatingField.setText("75");
            teamXiField.setText("");
            if (teamSeasonCombo.getItemCount() > 1) teamSeasonCombo.setSelectedIndex(1);
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void addTeam() {
        String name = teamNameField.getText().trim();
        if (name.isEmpty()) {
            showWarning("Introdu numele echipei.");
            return;
        }
        int points, position, rating;
        try {
            points = Integer.parseInt(teamPointsField.getText().trim());
            position = Integer.parseInt(teamPosField.getText().trim());
            rating = Integer.parseInt(teamRatingField.getText().trim());
            if (points < 0 || position < 0 || rating < 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            showWarning("Punctele, poziția și ratingul trebuie să fie numere întregi >= 0.");
            return;
        }

        ComboItem stadium = (ComboItem) teamStadiumCombo.getSelectedItem();
        ComboItem season = (ComboItem) teamSeasonCombo.getSelectedItem();
        Integer stadiumId = (stadium != null && stadium.id() > 0) ? stadium.id() : null;
        Integer seasonId = (season != null && season.id() > 0) ? season.id() : null;
        String xi = teamXiField.getText().trim();

        try (Connection conn = DatabaseConfig.openConnection()) {
            boolean autoInc = isColumnAutoIncrement(conn, "Team", "team_id");
            String sql = autoInc
                    ? "INSERT INTO Team (team_name, points, position, rating, starting_xi, stadium_id, season_id, transfer_id) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, NULL)"
                    : "INSERT INTO Team (team_id, team_name, points, position, rating, starting_xi, stadium_id, season_id, transfer_id) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, NULL)";

            int nextId = 0;
            if (!autoInc) {
                try (PreparedStatement maxPs = conn.prepareStatement("SELECT COALESCE(MAX(team_id), 0) + 1 FROM Team");
                     ResultSet rs = maxPs.executeQuery()) {
                    nextId = rs.next() ? rs.getInt(1) : 1;
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                int idx = 1;
                if (!autoInc) ps.setInt(idx++, nextId);
                ps.setString(idx++, name);
                ps.setInt(idx++, points);
                ps.setInt(idx++, position);
                ps.setInt(idx++, rating);
                ps.setString(idx++, xi.isEmpty() ? null : xi);
                if (stadiumId != null) ps.setInt(idx++, stadiumId);
                else ps.setNull(idx++, Types.INTEGER);
                if (seasonId != null) ps.setInt(idx, seasonId);
                else ps.setNull(idx, Types.INTEGER);
                ps.executeUpdate();
            }

            showInfo("Echipa „" + name + "” a fost adăugată.");
            loadTeams();
        } catch (SQLException ex) {
            if (ex.getSQLState() != null && ex.getSQLState().startsWith("23")) {
                showWarning("Nu s-a putut adăuga echipa (verifică dacă stadionul/sezonul sunt obligatorii sau dacă numele există deja):\n"
                        + ex.getMessage());
            } else {
                showDbError(ex);
            }
        }
    }

    private void updateSelectedTeam() {
        if (selectedTeamId == -1) {
            showWarning("Selectează mai întâi o echipă din tabel.");
            return;
        }
        String name = teamNameField.getText().trim();
        if (name.isEmpty()) {
            showWarning("Numele echipei nu poate fi gol.");
            return;
        }
        int points, position, rating;
        try {
            points = Integer.parseInt(teamPointsField.getText().trim());
            position = Integer.parseInt(teamPosField.getText().trim());
            rating = Integer.parseInt(teamRatingField.getText().trim());
        } catch (NumberFormatException ex) {
            showWarning("Punctele, poziția și ratingul trebuie să fie numere întregi.");
            return;
        }

        ComboItem stadium = (ComboItem) teamStadiumCombo.getSelectedItem();
        ComboItem season = (ComboItem) teamSeasonCombo.getSelectedItem();
        Integer stadiumId = (stadium != null && stadium.id() > 0) ? stadium.id() : null;
        Integer seasonId = (season != null && season.id() > 0) ? season.id() : null;

        String sql = "UPDATE Team SET team_name = ?, points = ?, position = ?, rating = ?, "
                + "starting_xi = ?, stadium_id = ?, season_id = ? WHERE team_id = ?";
        try (Connection conn = DatabaseConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, points);
            ps.setInt(3, position);
            ps.setInt(4, rating);
            String xi = teamXiField.getText().trim();
            ps.setString(5, xi.isEmpty() ? null : xi);
            if (stadiumId != null) ps.setInt(6, stadiumId);
            else ps.setNull(6, Types.INTEGER);
            if (seasonId != null) ps.setInt(7, seasonId);
            else ps.setNull(7, Types.INTEGER);
            ps.setInt(8, selectedTeamId);
            ps.executeUpdate();
            showInfo("Datele echipei au fost actualizate.");
            loadTeams();
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void deleteSelectedTeam() {
        if (selectedTeamId == -1) {
            showWarning("Selectează mai întâi o echipă din tabel.");
            return;
        }
        String name = teamNameField.getText().trim();
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Ștergi echipa „" + name + "” (ID " + selectedTeamId + ")?",
                "Confirmare ștergere",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection conn = DatabaseConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM Team WHERE team_id = ?")) {
            ps.setInt(1, selectedTeamId);
            ps.executeUpdate();
            showInfo("Echipa a fost ștearsă.");
            loadTeams();
        } catch (SQLException ex) {
            if (ex.getSQLState() != null && ex.getSQLState().startsWith("23")) {
                showWarning("Nu poți șterge această echipă deoarece are jucători, meciuri sau staff asociat.");
            } else {
                showDbError(ex);
            }
        }
    }

    // ==================== 2. TOP MARCATORI & STATISTICI ====================

    private JPanel buildTopScorersPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setOpaque(false);
        JLabel title = new JLabel("Top marcatori & Clasamente jucători");
        title.setFont(new Font("Segoe UI", Font.BOLD, 17));
        title.setForeground(TEXT_PRIMARY);
        topBar.add(title, BorderLayout.WEST);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);

        JLabel catLbl = new JLabel("Categorie:");
        catLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        catLbl.setForeground(TEXT_MUTED);
        rankingCategoryCombo = new JComboBox<>(new String[]{
                "Top marcatori (Goluri)",
                "Top pasatori (Pase decisive)",
                "Top G+A (Goluri + Pase)",
                "Top Clean Sheets (Portari)"
        });
        styleCombo(rankingCategoryCombo);
        rankingCategoryCombo.setPreferredSize(new Dimension(225, 32));
        rankingCategoryCombo.addActionListener(e -> {
            if (!suppressFilterEvents) loadTopScorers();
        });

        rankingLimitCombo = new JComboBox<>(new String[]{"Top 10", "Top 20", "Toți jucătorii"});
        styleCombo(rankingLimitCombo);
        rankingLimitCombo.setPreferredSize(new Dimension(130, 32));
        rankingLimitCombo.addActionListener(e -> {
            if (!suppressFilterEvents) loadTopScorers();
        });

        filters.add(catLbl);
        filters.add(rankingCategoryCombo);
        filters.add(rankingLimitCombo);
        topBar.add(filters, BorderLayout.EAST);

        panel.add(topBar, BorderLayout.NORTH);

        topScorersModel = new DefaultTableModel(
                new String[]{"#", "ID", "Jucător", "Poziție", "Echipă", "Meciuri", "Goluri", "Pase", "G+A", "Clean Sheets", "Goluri/Meci"}, 0
        );
        topScorersTable = new JTable(topScorersModel);
        styleTable(topScorersTable);
        topScorersTable.getColumnModel().getColumn(0).setMaxWidth(45);
        topScorersTable.getColumnModel().getColumn(1).setMaxWidth(50);
        topScorersTable.getColumnModel().getColumn(5).setMaxWidth(70);
        topScorersTable.getColumnModel().getColumn(6).setMaxWidth(65);
        topScorersTable.getColumnModel().getColumn(7).setMaxWidth(65);
        topScorersTable.getColumnModel().getColumn(8).setMaxWidth(65);
        topScorersTable.getColumnModel().getColumn(9).setMaxWidth(95);
        topScorersTable.getColumnModel().getColumn(10).setMaxWidth(90);

        // Podium highlight pe coloana #
        topScorersTable.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column
            ) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        tbl, value, isSelected, hasFocus, row, column
                );
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
                if (!isSelected) {
                    lbl.setBackground(INPUT_BG);
                    int rank = (value instanceof Integer r) ? r : 99;
                    lbl.setForeground(switch (rank) {
                        case 1 -> GOLD;
                        case 2 -> SILVER;
                        case 3 -> BRONZE;
                        default -> TEXT_MUTED;
                    });
                } else {
                    lbl.setBackground(ACCENT);
                    lbl.setForeground(BG_DARK);
                }
                return lbl;
            }
        });

        topScorersTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = topScorersTable.getSelectedRow();
            if (row < 0) return;
            int playerId = (int) topScorersModel.getValueAt(row, 1);
            int[] vals = statsRowValues.get(row);
            suppressFilterEvents = true;
            try {
                selectComboById(statsPlayerCombo, playerId);
            } finally {
                suppressFilterEvents = false;
            }
            statsGamesField.setText(String.valueOf(vals[0]));
            statsGoalsField.setText(String.valueOf(vals[1]));
            statsAssistsField.setText(String.valueOf(vals[2]));
            statsCleanSheetsField.setText(String.valueOf(vals[3]));
        });

        panel.add(wrapTable(topScorersTable), BorderLayout.CENTER);

        JPanel form = createFormCard();
        GridBagConstraints g = baseGbc();

        statsPlayerCombo = new JComboBox<>();
        styleCombo(statsPlayerCombo);
        statsPlayerCombo.addActionListener(e -> {
            if (!suppressFilterEvents) loadSinglePlayerStats();
        });
        statsGamesField = createInput();
        statsGoalsField = createInput();
        statsAssistsField = createInput();
        statsCleanSheetsField = createInput();

        addField(form, g, 0, 0, "Jucător (selectează sau dă click în tabel)", statsPlayerCombo, 2);
        addField(form, g, 2, 0, "Meciuri jucate", statsGamesField, 1);
        addField(form, g, 0, 1, "Goluri", statsGoalsField, 1);
        addField(form, g, 1, 1, "Pase decisive", statsAssistsField, 1);
        addField(form, g, 2, 1, "Clean Sheets", statsCleanSheetsField, 1);

        JButton saveStatsBtn = createStyledButton("Salvează statisticile", ACCENT, BG_DARK);
        saveStatsBtn.addActionListener(e -> savePlayerStats());
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        btns.add(saveStatsBtn);

        g.gridx = 0;
        g.gridy = 4;
        g.gridwidth = 3;
        g.insets = new Insets(6, 4, 0, 4);
        form.add(btns, g);

        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private void loadTopScorers() {
        String category = (String) rankingCategoryCombo.getSelectedItem();
        String orderBy;
        if ("Top pasatori (Pase decisive)".equals(category)) {
            orderBy = "COALESCE(s.assists, 0) DESC, COALESCE(s.goals, 0) DESC, COALESCE(p.games_played, 0) ASC, p.player_name ASC";
        } else if ("Top G+A (Goluri + Pase)".equals(category)) {
            orderBy = "(COALESCE(s.goals, 0) + COALESCE(s.assists, 0)) DESC, COALESCE(s.goals, 0) DESC, p.player_name ASC";
        } else if ("Top Clean Sheets (Portari)".equals(category)) {
            orderBy = "COALESCE(s.clean_sheets, 0) DESC, COALESCE(p.games_played, 0) ASC, p.player_name ASC";
        } else {
            orderBy = "COALESCE(s.goals, 0) DESC, COALESCE(s.assists, 0) DESC, COALESCE(p.games_played, 0) ASC, p.player_name ASC";
        }

        String limitChoice = (String) rankingLimitCombo.getSelectedItem();
        String limitClause = "";
        if ("Top 10".equals(limitChoice)) limitClause = " LIMIT 10";
        else if ("Top 20".equals(limitChoice)) limitClause = " LIMIT 20";

        String sql = "SELECT p.player_id, p.player_name, "
                + "COALESCE(pp.position, '-') AS pos_name, "
                + "COALESCE(t.team_name, '-') AS team_name, "
                + "COALESCE(p.games_played, 0) AS games_played, "
                + "COALESCE(s.goals, 0) AS goals, "
                + "COALESCE(s.assists, 0) AS assists, "
                + "COALESCE(s.clean_sheets, 0) AS clean_sheets "
                + "FROM Players p "
                + "LEFT JOIN Stats s ON s.player_id = p.player_id "
                + "LEFT JOIN Team t ON t.team_id = p.team_id "
                + "LEFT JOIN Player_Positions pp ON pp.player_position_id = p.player_position "
                + "ORDER BY " + orderBy + limitClause;

        topScorersModel.setRowCount(0);
        statsRowValues.clear();

        ComboItem prevPlayer = (ComboItem) statsPlayerCombo.getSelectedItem();
        int prevPlayerId = prevPlayer != null ? prevPlayer.id() : -1;

        try (Connection conn = DatabaseConfig.openConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                int rank = 1;
                while (rs.next()) {
                    int games = rs.getInt("games_played");
                    int goals = rs.getInt("goals");
                    int assists = rs.getInt("assists");
                    int cs = rs.getInt("clean_sheets");
                    String ratio = games > 0 ? String.format("%.2f", (double) goals / games) : "0.00";
                    statsRowValues.add(new int[]{games, goals, assists, cs});
                    topScorersModel.addRow(new Object[]{
                            rank++,
                            rs.getInt("player_id"),
                            rs.getString("player_name"),
                            rs.getString("pos_name"),
                            rs.getString("team_name"),
                            games,
                            goals,
                            assists,
                            goals + assists,
                            cs,
                            ratio
                    });
                }
            }

            suppressFilterEvents = true;
            try {
                fillCombo(conn, statsPlayerCombo,
                        "SELECT p.player_id, CONCAT(p.player_name, ' (', COALESCE(t.team_name, '-'), ')') "
                                + "FROM Players p LEFT JOIN Team t ON t.team_id = p.team_id ORDER BY p.player_name ASC");
                if (prevPlayerId > 0) selectComboById(statsPlayerCombo, prevPlayerId);
            } finally {
                suppressFilterEvents = false;
            }
            loadSinglePlayerStats();
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void loadSinglePlayerStats() {
        ComboItem selected = (ComboItem) statsPlayerCombo.getSelectedItem();
        if (selected == null) return;
        String sql = "SELECT COALESCE(p.games_played, 0), COALESCE(s.goals, 0), "
                + "COALESCE(s.assists, 0), COALESCE(s.clean_sheets, 0) "
                + "FROM Players p LEFT JOIN Stats s ON s.player_id = p.player_id "
                + "WHERE p.player_id = ?";
        try (Connection conn = DatabaseConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, selected.id());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    statsGamesField.setText(String.valueOf(rs.getInt(1)));
                    statsGoalsField.setText(String.valueOf(rs.getInt(2)));
                    statsAssistsField.setText(String.valueOf(rs.getInt(3)));
                    statsCleanSheetsField.setText(String.valueOf(rs.getInt(4)));
                }
            }
        } catch (SQLException ignored) {
        }
    }

    private void savePlayerStats() {
        ComboItem player = (ComboItem) statsPlayerCombo.getSelectedItem();
        if (player == null) {
            showWarning("Selectează mai întâi un jucător.");
            return;
        }
        int games, goals, assists, cs;
        try {
            games = Integer.parseInt(statsGamesField.getText().trim());
            goals = Integer.parseInt(statsGoalsField.getText().trim());
            assists = Integer.parseInt(statsAssistsField.getText().trim());
            cs = Integer.parseInt(statsCleanSheetsField.getText().trim());
            if (games < 0 || goals < 0 || assists < 0 || cs < 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            showWarning("Statisticile trebuie să fie numere întregi >= 0.");
            return;
        }

        String updatePlayer = "UPDATE Players SET games_played = ? WHERE player_id = ?";
        String upsertStats = "INSERT INTO Stats (player_id, goals, assists, clean_sheets) VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE goals = VALUES(goals), assists = VALUES(assists), clean_sheets = VALUES(clean_sheets)";

        try (Connection conn = DatabaseConfig.openConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(updatePlayer)) {
                    ps.setInt(1, games);
                    ps.setInt(2, player.id());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(upsertStats)) {
                    ps.setInt(1, player.id());
                    ps.setInt(2, goals);
                    ps.setInt(3, assists);
                    ps.setInt(4, cs);
                    ps.executeUpdate();
                }
                conn.commit();
                showInfo("Statistici salvate pentru " + player.label() + ".");
                loadTopScorers();
            } catch (SQLException ex) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
            }
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    // ==================== 3. TROFEE INDIVIDUALE (Individual_Awards) ====================

    private JPanel buildAwardsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setOpaque(false);
        JLabel title = new JLabel("Câștigătorii trofeelor individuale");
        title.setFont(new Font("Segoe UI", Font.BOLD, 17));
        title.setForeground(TEXT_PRIMARY);
        topBar.add(title, BorderLayout.WEST);

        JPanel filterBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterBox.setOpaque(false);
        JLabel fLbl = new JLabel("Filtrează sezon:");
        fLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        fLbl.setForeground(TEXT_MUTED);
        awardSeasonFilterCombo = new JComboBox<>();
        styleCombo(awardSeasonFilterCombo);
        awardSeasonFilterCombo.setPreferredSize(new Dimension(160, 32));
        awardSeasonFilterCombo.addActionListener(e -> {
            if (!suppressFilterEvents) loadAwards();
        });
        filterBox.add(fLbl);
        filterBox.add(awardSeasonFilterCombo);
        topBar.add(filterBox, BorderLayout.EAST);

        panel.add(topBar, BorderLayout.NORTH);

        awardsModel = new DefaultTableModel(
                new String[]{"ID", "Sezon", "Trofeu", "Câștigător", "Echipă", "Performanță", "Mențiuni"}, 0
        );
        awardsTable = new JTable(awardsModel);
        styleTable(awardsTable);
        awardsTable.getColumnModel().getColumn(0).setMaxWidth(50);
        awardsTable.getColumnModel().getColumn(1).setMaxWidth(75);

        awardsTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = awardsTable.getSelectedRow();
            if (row < 0) return;
            selectedAwardId = (int) awardsModel.getValueAt(row, 0);
            awardNameCombo.setSelectedItem(String.valueOf(awardsModel.getValueAt(row, 2)));
            awardValueField.setText(String.valueOf(awardsModel.getValueAt(row, 5)));
            awardNotesField.setText(String.valueOf(awardsModel.getValueAt(row, 6)));
            selectComboById(awardPlayerCombo, awardRowPlayerIds.get(row));
            selectComboById(awardSeasonCombo, awardRowSeasonIds.get(row));
        });

        panel.add(wrapTable(awardsTable), BorderLayout.CENTER);

        JPanel form = createFormCard();
        GridBagConstraints g = baseGbc();

        awardNameCombo = new JComboBox<>(DEFAULT_AWARDS);
        awardNameCombo.setEditable(true);
        styleCombo(awardNameCombo);

        awardPlayerCombo = new JComboBox<>();
        awardSeasonCombo = new JComboBox<>();
        styleCombo(awardPlayerCombo);
        styleCombo(awardSeasonCombo);

        awardValueField = createInput();
        awardNotesField = createInput();

        addField(form, g, 0, 0, "Trofeu (poți scrie și unul personalizat)", awardNameCombo, 2);
        addField(form, g, 2, 0, "Sezon", awardSeasonCombo, 1);
        addField(form, g, 0, 1, "Câștigător (Jucător)", awardPlayerCombo, 1);
        addField(form, g, 1, 1, "Performanță (ex: 27 goluri)", awardValueField, 1);
        addField(form, g, 2, 1, "Mențiuni", awardNotesField, 1);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        JButton saveBtn = createStyledButton("Acordă / Salvează trofeu", ACCENT, BG_DARK);
        saveBtn.addActionListener(e -> saveAward(false));
        JButton updateBtn = createStyledButton("Actualizează selectatul", BTN_NEUTRAL, TEXT_PRIMARY);
        updateBtn.addActionListener(e -> saveAward(true));
        JButton autoBtn = createStyledButton("Auto-calculează din statistici", new Color(234, 179, 8), BG_DARK);
        autoBtn.addActionListener(e -> autoGenerateAwardsFromStats());
        JButton deleteBtn = createStyledButton("Șterge selectatul", DANGER, TEXT_PRIMARY);
        deleteBtn.addActionListener(e -> deleteSelectedAward());

        btns.add(saveBtn);
        btns.add(updateBtn);
        btns.add(autoBtn);
        btns.add(deleteBtn);

        g.gridx = 0;
        g.gridy = 4;
        g.gridwidth = 3;
        g.insets = new Insets(6, 4, 0, 4);
        form.add(btns, g);

        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private void ensureAwardsTable(Connection conn) throws SQLException {
        String createSql = """
                CREATE TABLE IF NOT EXISTS Individual_Awards (
                    award_id INT AUTO_INCREMENT PRIMARY KEY,
                    award_name VARCHAR(100) NOT NULL,
                    player_id INT NOT NULL,
                    season_id INT NOT NULL,
                    stat_value VARCHAR(80) DEFAULT NULL,
                    notes VARCHAR(255) DEFAULT NULL,
                    UNIQUE KEY uq_award_season (award_name, season_id),
                    CONSTRAINT fk_awards_player FOREIGN KEY (player_id) REFERENCES Players(player_id) ON DELETE CASCADE,
                    CONSTRAINT fk_awards_season FOREIGN KEY (season_id) REFERENCES Season(season_id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """;
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(createSql);
        } catch (SQLException ex) {
            // Fallback in case existing FK columns have different signedness/type
            if (ex.getErrorCode() == 1005 || (ex.getMessage() != null && ex.getMessage().contains("errno: 150"))) {
                String fallbackSql = """
                        CREATE TABLE IF NOT EXISTS Individual_Awards (
                            award_id INT AUTO_INCREMENT PRIMARY KEY,
                            award_name VARCHAR(100) NOT NULL,
                            player_id INT NOT NULL,
                            season_id INT NOT NULL,
                            stat_value VARCHAR(80) DEFAULT NULL,
                            notes VARCHAR(255) DEFAULT NULL,
                            UNIQUE KEY uq_award_season (award_name, season_id),
                            INDEX idx_awards_player (player_id),
                            INDEX idx_awards_season (season_id)
                        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                        """;
                try (Statement st = conn.createStatement()) {
                    st.executeUpdate(fallbackSql);
                }
            } else {
                throw ex;
            }
        }
    }

    private void loadAwards() {
        ComboItem prevFilter = (ComboItem) awardSeasonFilterCombo.getSelectedItem();
        int filterSeasonId = prevFilter != null ? prevFilter.id() : -1;

        awardsModel.setRowCount(0);
        awardRowPlayerIds.clear();
        awardRowSeasonIds.clear();
        selectedAwardId = -1;

        try (Connection conn = DatabaseConfig.openConnection()) {
            ensureAwardsTable(conn);

            String sql = "SELECT ia.award_id, ia.season_id, se.year, ia.award_name, "
                    + "ia.player_id, p.player_name, COALESCE(t.team_name, '-') AS team_name, "
                    + "COALESCE(ia.stat_value, '') AS stat_value, COALESCE(ia.notes, '') AS notes "
                    + "FROM Individual_Awards ia "
                    + "JOIN Players p ON p.player_id = ia.player_id "
                    + "LEFT JOIN Team t ON t.team_id = p.team_id "
                    + "JOIN Season se ON se.season_id = ia.season_id "
                    + (filterSeasonId > 0 ? "WHERE ia.season_id = ? " : "")
                    + "ORDER BY se.year DESC, ia.award_name ASC";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (filterSeasonId > 0) ps.setInt(1, filterSeasonId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        awardRowPlayerIds.add(rs.getInt("player_id"));
                        awardRowSeasonIds.add(rs.getInt("season_id"));
                        awardsModel.addRow(new Object[]{
                                rs.getInt("award_id"),
                                rs.getInt("year"),
                                rs.getString("award_name"),
                                rs.getString("player_name"),
                                rs.getString("team_name"),
                                rs.getString("stat_value"),
                                rs.getString("notes")
                        });
                    }
                }
            }

            suppressFilterEvents = true;
            try {
                awardSeasonFilterCombo.removeAllItems();
                awardSeasonFilterCombo.addItem(new ComboItem(-1, "Toate sezoanele"));
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT season_id, CONCAT('Sezon ', year) FROM Season ORDER BY year DESC");
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        awardSeasonFilterCombo.addItem(new ComboItem(rs.getInt(1), rs.getString(2)));
                    }
                }
                selectComboById(awardSeasonFilterCombo, filterSeasonId);

                ComboItem prevSeason = (ComboItem) awardSeasonCombo.getSelectedItem();
                int prevSeasonId = prevSeason != null ? prevSeason.id() : -1;
                fillCombo(conn, awardSeasonCombo, "SELECT season_id, CONCAT('Sezon ', year) FROM Season ORDER BY year DESC");
                if (prevSeasonId > 0) selectComboById(awardSeasonCombo, prevSeasonId);

                ComboItem prevPlayer = (ComboItem) awardPlayerCombo.getSelectedItem();
                int prevPlayerId = prevPlayer != null ? prevPlayer.id() : -1;
                fillCombo(conn, awardPlayerCombo,
                        "SELECT p.player_id, CONCAT(p.player_name, ' (', COALESCE(t.team_name, '-'), ')') "
                                + "FROM Players p LEFT JOIN Team t ON t.team_id = p.team_id ORDER BY p.player_name ASC");
                if (prevPlayerId > 0) selectComboById(awardPlayerCombo, prevPlayerId);
            } finally {
                suppressFilterEvents = false;
            }
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void saveAward(boolean isUpdate) {
        if (isUpdate && selectedAwardId == -1) {
            showWarning("Selectează mai întâi un trofeu din tabel.");
            return;
        }
        Object rawName = awardNameCombo.isEditable()
                ? awardNameCombo.getEditor().getItem()
                : awardNameCombo.getSelectedItem();
        String awardName = rawName != null ? rawName.toString().trim() : "";
        ComboItem player = (ComboItem) awardPlayerCombo.getSelectedItem();
        ComboItem season = (ComboItem) awardSeasonCombo.getSelectedItem();
        if (awardName.isEmpty() || player == null || season == null) {
            showWarning("Completează numele trofeului, câștigătorul și sezonul.");
            return;
        }

        String statVal = awardValueField.getText().trim();
        String notes = awardNotesField.getText().trim();

        try (Connection conn = DatabaseConfig.openConnection()) {
            ensureAwardsTable(conn);
            if (isUpdate) {
                String sql = "UPDATE Individual_Awards SET award_name = ?, player_id = ?, season_id = ?, "
                        + "stat_value = ?, notes = ? WHERE award_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, awardName);
                    ps.setInt(2, player.id());
                    ps.setInt(3, season.id());
                    ps.setString(4, statVal.isEmpty() ? null : statVal);
                    ps.setString(5, notes.isEmpty() ? null : notes);
                    ps.setInt(6, selectedAwardId);
                    ps.executeUpdate();
                }
                showInfo("Trofeul a fost actualizat.");
            } else {
                String sql = "INSERT INTO Individual_Awards (award_name, player_id, season_id, stat_value, notes) "
                        + "VALUES (?, ?, ?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE player_id = VALUES(player_id), "
                        + "stat_value = VALUES(stat_value), notes = VALUES(notes)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, awardName);
                    ps.setInt(2, player.id());
                    ps.setInt(3, season.id());
                    ps.setString(4, statVal.isEmpty() ? null : statVal);
                    ps.setString(5, notes.isEmpty() ? null : notes);
                    ps.executeUpdate();
                }
                showInfo("Trofeul „" + awardName + "” a fost salvat pentru " + season.label() + ".");
            }
            awardValueField.setText("");
            awardNotesField.setText("");
            loadAwards();
        } catch (SQLException ex) {
            if (ex.getSQLState() != null && ex.getSQLState().startsWith("23")) {
                showWarning("Există deja un câștigător pentru acest trofeu în sezonul ales.");
            } else {
                showDbError(ex);
            }
        }
    }

    private void autoGenerateAwardsFromStats() {
        ComboItem season = (ComboItem) awardSeasonCombo.getSelectedItem();
        if (season == null) {
            showWarning("Selectează mai întâi sezonul în câmpul „Sezon” din formular.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Calculez și salvez automat câștigătorii pentru " + season.label()
                        + "\n(Gheata de Aur, Pasator, Mănușa de Aur, Cel mai bun jucător, Tânăr jucător)?",
                "Auto-calculare trofee",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        String upsertSql = "INSERT INTO Individual_Awards (award_name, player_id, season_id, stat_value, notes) "
                + "VALUES (?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE player_id = VALUES(player_id), "
                + "stat_value = VALUES(stat_value), notes = VALUES(notes)";

        StringBuilder summary = new StringBuilder();
        int count = 0;

        try (Connection conn = DatabaseConfig.openConnection()) {
            ensureAwardsTable(conn);

            count += assignTopAward(conn, upsertSql, season.id(),
                    "Gheata de Aur (Golden Boot)",
                    "SELECT p.player_id, p.player_name, s.goals AS val "
                            + "FROM Stats s JOIN Players p ON p.player_id = s.player_id "
                            + "WHERE s.goals > 0 ORDER BY s.goals DESC, s.assists DESC, p.games_played ASC LIMIT 1",
                    " goluri", "Calculat automat după goluri", summary);

            count += assignTopAward(conn, upsertSql, season.id(),
                    "Cel mai bun pasator (Playmaker Award)",
                    "SELECT p.player_id, p.player_name, s.assists AS val "
                            + "FROM Stats s JOIN Players p ON p.player_id = s.player_id "
                            + "WHERE s.assists > 0 ORDER BY s.assists DESC, s.goals DESC, p.games_played ASC LIMIT 1",
                    " pase decisive", "Calculat automat după pase decisive", summary);

            count += assignTopAward(conn, upsertSql, season.id(),
                    "Mănușa de Aur (Golden Glove)",
                    "SELECT p.player_id, p.player_name, s.clean_sheets AS val "
                            + "FROM Stats s JOIN Players p ON p.player_id = s.player_id "
                            + "WHERE s.clean_sheets > 0 ORDER BY s.clean_sheets DESC, p.games_played ASC LIMIT 1",
                    " meciuri fără gol primit", "Calculat automat după clean sheets", summary);

            count += assignTopAward(conn, upsertSql, season.id(),
                    "Cel mai bun jucător al sezonului (Player of the Season)",
                    "SELECT p.player_id, p.player_name, (s.goals + s.assists) AS val "
                            + "FROM Stats s JOIN Players p ON p.player_id = s.player_id "
                            + "WHERE (s.goals + s.assists) > 0 ORDER BY (s.goals + s.assists) DESC, s.goals DESC, p.games_played ASC LIMIT 1",
                    " contribuții G+A", "Calculat automat după G+A", summary);

            count += assignTopAward(conn, upsertSql, season.id(),
                    "Cel mai bun tânăr jucător (Young Player of the Season)",
                    "SELECT p.player_id, p.player_name, (s.goals + s.assists) AS val "
                            + "FROM Stats s JOIN Players p ON p.player_id = s.player_id "
                            + "WHERE p.age IS NOT NULL AND p.age <= 23 AND (s.goals + s.assists) > 0 "
                            + "ORDER BY (s.goals + s.assists) DESC, s.goals DESC, p.age ASC LIMIT 1",
                    " contribuții G+A (U23)", "Calculat automat pentru jucători ≤ 23 ani", summary);

            if (count == 0) {
                showWarning("Nu există statistici (> 0) în tabela Stats pentru a calcula câștigătorii.");
            } else {
                showInfo("S-au actualizat " + count + " trofee pentru " + season.label() + ":\n\n" + summary);
            }
            loadAwards();
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private int assignTopAward(
            Connection conn,
            String upsertSql,
            int seasonId,
            String awardName,
            String selectTopSql,
            String suffix,
            String notes,
            StringBuilder summary
    ) throws SQLException {
        try (PreparedStatement sel = conn.prepareStatement(selectTopSql);
             ResultSet rs = sel.executeQuery()) {
            if (!rs.next()) return 0;
            int playerId = rs.getInt("player_id");
            String playerName = rs.getString("player_name");
            int val = rs.getInt("val");
            String statText = val + suffix;
            try (PreparedStatement up = conn.prepareStatement(upsertSql)) {
                up.setString(1, awardName);
                up.setInt(2, playerId);
                up.setInt(3, seasonId);
                up.setString(4, statText);
                up.setString(5, notes);
                up.executeUpdate();
            }
            summary.append("• ").append(awardName).append(": ").append(playerName)
                    .append(" (").append(statText).append(")\n");
            return 1;
        }
    }

    private void deleteSelectedAward() {
        if (selectedAwardId == -1) {
            showWarning("Selectează mai întâi un trofeu din tabel.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this, "Ștergi trofeul selectat (ID " + selectedAwardId + ")?", "Confirmare", JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection conn = DatabaseConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM Individual_Awards WHERE award_id = ?")) {
            ps.setInt(1, selectedAwardId);
            ps.executeUpdate();
            loadAwards();
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    // ==================== 4. TRANSFERURI (Transfers) ====================

    private JPanel buildTransfersPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        panel.add(buildSectionHeader("Administrare transferuri (Transfers + Players + Team)"), BorderLayout.NORTH);

        transfersModel = new DefaultTableModel(
                new String[]{"ID", "Data", "Jucător", "Echipă actuală", "Sumă (EUR)", "Sezon"}, 0
        );
        JTable table = new JTable(transfersModel);
        styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(55);
        panel.add(wrapTable(table), BorderLayout.CENTER);

        JPanel form = createFormCard();
        GridBagConstraints g = baseGbc();

        transferPlayerCombo = new JComboBox<>();
        transferTeamCombo = new JComboBox<>();
        transferSeasonCombo = new JComboBox<>();
        styleCombo(transferPlayerCombo);
        styleCombo(transferTeamCombo);
        styleCombo(transferSeasonCombo);

        transferDateField = createInput();
        transferDateField.setText(LocalDate.now().toString());
        transferSumField = createInput();

        addField(form, g, 0, 0, "Jucător", transferPlayerCombo, 1);
        addField(form, g, 1, 0, "Echipă nouă", transferTeamCombo, 1);
        addField(form, g, 2, 0, "Sezon", transferSeasonCombo, 1);
        addField(form, g, 0, 1, "Data (YYYY-MM-DD)", transferDateField, 1);
        addField(form, g, 1, 1, "Sumă transfer (EUR)", transferSumField, 1);

        JButton addBtn = createStyledButton("Înregistrează transfer", ACCENT, BG_DARK);
        addBtn.addActionListener(e -> registerTransfer());
        addButtonCell(form, g, 2, 1, addBtn);

        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private void loadTransfers() {
        String sql = """
                SELECT tr.id, tr.date, p.player_name,
                       COALESCE(t.team_name, '-') AS team_name,
                       tr.transfer_sum, s.year
                FROM Transfers tr
                JOIN Players p ON p.player_id = tr.player_id
                LEFT JOIN Team t ON t.team_id = p.team_id
                JOIN Season s ON s.season_id = tr.season_id
                ORDER BY tr.date DESC, tr.id DESC
                """;
        transfersModel.setRowCount(0);
        try (Connection conn = DatabaseConfig.openConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date d = rs.getDate("date");
                    transfersModel.addRow(new Object[]{
                            rs.getInt("id"),
                            d != null ? d.toString() : "-",
                            rs.getString("player_name"),
                            rs.getString("team_name"),
                            rs.getLong("transfer_sum"),
                            rs.getInt("year")
                    });
                }
            }
            fillCombo(conn, transferPlayerCombo,
                    "SELECT p.player_id, CONCAT(p.player_name, ' (', COALESCE(t.team_name, '-'), ')') "
                            + "FROM Players p LEFT JOIN Team t ON t.team_id = p.team_id ORDER BY p.player_name ASC");
            fillCombo(conn, transferTeamCombo,
                    "SELECT team_id, team_name FROM Team ORDER BY team_name ASC");
            fillCombo(conn, transferSeasonCombo,
                    "SELECT season_id, CONCAT('Sezon ', year) FROM Season ORDER BY year DESC");
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void registerTransfer() {
        ComboItem player = (ComboItem) transferPlayerCombo.getSelectedItem();
        ComboItem newTeam = (ComboItem) transferTeamCombo.getSelectedItem();
        ComboItem season = (ComboItem) transferSeasonCombo.getSelectedItem();
        if (player == null || newTeam == null || season == null) {
            showWarning("Selectează jucătorul, echipa nouă și sezonul.");
            return;
        }

        LocalDate date;
        long sum;
        try {
            date = LocalDate.parse(transferDateField.getText().trim());
        } catch (DateTimeParseException ex) {
            showWarning("Data trebuie să fie în formatul YYYY-MM-DD.");
            return;
        }
        try {
            sum = Long.parseLong(transferSumField.getText().trim());
            if (sum < 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            showWarning("Suma trebuie să fie un număr întreg pozitiv sau 0.");
            return;
        }

        String insertTransfer = "INSERT INTO Transfers (player_id, date, transfer_sum, season_id) VALUES (?, ?, ?, ?)";
        String movePlayer = "UPDATE Players SET team_id = ? WHERE player_id = ?";
        String updateTeam = "UPDATE Team SET transfer_id = ? WHERE team_id = ?";

        try (Connection conn = DatabaseConfig.openConnection()) {
            conn.setAutoCommit(false);
            try {
                int transferId;
                try (PreparedStatement ps = conn.prepareStatement(insertTransfer, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, player.id());
                    ps.setDate(2, Date.valueOf(date));
                    ps.setLong(3, sum);
                    ps.setInt(4, season.id());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Nu s-a generat id-ul transferului.");
                        transferId = keys.getInt(1);
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(movePlayer)) {
                    ps.setInt(1, newTeam.id());
                    ps.setInt(2, player.id());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(updateTeam)) {
                    ps.setInt(1, transferId);
                    ps.setInt(2, newTeam.id());
                    ps.executeUpdate();
                }
                conn.commit();
                transferSumField.setText("");
                showInfo("Transfer înregistrat cu id=" + transferId + ". Jucătorul a fost mutat la " + newTeam.label() + ".");
                loadTransfers();
            } catch (SQLException ex) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
            }
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    // ==================== 5. MECIURI (Fixtures) ====================

    private JPanel buildFixturesPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        panel.add(buildSectionHeader("Programare meciuri (Fixtures)"), BorderLayout.NORTH);

        fixturesModel = new DefaultTableModel(
                new String[]{"ID", "Data", "Ora", "Gazdă", "Oaspete", "Stadion", "Arbitru"}, 0
        );
        fixturesTable = new JTable(fixturesModel);
        styleTable(fixturesTable);
        fixturesTable.getColumnModel().getColumn(0).setMaxWidth(55);
        panel.add(wrapTable(fixturesTable), BorderLayout.CENTER);

        JPanel form = createFormCard();
        GridBagConstraints g = baseGbc();

        fixtureDateField = createInput();
        fixtureDateField.setText(LocalDate.now().toString());
        fixtureTimeField = createInput();
        fixtureTimeField.setText("16:30:00");

        fixtureSeasonCombo = new JComboBox<>();
        fixtureHomeCombo = new JComboBox<>();
        fixtureAwayCombo = new JComboBox<>();
        fixtureRefCombo = new JComboBox<>();
        styleCombo(fixtureSeasonCombo);
        styleCombo(fixtureHomeCombo);
        styleCombo(fixtureAwayCombo);
        styleCombo(fixtureRefCombo);

        addField(form, g, 0, 0, "Data (YYYY-MM-DD)", fixtureDateField, 1);
        addField(form, g, 1, 0, "Ora (HH:MM:SS)", fixtureTimeField, 1);
        addField(form, g, 2, 0, "Sezon", fixtureSeasonCombo, 1);
        addField(form, g, 0, 1, "Echipă gazdă", fixtureHomeCombo, 1);
        addField(form, g, 1, 1, "Echipă oaspete", fixtureAwayCombo, 1);
        addField(form, g, 2, 1, "Arbitru", fixtureRefCombo, 1);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        JButton scheduleBtn = createStyledButton("Programează meci", ACCENT, BG_DARK);
        scheduleBtn.addActionListener(e -> scheduleFixture());
        JButton deleteBtn = createStyledButton("Șterge meciul selectat", DANGER, TEXT_PRIMARY);
        deleteBtn.addActionListener(e -> deleteSelectedFixture());
        btns.add(scheduleBtn);
        btns.add(deleteBtn);

        g.gridx = 0;
        g.gridy = 4;
        g.gridwidth = 3;
        g.insets = new Insets(6, 4, 0, 4);
        form.add(btns, g);

        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private void loadFixtures() {
        String sql = """
                SELECT f.id, f.date, f.time,
                       home_t.team_name AS home_team,
                       away_t.team_name AS away_team,
                       COALESCE(sd.stadium_name, '-') AS stadium_name,
                       COALESCE(r.ref_name, '-') AS ref_name
                FROM Fixtures f
                JOIN Team home_t ON home_t.team_id = f.home_team_id
                JOIN Team away_t ON away_t.team_id = f.away_team_id
                LEFT JOIN Stadiums sd ON sd.id = f.stadium_id
                LEFT JOIN Referee r ON r.ref_id = f.referee_id
                ORDER BY f.date ASC, f.time ASC, f.id ASC
                """;
        fixturesModel.setRowCount(0);
        try (Connection conn = DatabaseConfig.openConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date d = rs.getDate("date");
                    Time t = rs.getTime("time");
                    fixturesModel.addRow(new Object[]{
                            rs.getInt("id"),
                            d != null ? d.toString() : "-",
                            t != null ? t.toString() : "-",
                            rs.getString("home_team"),
                            rs.getString("away_team"),
                            rs.getString("stadium_name"),
                            rs.getString("ref_name")
                    });
                }
            }
            fillCombo(conn, fixtureSeasonCombo, "SELECT season_id, CONCAT('Sezon ', year) FROM Season ORDER BY year DESC");
            fillCombo(conn, fixtureHomeCombo, "SELECT team_id, team_name FROM Team ORDER BY team_name ASC");
            fillCombo(conn, fixtureAwayCombo, "SELECT team_id, team_name FROM Team ORDER BY team_name ASC");
            fillCombo(conn, fixtureRefCombo, "SELECT ref_id, ref_name FROM Referee ORDER BY ref_name ASC");
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void scheduleFixture() {
        ComboItem season = (ComboItem) fixtureSeasonCombo.getSelectedItem();
        ComboItem home = (ComboItem) fixtureHomeCombo.getSelectedItem();
        ComboItem away = (ComboItem) fixtureAwayCombo.getSelectedItem();
        ComboItem ref = (ComboItem) fixtureRefCombo.getSelectedItem();
        if (season == null || home == null || away == null || ref == null) {
            showWarning("Completează toate câmpurile pentru meci.");
            return;
        }
        if (home.id() == away.id()) {
            showWarning("Echipa gazdă și echipa oaspete trebuie să fie diferite.");
            return;
        }

        LocalDate date;
        LocalTime time;
        try {
            date = LocalDate.parse(fixtureDateField.getText().trim());
        } catch (DateTimeParseException ex) {
            showWarning("Data trebuie să fie în formatul YYYY-MM-DD.");
            return;
        }
        try {
            time = LocalTime.parse(fixtureTimeField.getText().trim());
        } catch (DateTimeParseException ex) {
            showWarning("Ora trebuie să fie în formatul HH:MM sau HH:MM:SS.");
            return;
        }

        String findStadium = "SELECT stadium_id FROM Team WHERE team_id = ?";
        String insertSql = """
                INSERT INTO Fixtures (date, time, season_id, referee_id, stadium_id, home_team_id, away_team_id)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = DatabaseConfig.openConnection()) {
            Integer stadiumId = null;
            try (PreparedStatement ps = conn.prepareStatement(findStadium)) {
                ps.setInt(1, home.id());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        stadiumId = rs.getObject("stadium_id", Integer.class);
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setDate(1, Date.valueOf(date));
                ps.setTime(2, Time.valueOf(time));
                ps.setInt(3, season.id());
                ps.setInt(4, ref.id());
                ps.setObject(5, stadiumId);
                ps.setInt(6, home.id());
                ps.setInt(7, away.id());
                ps.executeUpdate();
            }
            showInfo("Meci programat: " + home.label() + " vs " + away.label() + ".");
            loadFixtures();
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void deleteSelectedFixture() {
        int row = fixturesTable.getSelectedRow();
        if (row < 0) {
            showWarning("Selectează mai întâi un meci din tabel.");
            return;
        }
        int fixtureId = (int) fixturesModel.getValueAt(row, 0);
        int confirm = JOptionPane.showConfirmDialog(
                this, "Ștergi meciul cu ID " + fixtureId + "?", "Confirmare", JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection conn = DatabaseConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM Fixtures WHERE id = ?")) {
            ps.setInt(1, fixtureId);
            ps.executeUpdate();
            loadFixtures();
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    // ==================== 6. ARBITRI (Referee) ====================

    private JPanel buildRefereesPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        panel.add(buildSectionHeader("Administrare arbitri (Referee)"), BorderLayout.NORTH);

        refModel = new DefaultTableModel(
                new String[]{"ID", "Nume arbitru", "Meciuri oficiate", "ID Campionat", "Țară"}, 0
        );
        refTable = new JTable(refModel);
        styleTable(refTable);
        refTable.getColumnModel().getColumn(0).setMaxWidth(55);
        refTable.getColumnModel().getColumn(3).setMaxWidth(100);

        refTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = refTable.getSelectedRow();
            if (row < 0) return;
            selectedRefId = (int) refModel.getValueAt(row, 0);
            refNameField.setText(String.valueOf(refModel.getValueAt(row, 1)));
            refMatchesField.setText(String.valueOf(refModel.getValueAt(row, 2)));
            Object champObj = refModel.getValueAt(row, 3);
            if (champObj instanceof Integer champId) {
                selectComboById(refChampCombo, champId);
            }
        });

        panel.add(wrapTable(refTable), BorderLayout.CENTER);

        JPanel form = createFormCard();
        GridBagConstraints g = baseGbc();

        refNameField = createInput();
        refMatchesField = createInput();
        refChampCombo = new JComboBox<>();
        styleCombo(refChampCombo);

        addField(form, g, 0, 0, "Nume arbitru", refNameField, 1);
        addField(form, g, 1, 0, "Meciuri oficiate", refMatchesField, 1);
        addField(form, g, 2, 0, "Campionat", refChampCombo, 1);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        JButton addBtn = createStyledButton("Adaugă arbitru", ACCENT, BG_DARK);
        addBtn.addActionListener(e -> saveReferee(false));
        JButton updateBtn = createStyledButton("Actualizează selectatul", BTN_NEUTRAL, TEXT_PRIMARY);
        updateBtn.addActionListener(e -> saveReferee(true));
        JButton deleteBtn = createStyledButton("Șterge selectatul", DANGER, TEXT_PRIMARY);
        deleteBtn.addActionListener(e -> deleteSelectedReferee());
        btns.add(addBtn);
        btns.add(updateBtn);
        btns.add(deleteBtn);

        g.gridx = 0;
        g.gridy = 2;
        g.gridwidth = 3;
        g.insets = new Insets(6, 4, 0, 4);
        form.add(btns, g);

        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private void loadReferees() {
        String sql = """
                SELECT r.ref_id, r.ref_name, r.officiated_matches, r.championship_id,
                       COALESCE(c.country, '-') AS country
                FROM Referee r
                LEFT JOIN Championship c ON c.championship_id = r.championship_id
                ORDER BY r.ref_id ASC
                """;
        refModel.setRowCount(0);
        selectedRefId = -1;
        refNameField.setText("");
        refMatchesField.setText("");

        try (Connection conn = DatabaseConfig.openConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    refModel.addRow(new Object[]{
                            rs.getInt("ref_id"),
                            rs.getString("ref_name"),
                            rs.getInt("officiated_matches"),
                            rs.getObject("championship_id", Integer.class),
                            rs.getString("country")
                    });
                }
            }
            fillCombo(conn, refChampCombo, "SELECT championship_id, country FROM Championship ORDER BY championship_id ASC");
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void saveReferee(boolean isUpdate) {
        if (isUpdate && selectedRefId == -1) {
            showWarning("Selectează mai întâi un arbitru din tabel.");
            return;
        }
        String name = refNameField.getText().trim();
        ComboItem champ = (ComboItem) refChampCombo.getSelectedItem();
        if (name.isEmpty() || champ == null) {
            showWarning("Completează numele arbitrului și campionatul.");
            return;
        }
        int matches;
        try {
            matches = Integer.parseInt(refMatchesField.getText().trim());
            if (matches < 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            showWarning("Numărul de meciuri oficiate trebuie să fie >= 0.");
            return;
        }

        String sql = isUpdate
                ? "UPDATE Referee SET ref_name = ?, officiated_matches = ?, championship_id = ? WHERE ref_id = ?"
                : "INSERT INTO Referee (ref_name, officiated_matches, championship_id) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, matches);
            ps.setInt(3, champ.id());
            if (isUpdate) ps.setInt(4, selectedRefId);
            ps.executeUpdate();
            showInfo(isUpdate ? "Arbitru actualizat." : "Arbitru adăugat.");
            loadReferees();
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void deleteSelectedReferee() {
        if (selectedRefId == -1) {
            showWarning("Selectează mai întâi un arbitru din tabel.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this, "Ștergi arbitrul selectat (ID " + selectedRefId + ")?", "Confirmare", JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection conn = DatabaseConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM Referee WHERE ref_id = ?")) {
            ps.setInt(1, selectedRefId);
            ps.executeUpdate();
            loadReferees();
        } catch (SQLException ex) {
            if (ex.getSQLState() != null && ex.getSQLState().startsWith("23")) {
                showWarning("Nu poți șterge acest arbitru deoarece este asignat la cel puțin un meci în Fixtures.");
            } else {
                showDbError(ex);
            }
        }
    }

    // ==================== 7. UTILIZATORI (Users) ====================

    private JPanel buildUsersPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        panel.add(buildSectionHeader("Administrare conturi (Users)"), BorderLayout.NORTH);

        usersModel = new DefaultTableModel(
                new String[]{"ID", "Utilizator", "Rang", "Activ", "Creat la"}, 0
        );
        usersTable = new JTable(usersModel);
        styleTable(usersTable);
        usersTable.getColumnModel().getColumn(0).setMaxWidth(55);
        panel.add(wrapTable(usersTable), BorderLayout.CENTER);

        JPanel form = createFormCard();
        GridBagConstraints g = baseGbc();

        userNameField = createInput();
        userPassField = new JPasswordField();
        styleInput(userPassField);
        userRoleCombo = new JComboBox<>(new String[]{"editor", "moderator", "admin", "superadmin", "user"});
        styleCombo(userRoleCombo);

        addField(form, g, 0, 0, "Utilizator nou", userNameField, 1);
        addField(form, g, 1, 0, "Parolă (min. 6 caractere)", userPassField, 1);
        addField(form, g, 2, 0, "Rang", userRoleCombo, 1);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        JButton createBtn = createStyledButton("Creează cont", ACCENT, BG_DARK);
        createBtn.addActionListener(e -> createUser());
        JButton roleBtn = createStyledButton("Schimbă rangul selectatului", BTN_NEUTRAL, TEXT_PRIMARY);
        roleBtn.addActionListener(e -> changeSelectedUserRole());
        JButton toggleBtn = createStyledButton("Activează / Dezactivează", DANGER, TEXT_PRIMARY);
        toggleBtn.addActionListener(e -> toggleSelectedUserActive());
        btns.add(createBtn);
        btns.add(roleBtn);
        btns.add(toggleBtn);

        g.gridx = 0;
        g.gridy = 2;
        g.gridwidth = 3;
        g.insets = new Insets(6, 4, 0, 4);
        form.add(btns, g);

        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private void loadUsers() {
        String sql = """
                SELECT user_id, username, role, is_active, created_at
                FROM Users
                ORDER BY CASE role
                    WHEN 'superadmin' THEN 1
                    WHEN 'admin' THEN 2
                    WHEN 'moderator' THEN 3
                    WHEN 'editor' THEN 4
                    WHEN 'user' THEN 5
                    ELSE 6
                END, user_id ASC
                """;
        usersModel.setRowCount(0);
        try (Connection conn = DatabaseConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("created_at");
                usersModel.addRow(new Object[]{
                        rs.getInt("user_id"),
                        rs.getString("username"),
                        rs.getString("role"),
                        rs.getBoolean("is_active") ? "Da" : "Nu",
                        ts != null ? ts.toString() : "-"
                });
            }
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void createUser() {
        String username = userNameField.getText().trim();
        char[] passChars = userPassField.getPassword();
        String role = (String) userRoleCombo.getSelectedItem();

        if (username.isEmpty() || passChars.length < 6 || role == null) {
            Arrays.fill(passChars, '\0');
            showWarning("Introdu un nume de utilizator și o parolă de cel puțin 6 caractere.");
            return;
        }
        String password = new String(passChars);
        Arrays.fill(passChars, '\0');

        String sql = "INSERT INTO Users (username, password_hash, role, is_active) VALUES (?, ?, ?, 1)";
        try (Connection conn = DatabaseConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, hashScrypt(password));
            ps.setString(3, role);
            ps.executeUpdate();
            userNameField.setText("");
            userPassField.setText("");
            showInfo("Cont creat: " + username + " [" + role + "].");
            loadUsers();
        } catch (SQLException ex) {
            if (ex.getSQLState() != null && ex.getSQLState().startsWith("23")) {
                showWarning("Există deja un cont cu acest nume de utilizator.");
            } else {
                showDbError(ex);
            }
        }
    }

    private void changeSelectedUserRole() {
        int row = usersTable.getSelectedRow();
        if (row < 0) {
            showWarning("Selectează mai întâi un utilizator din tabel.");
            return;
        }
        int userId = (int) usersModel.getValueAt(row, 0);
        String username = String.valueOf(usersModel.getValueAt(row, 1));
        String newRole = (String) userRoleCombo.getSelectedItem();

        if (username.equalsIgnoreCase(currentUsername)) {
            showWarning("Nu îți poți modifica propriul rang.");
            return;
        }

        try (Connection conn = DatabaseConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE Users SET role = ? WHERE user_id = ?")) {
            ps.setString(1, newRole);
            ps.setInt(2, userId);
            ps.executeUpdate();
            showInfo("Rang schimbat pentru " + username + " -> " + newRole + ".");
            loadUsers();
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void toggleSelectedUserActive() {
        int row = usersTable.getSelectedRow();
        if (row < 0) {
            showWarning("Selectează mai întâi un utilizator din tabel.");
            return;
        }
        int userId = (int) usersModel.getValueAt(row, 0);
        String username = String.valueOf(usersModel.getValueAt(row, 1));
        boolean currentlyActive = "Da".equals(usersModel.getValueAt(row, 3));

        if (username.equalsIgnoreCase(currentUsername)) {
            showWarning("Nu îți poți dezactiva propriul cont.");
            return;
        }

        try (Connection conn = DatabaseConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE Users SET is_active = ? WHERE user_id = ?")) {
            ps.setInt(1, currentlyActive ? 0 : 1);
            ps.setInt(2, userId);
            ps.executeUpdate();
            loadUsers();
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private static String hashScrypt(String plainPassword) {
        byte[] rawSalt = new byte[16];
        RANDOM.nextBytes(rawSalt);
        String saltHex = HEX.formatHex(rawSalt);
        byte[] derived = SCrypt.generate(
                plainPassword.getBytes(StandardCharsets.UTF_8),
                saltHex.getBytes(StandardCharsets.UTF_8),
                16384, 8, 1, 32
        );
        return "scrypt$16384$8$1$" + saltHex + "$" + HEX.formatHex(derived);
    }

    // ==================== HELPERE UI & JDBC ====================

    private boolean isColumnAutoIncrement(Connection conn, String tableName, String columnName) {
        String sql = "SELECT EXTRA FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = LOWER(?) AND LOWER(COLUMN_NAME) = LOWER(?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, columnName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String extra = rs.getString(1);
                    return extra != null && extra.toLowerCase().contains("auto_increment");
                }
            }
        } catch (SQLException ignored) {
        }
        return true;
    }

    private void fillCombo(Connection conn, JComboBox<ComboItem> combo, String sql) throws SQLException {
        combo.removeAllItems();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                combo.addItem(new ComboItem(rs.getInt(1), rs.getString(2)));
            }
        }
    }

    private void selectComboById(JComboBox<ComboItem> combo, int id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).id() == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private JPanel buildSectionHeader(String titleText) {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel(titleText);
        title.setFont(new Font("Segoe UI", Font.BOLD, 17));
        title.setForeground(TEXT_PRIMARY);
        header.add(title, BorderLayout.WEST);
        return header;
    }

    private JPanel createFormCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(CARD_BG);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(12, 12, 12, 12)
        ));
        return card;
    }

    private GridBagConstraints baseGbc() {
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;
        g.anchor = GridBagConstraints.WEST;
        return g;
    }

    private void addField(JPanel form, GridBagConstraints g, int col, int row, String label, JComponent comp, int colSpan) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lbl.setForeground(TEXT_MUTED);

        g.gridx = col;
        g.gridy = row * 2;
        g.gridwidth = colSpan;
        g.insets = new Insets(2, 4, 2, 4);
        form.add(lbl, g);

        g.gridy = row * 2 + 1;
        g.insets = new Insets(0, 4, 8, 4);
        form.add(comp, g);
    }

    private void addButtonCell(JPanel form, GridBagConstraints g, int col, int row, JButton btn) {
        g.gridx = col;
        g.gridy = row * 2 + 1;
        g.gridwidth = 1;
        g.insets = new Insets(0, 4, 8, 4);
        form.add(btn, g);
    }

    private JTextField createInput() {
        JTextField field = new JTextField();
        styleInput(field);
        return field;
    }

    private void styleInput(JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(TEXT_PRIMARY);
        field.setBackground(INPUT_BG);
        field.setPreferredSize(new Dimension(150, 32));
        field.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(4, 8, 4, 8)
        ));
    }

    private <T> void styleCombo(JComboBox<T> combo) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        combo.setBackground(INPUT_BG);
        combo.setForeground(TEXT_PRIMARY);
        combo.setBorder(new LineBorder(BORDER_COLOR, 1, true));
        combo.setPreferredSize(new Dimension(150, 32));
        if (combo.isEditable()) {
            Component editor = combo.getEditor().getEditorComponent();
            if (editor instanceof JTextField tf) {
                styleInput(tf);
            }
        }
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus
            ) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus
                );
                lbl.setBackground(isSelected ? ACCENT : INPUT_BG);
                lbl.setForeground(isSelected ? BG_DARK : TEXT_PRIMARY);
                lbl.setBorder(new EmptyBorder(4, 8, 4, 8));
                return lbl;
            }
        });
    }

    private void styleTable(JTable table) {
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(INPUT_BG);
        table.setGridColor(BORDER_COLOR);
        table.setSelectionBackground(ACCENT);
        table.setSelectionForeground(BG_DARK);
        table.setRowHeight(28);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultEditor(Object.class, null);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column
            ) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        tbl, value, isSelected, hasFocus, row, column
                );
                lbl.setBackground(CARD_BG);
                lbl.setForeground(TEXT_PRIMARY);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
                lbl.setOpaque(true);
                lbl.setBorder(new CompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 1, BORDER_COLOR),
                        new EmptyBorder(6, 10, 6, 10)
                ));
                lbl.setHorizontalAlignment(SwingConstants.LEFT);
                return lbl;
            }
        });
    }

    private JScrollPane wrapTable(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(INPUT_BG);
        scroll.setBorder(new LineBorder(BORDER_COLOR, 1, true));
        return scroll;
    }

    private JButton createStyledButton(String text, Color bg, Color fg) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = isEnabled() ? getBackground() : BORDER_COLOR;
                if (isEnabled() && getModel().isPressed()) {
                    base = base.darker();
                } else if (isEnabled() && getModel().isRollover()) {
                    base = new Color(
                            Math.min(255, base.getRed() + 14),
                            Math.min(255, base.getGreen() + 14),
                            Math.min(255, base.getBlue() + 14)
                    );
                }
                g2.setColor(base);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setBackground(bg);
        button.setForeground(fg);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(8, 14, 8, 14));
        return button;
    }

    private void showInfo(String msg) {
        JOptionPane.showMessageDialog(this, msg, "SuperScorex", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showWarning(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Atenție", JOptionPane.WARNING_MESSAGE);
    }

    private void showDbError(SQLException ex) {
        JOptionPane.showMessageDialog(this, "Eroare MySQL: " + ex.getMessage(), "Eroare bază de date", JOptionPane.ERROR_MESSAGE);
    }
}
