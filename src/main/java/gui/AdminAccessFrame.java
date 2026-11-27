package gui;

import auth.AdminAuthService;
import database.AdminRepository;
import model.AdminUserView;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.HexFormat;
import java.util.List;

public class AdminAccessFrame extends JDialog {
    private final AdminRepository adminRepository = new AdminRepository();
    private final AdminAuthService adminAuthService = new AdminAuthService(adminRepository);

    private boolean isAuthorized = false;
    private final JLabel modeLabel = new JLabel("Access Level: NORMAL VIEW (Restricted Fields)");
    private final JPasswordField secretKeyField = new JPasswordField(20);
    private final JButton unlockButton = new JButton("Authorize Admin");
    private final JButton lockButton = new JButton("Lock Admin View");
    private final JButton toggleStatusButton = new JButton("Toggle Selected User Status");
    private final DefaultTableModel tableModel = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable userTable = new JTable(tableModel);

    public AdminAccessFrame(MainFrame owner) {
        super(owner, "Database Access Control & User Audit", true);
        setSize(920, 480);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));

        // Top panel: Access level & Secret key verification
        JPanel topPanel = new JPanel(new BorderLayout(8, 8));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 12, 4, 12));

        modeLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        modeLabel.setForeground(new Color(160, 90, 0));
        topPanel.add(modeLabel, BorderLayout.NORTH);

        JPanel authControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        authControls.add(new JLabel("Administrator Secret Key:"));
        authControls.add(secretKeyField);
        authControls.add(unlockButton);
        lockButton.setEnabled(false);
        authControls.add(lockButton);
        toggleStatusButton.setEnabled(false);
        authControls.add(toggleStatusButton);
        topPanel.add(authControls, BorderLayout.CENTER);

        add(topPanel, BorderLayout.NORTH);

        // Center panel: User records table
        userTable.setFillsViewportHeight(true);
        userTable.setRowHeight(24);
        userTable.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        add(new JScrollPane(userTable), BorderLayout.CENTER);

        // Bottom panel: Cryptographic protection explanation
        JLabel securityNote = new JLabel(
            "<html><b>Cryptographic Notice:</b> Original user passwords are never stored and <b>cannot be recovered or decrypted</b> from PBKDF2 hashes, even after administrator authorization.</html>"
        );
        securityNote.setBorder(BorderFactory.createEmptyBorder(4, 12, 10, 12));
        add(securityNote, BorderLayout.SOUTH);

        // Button actions
        unlockButton.addActionListener(e -> handleUnlock());
        lockButton.addActionListener(e -> handleLock());
        toggleStatusButton.addActionListener(e -> handleToggleStatus());

        loadNormalView();
    }

    private void loadNormalView() {
        isAuthorized = false;
        modeLabel.setText("Access Level: NORMAL VIEW (Restricted Fields Only)");
        modeLabel.setForeground(new Color(160, 90, 0));
        unlockButton.setEnabled(true);
        secretKeyField.setEnabled(true);
        lockButton.setEnabled(false);
        toggleStatusButton.setEnabled(false);

        tableModel.setDataVector(new Object[][]{}, new String[]{
            "Username", "Password Hash (Hex)", "Salt (Hex)", "Iterations"
        });

        try {
            List<AdminUserView> users = adminRepository.getNormalUserRecords();
            HexFormat hex = HexFormat.of();
            for (AdminUserView u : users) {
                tableModel.addRow(new Object[]{
                    u.getUsername(),
                    hex.formatHex(u.getPasswordHash()),
                    hex.formatHex(u.getSalt()),
                    u.getIterations()
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to load user records: " + ex.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadAuthorizedView() {
        isAuthorized = true;
        modeLabel.setText("Access Level: AUTHORIZED ADMINISTRATOR (Extended Account Details)");
        modeLabel.setForeground(new Color(0, 128, 0));
        unlockButton.setEnabled(false);
        secretKeyField.setEnabled(false);
        lockButton.setEnabled(true);
        toggleStatusButton.setEnabled(true);

        tableModel.setDataVector(new Object[][]{}, new String[]{
            "User ID", "Username", "Account Status", "Registration Date",
            "Failed Attempts", "Lock State", "Iterations", "Salt (Hex)", "Password Hash (Hex)"
        });

        try {
            List<AdminUserView> users = adminRepository.getAuthorizedUserRecords();
            HexFormat hex = HexFormat.of();
            long now = System.currentTimeMillis();
            for (AdminUserView u : users) {
                String lockState = u.getLockedUntil() > now ? "LOCKED" : "OK";
                tableModel.addRow(new Object[]{
                    u.getUserId(),
                    u.getUsername(),
                    u.getAccountStatus(),
                    u.getCreatedAt() != null ? u.getCreatedAt().toString() : "N/A",
                    u.getFailedAttempts(),
                    lockState,
                    u.getIterations(),
                    hex.formatHex(u.getSalt()),
                    hex.formatHex(u.getPasswordHash())
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to load authorized records: " + ex.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUnlock() {
        if (adminAuthService.isLocked()) {
            JOptionPane.showMessageDialog(this,
                "Too many invalid attempts. Try again in " + adminAuthService.getRemainingLockSeconds() + " seconds.",
                "Admin Access Locked", JOptionPane.WARNING_MESSAGE);
            return;
        }

        char[] key = secretKeyField.getPassword();
        secretKeyField.setText("");

        try {
            boolean ok = adminAuthService.verifySecretKey(key);
            if (ok) {
                loadAuthorizedView();
                JOptionPane.showMessageDialog(this,
                    "Administrator authorized. Extended account details unlocked.\nNote: Original user passwords remain protected by one-way PBKDF2 hashing.",
                    "Authorization Successful", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this,
                    "Invalid administrator secret key. Access denied.",
                    "Authorization Failed", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Authorization error: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleLock() {
        loadNormalView();
    }

    private void handleToggleStatus() {
        if (!isAuthorized) return;
        int row = userTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a user row first.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        long userId = ((Number) tableModel.getValueAt(row, 0)).longValue();
        String currentStatus = String.valueOf(tableModel.getValueAt(row, 2));
        String nextStatus = "ACTIVE".equalsIgnoreCase(currentStatus) ? "SUSPENDED" : "ACTIVE";

        try {
            adminRepository.updateAccountStatus(userId, nextStatus);
            loadAuthorizedView();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to update status: " + ex.getMessage(),
                "Update Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}