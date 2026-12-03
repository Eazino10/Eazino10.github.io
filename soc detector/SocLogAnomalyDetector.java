import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SocLogAnomalyDetector extends JFrame {

    private static final long serialVersionUID = 1L;

    // --- UPDATE THIS PASSWORD TO MATCH YOUR MYSQL WORKBENCH PASSWORD ---
    private static final String DB_URL  = "jdbc:mysql://localhost:3306/soc_log_monitor?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "YOUR_DB_PASSWORD";

    private static final int WINDOW_SECONDS     = 60;
    private static final int HIGH_THRESHOLD     = 5;
    private static final int CRITICAL_THRESHOLD = 10;
    private static final Path LOG_FILE_PATH     = Paths.get("auth_events.log");
    private static final Path CSV_BACKUP_PATH   = Paths.get("security_alerts_backup.csv");

    private static final Pattern LOG_PATTERN = Pattern.compile(
            "^(\\S+)\\s+\\S+\\s+(\\w+)\\[\\d+\\]:\\s+(Failed|Accepted)\\s+password\\s+for\\s+(?:invalid\\s+user\\s+)?(\\S+)\\s+from\\s+(\\d+\\.\\d+\\.\\d+\\.\\d+)"
    );

    private final Map<String, Deque<Instant>> failedAttemptsByIp = new ConcurrentHashMap<>();
    private final Set<String> blockedIps = ConcurrentHashMap.newKeySet();

    private final DefaultTableModel alertTableModel;
    private final JTextArea liveLogFeed;
    private final JLabel statusLabel;
    private final JLabel metricsLabel;

    private long totalParsedLines = 0;
    private int localAlertCounter = 1;
    private boolean mysqlConnected = false;

    public SocLogAnomalyDetector() {
        super("SOC Syslog Parser & Brute-Force Anomaly Detector");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1020, 640);
        setLocationRelativeTo(null);

        Color bgDark   = new Color(15, 23, 42);
        Color bgCard   = new Color(30, 41, 59);
        Color accent   = new Color(56, 189, 248);
        Color textMain = new Color(241, 245, 249);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(bgDark);
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel topBar = new JPanel(new BorderLayout(10, 10));
        topBar.setBackground(bgCard);
        topBar.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel title = new JLabel("SOC SYSLOG PARSER & INTRUSION DETECTION ENGINE");
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        title.setForeground(accent);

        statusLabel = new JLabel("Engine Status: ACTIVE | Window: 60s | Threshold: 5 Fails");
        statusLabel.setForeground(new Color(16, 185, 129));
        statusLabel.setFont(new Font("Monospaced", Font.BOLD, 12));

        JPanel titleStack = new JPanel(new GridLayout(2, 1, 0, 4));
        titleStack.setBackground(bgCard);
        titleStack.add(title);
        titleStack.add(statusLabel);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setBackground(bgCard);

        JButton btnNormalTraffic = styleButton("Simulate Normal Traffic", new Color(51, 65, 85));
        JButton btnAttackBurst   = styleButton("Simulate Brute-Force Attack", new Color(220, 38, 38));
        JButton btnClearBlocks   = styleButton("Unblock All IPs", new Color(2, 132, 199));

        btnNormalTraffic.addActionListener(e -> appendSimulatedTraffic(false));
        btnAttackBurst.addActionListener(e -> appendSimulatedTraffic(true));
        btnClearBlocks.addActionListener(e -> resetBlockedIps());

        btnPanel.add(btnNormalTraffic);
        btnPanel.add(btnAttackBurst);
        btnPanel.add(btnClearBlocks);

        topBar.add(titleStack, BorderLayout.WEST);
        topBar.add(btnPanel, BorderLayout.EAST);
        root.add(topBar, BorderLayout.NORTH);

        String[] columns = {"Alert ID", "Detected At", "Source IP", "Target User", "Service", "Severity", "Attempts (60s)", "Generated Firewall Rule"};
        alertTableModel = new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable alertTable = new JTable(alertTableModel);
        alertTable.setBackground(bgCard);
        alertTable.setForeground(textMain);
        alertTable.setGridColor(new Color(51, 65, 85));
        alertTable.setRowHeight(24);
        alertTable.getTableHeader().setBackground(new Color(15, 23, 42));
        alertTable.getTableHeader().setForeground(accent);
        alertTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));

        JScrollPane tableScroll = new JScrollPane(alertTable);
        tableScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(51, 65, 85)),
                "Triggered Intrusion Alerts (MySQL + CSV Persistence)",
                0, 0, new Font("SansSerif", Font.BOLD, 12), accent));
        tableScroll.getViewport().setBackground(bgCard);

        liveLogFeed = new JTextArea();
        liveLogFeed.setEditable(false);
        liveLogFeed.setBackground(new Color(9, 13, 22));
        liveLogFeed.setForeground(new Color(148, 163, 184));
        liveLogFeed.setFont(new Font("Monospaced", Font.PLAIN, 12));

        JScrollPane logScroll = new JScrollPane(liveLogFeed);
        logScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(51, 65, 85)),
                "Live Syslog Stream (auth_events.log)",
                0, 0, new Font("SansSerif", Font.BOLD, 12), accent));

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScroll, logScroll);
        splitPane.setDividerLocation(290);
        splitPane.setBackground(bgDark);
        root.add(splitPane, BorderLayout.CENTER);

        metricsLabel = new JLabel("Initializing storage...");
        metricsLabel.setForeground(textMain);
        metricsLabel.setFont(new Font("Monospaced", Font.PLAIN, 12));
        root.add(metricsLabel, BorderLayout.SOUTH);

        setContentPane(root);

        initFiles();
        loadExistingAlerts();
        startLogTailerThread();
    }

    private JButton styleButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBorder(new EmptyBorder(8, 12, 8, 12));
        return btn;
    }

    private void initFiles() {
        try {
            if (!Files.exists(LOG_FILE_PATH)) Files.createFile(LOG_FILE_PATH);
            if (!Files.exists(CSV_BACKUP_PATH)) {
                Files.writeString(CSV_BACKUP_PATH, "AlertID,DetectedAt,SourceIP,TargetUser,Service,Severity,Attempts,FirewallRule\n", StandardCharsets.UTF_8);
            }
        } catch (IOException ex) {
            appendFeed("[FILE ERROR] " + ex.getMessage());
        }
    }
    private void startLogTailerThread() {
        Thread tailer = new Thread(() -> {
            try (RandomAccessFile reader = new RandomAccessFile(LOG_FILE_PATH.toFile(), "r")) {
                reader.seek(reader.length());
                while (!Thread.currentThread().isInterrupted()) {
                    String line = reader.readLine();
                    if (line != null) processLogLine(line);
                    else Thread.sleep(200);
                }
            } catch (Exception ex) {
                appendFeed("[TAIL ERROR] " + ex.getMessage());
            }
        }, "Syslog-Tailer-Thread");
        tailer.setDaemon(true);
        tailer.start();
    }

    private void processLogLine(String line) {
        totalParsedLines++;
        appendFeed(line);
        Matcher m = LOG_PATTERN.matcher(line);
        if (m.find() && "Failed".equalsIgnoreCase(m.group(3))) {
            evaluateBruteForce(m.group(5), m.group(4), m.group(2));
        }
        updateMetrics();
    }

    private void evaluateBruteForce(String srcIp, String user, String service) {
        Instant now = Instant.now();
        Deque<Instant> timestamps = failedAttemptsByIp.computeIfAbsent(srcIp, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            timestamps.addLast(now);
            while (!timestamps.isEmpty() && Duration.between(timestamps.peekFirst(), now).getSeconds() > WINDOW_SECONDS) {
                timestamps.removeFirst();
            }
            int count = timestamps.size();
            if (count == HIGH_THRESHOLD || count == CRITICAL_THRESHOLD) {
                String severity = (count >= CRITICAL_THRESHOLD || "root".equalsIgnoreCase(user)) ? "CRITICAL" : "HIGH";
                String fwRule = "iptables -A INPUT -s " + srcIp + " -j DROP";
                blockedIps.add(srcIp);
                persistAlert(srcIp, user, service, severity, count, fwRule);
            }
        }
    }

    private void persistAlert(String srcIp, String user, String service, String severity, int count, String fwRule) {
        String nowStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        int alertId = localAlertCounter++;

        if (mysqlConnected) {
            String insertAlertSql = "INSERT INTO security_alerts (source_ip, target_user, service_name, severity, attempt_count, firewall_rule) VALUES (?, ?, ?, ?, ?, ?)";
            String upsertBlockSql = "INSERT INTO blocked_ips (ip_address, reason, status) VALUES (?, ?, 'ACTIVE_BLOCK') ON DUPLICATE KEY UPDATE blocked_at = CURRENT_TIMESTAMP, reason = VALUES(reason), status = 'ACTIVE_BLOCK'";
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
                 PreparedStatement alertStmt = conn.prepareStatement(insertAlertSql, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement blockStmt = conn.prepareStatement(upsertBlockSql)) {
                alertStmt.setString(1, srcIp);
                alertStmt.setString(2, user);
                alertStmt.setString(3, service);
                alertStmt.setString(4, severity);
                alertStmt.setInt(5, count);
                alertStmt.setString(6, fwRule);
                alertStmt.executeUpdate();
                try (ResultSet keys = alertStmt.getGeneratedKeys()) {
                    if (keys.next()) alertId = keys.getInt(1);
                }
                blockStmt.setString(1, srcIp);
                blockStmt.setString(2, severity + " brute-force (" + count + " attempts/60s)");
                blockStmt.executeUpdate();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }

        try {
            String csvRow = String.format("%d,%s,%s,%s,%s,%s,%d,\"%s\"%n", alertId, nowStr, srcIp, user, service, severity, count, fwRule);
            Files.writeString(CSV_BACKUP_PATH, csvRow, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            appendFeed("[CSV ERROR] " + ex.getMessage());
        }

        final int idFinal = alertId;
        String storeName = mysqlConnected ? "MySQL + CSV" : "Local CSV";
        SwingUtilities.invokeLater(() -> {
            alertTableModel.insertRow(0, new Object[]{idFinal, nowStr, srcIp, user, service, severity, count, fwRule});
            appendFeed(">>> [ALERT " + severity + "] Blocked " + srcIp + " (" + count + " fails) -> Saved to " + storeName + " (ID #" + idFinal + ")");
        });
    }

    private void loadExistingAlerts() {
        String query = "SELECT alert_id, detected_at, source_ip, target_user, service_name, severity, attempt_count, firewall_rule FROM security_alerts ORDER BY alert_id DESC LIMIT 50";
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            mysqlConnected = true;
            while (rs.next()) {
                int id = rs.getInt("alert_id");
                localAlertCounter = Math.max(localAlertCounter, id + 1);
                alertTableModel.addRow(new Object[]{id, rs.getTimestamp("detected_at"), rs.getString("source_ip"),
                        rs.getString("target_user"), rs.getString("service_name"), rs.getString("severity"),
                        rs.getInt("attempt_count"), rs.getString("firewall_rule")});
            }
        } catch (SQLException ex) {
            mysqlConnected = false;
            appendFeed("[INFO] MySQL not connected (" + ex.getMessage() + "). Using standalone CSV storage.");
        }
        updateMetrics();
    }

    private void resetBlockedIps() {
        failedAttemptsByIp.clear();
        blockedIps.clear();
        if (mysqlConnected) {
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
                 Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("UPDATE blocked_ips SET status = 'RELEASED'");
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
        appendFeed("[INFO] Cleared active sliding windows and released all blocked IPs.");
        updateMetrics();
    }

    private void appendSimulatedTraffic(boolean isAttack) {
        new Thread(() -> {
            String[] normalIps = {"10.0.12.14", "10.0.12.29", "192.168.1.50"};
            String[] attackerIps = {"185.220.101.42", "45.155.205.91", "103.84.192.17"};
            String[] users = {"eazi", "noc_admin", "deploy", "root"};
            Random rng = new Random();
            try (BufferedWriter writer = Files.newBufferedWriter(LOG_FILE_PATH, StandardCharsets.UTF_8, StandardOpenOption.APPEND)) {
                if (!isAttack) {
                    for (int i = 0; i < 4; i++) {
                        writer.write(Instant.now() + " noc-gateway-01 sshd[" + (1000 + rng.nextInt(8000)) +
                                "]: Accepted password for " + users[rng.nextInt(2)] + " from " + normalIps[rng.nextInt(normalIps.length)] + " port 51200 ssh2");
                        writer.newLine();
                        writer.flush();
                        Thread.sleep(150);
                    }
                } else {
                    String attackerIp = attackerIps[rng.nextInt(attackerIps.length)];
                    for (int i = 0; i < 10; i++) {
                        writer.write(Instant.now() + " noc-gateway-01 sshd[" + (1000 + rng.nextInt(8000)) +
                                "]: Failed password for invalid user " + (i % 2 == 0 ? "root" : "admin") + " from " + attackerIp + " port " + (50000 + i) + " ssh2");
                        writer.newLine();
                        writer.flush();
                        Thread.sleep(120);
                    }
                }
            } catch (Exception ex) {
                appendFeed("[SIM ERROR] " + ex.getMessage());
            }
        }).start();
    }

    private void appendFeed(String msg) {
        SwingUtilities.invokeLater(() -> {
            if (liveLogFeed != null) {
                liveLogFeed.append(msg + "\n");
                liveLogFeed.setCaretPosition(liveLogFeed.getDocument().getLength());
            }
        });
    }

    private void updateMetrics() {
        String storageStatus = mysqlConnected ? "CONNECTED (MySQL + CSV)" : "STANDALONE (CSV Backup Active)";
        SwingUtilities.invokeLater(() -> {
            if (metricsLabel != null) {
                metricsLabel.setText("Parsed Events: " + totalParsedLines + "  |  Active Blocked IPs: " + blockedIps.size() + "  |  Storage: " + storageStatus);
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SocLogAnomalyDetector().setVisible(true));
    }
}