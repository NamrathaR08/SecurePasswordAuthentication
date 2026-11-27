package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

import auth.VaultSessionManager;
import database.UserRepository;
import database.VaultRepository;
import model.User;
import model.VaultEntry;
import security.VaultCryptoService;

public class VaultFrame extends JFrame {
    private static final String MASKED_PASSWORD = "••••••••••••";

    private final String username;
    private VaultSessionManager sessionManager;
    private List<VaultEntry> currentEntries = new ArrayList<>();
    private final Map<Long, String> revealedPasswords = new HashMap<>();

    private final JLabel statusLabel = new JLabel("Vault Status: LOCKED");
    private final JTextField searchField = new JTextField(18);
    private final DefaultTableModel tableModel = new DefaultTableModel(
        new String[]{"ID", "Website / Service", "URL", "Login Username", "Password", "Notes"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            // Allow clicking the Eye button inside the Password column (index 4)
            return column == 4;
        }
    };
    private final JTable entryTable = new JTable(tableModel);
    private Timer autoLockTimer;

    public VaultFrame(String username) {
        super("Encrypted Password Vault - " + username);
        this.username = username;

        setSize(980, 520);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        if (!initSession()) {
            dispose();
            return;
        }

        buildUI();
        startAutoLockWatcher();

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                if (autoLockTimer != null) autoLockTimer.stop();
                if (sessionManager != null) sessionManager.lock();
            }
        });

        promptUnlockOrSetup();
    }

    private boolean initSession() {
        try {
            UserRepository userRepo = new UserRepository();
            User user = userRepo.findByUsername(username);
            if (user == null) {
                JOptionPane.showMessageDialog(this, "User account not found.", "Error", JOptionPane.ERROR_MESSAGE);
                return false;
            }
            this.sessionManager = new VaultSessionManager(new VaultRepository(), user.getUserId());
            return true;
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to initialize vault: " + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private void buildUI() {
        JPanel topBar = new JPanel(new BorderLayout(8, 8));
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 12, 4, 12));

        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        statusLabel.setForeground(new Color(180, 0, 0));
        topBar.add(statusLabel, BorderLayout.WEST);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        rightControls.add(new JLabel("Search:"));
        rightControls.add(searchField);
        JButton searchBtn = new JButton("Filter");
        JButton unlockBtn = new JButton("Unlock Vault");
        JButton lockBtn = new JButton("Lock Now");
        rightControls.add(searchBtn);
        rightControls.add(unlockBtn);
        rightControls.add(lockBtn);
        topBar.add(rightControls, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        entryTable.setRowHeight(28);
        entryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Configure custom Eye-button Renderer and Editor on the Password column (index 4)
        TableColumn passwordColumn = entryTable.getColumnModel().getColumn(4);
        passwordColumn.setPreferredWidth(210);
        passwordColumn.setCellRenderer(new PasswordEyeCellRenderer());
        passwordColumn.setCellEditor(new PasswordEyeCellEditor());

        add(new JScrollPane(entryTable), BorderLayout.CENTER);

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 8));
        JButton addBtn = new JButton("Add Credential");
        JButton copyPassBtn = new JButton("Copy Password (15s)");
        JButton editBtn = new JButton("Edit Selected");
        JButton deleteBtn = new JButton("Delete Selected");

        actionBar.add(addBtn);
        actionBar.add(copyPassBtn);
        actionBar.add(editBtn);
        actionBar.add(deleteBtn);
        add(actionBar, BorderLayout.SOUTH);

        searchBtn.addActionListener(e -> refreshTable(searchField.getText().trim()));
        unlockBtn.addActionListener(e -> promptUnlockOrSetup());
        lockBtn.addActionListener(e -> lockVaultUI());
        addBtn.addActionListener(e -> handleAddEntry());
        copyPassBtn.addActionListener(e -> handleCopyPassword());
        editBtn.addActionListener(e -> handleEditEntry());
        deleteBtn.addActionListener(e -> handleDeleteEntry());
    }

    private void startAutoLockWatcher() {
        autoLockTimer = new Timer(5_000, e -> {
            if (sessionManager != null && !sessionManager.isUnlocked() && tableModel.getRowCount() > 0) {
                lockVaultUI();
                JOptionPane.showMessageDialog(this, "Vault automatically locked after 2 minutes of inactivity.", "Auto-Locked", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        autoLockTimer.start();
    }

    private void lockVaultUI() {
        stopCellEditingIfActive();
        sessionManager.lock();
        currentEntries.clear();
        revealedPasswords.clear();
        tableModel.setRowCount(0);
        statusLabel.setText("Vault Status: LOCKED (AES-256-GCM Key Wiped)");
        statusLabel.setForeground(new Color(180, 0, 0));
    }

    private void stopCellEditingIfActive() {
        if (entryTable.isEditing() && entryTable.getCellEditor() != null) {
            entryTable.getCellEditor().stopCellEditing();
        }
    }

    private void promptUnlockOrSetup() {
        try {
            if (!sessionManager.isVaultConfigured()) {
                JPasswordField p1 = new JPasswordField(20);
                JPasswordField p2 = new JPasswordField(20);
                JPanel panel = new JPanel(new GridLayout(0, 1, 4, 4));
                panel.add(new JLabel("Create a strong Master Password (min 10 chars, mixed types):"));
                panel.add(p1);
                panel.add(new JLabel("Confirm Master Password:"));
                panel.add(p2);

                int res = JOptionPane.showConfirmDialog(this, panel, "Initialize Encrypted Vault", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (res == JOptionPane.OK_OPTION) {
                    sessionManager.setupMasterPassword(p1.getPassword(), p2.getPassword());
                    onVaultUnlocked();
                }
            } else {
                JPasswordField pf = new JPasswordField(20);
                int res = JOptionPane.showConfirmDialog(this, pf, "Enter Vault Master Password", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (res == JOptionPane.OK_OPTION) {
                    if (sessionManager.unlock(pf.getPassword())) {
                        onVaultUnlocked();
                    } else {
                        JOptionPane.showMessageDialog(this, "Incorrect Master Password. AES-GCM verification failed.", "Unlock Failed", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Vault Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onVaultUnlocked() {
        statusLabel.setText("Vault Status: UNLOCKED (AES-256-GCM Active)");
        statusLabel.setForeground(new Color(0, 128, 0));
        reloadFromDatabase();
    }

    private void reloadFromDatabase() {
        stopCellEditingIfActive();
        try {
            currentEntries = sessionManager.loadEntries();
            revealedPasswords.clear();
            refreshTable(searchField.getText().trim());
        } catch (Exception ex) {
            lockVaultUI();
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Session Locked", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void refreshTable(String query) {
        stopCellEditingIfActive();
        tableModel.setRowCount(0);
        String q = query.toLowerCase();
        for (VaultEntry entry : currentEntries) {
            boolean matches = q.isEmpty()
                || entry.getSiteName().toLowerCase().contains(q)
                || (entry.getSiteUrl() != null && entry.getSiteUrl().toLowerCase().contains(q))
                || entry.getLoginUsername().toLowerCase().contains(q);
            if (matches) {
                String displayPwd = revealedPasswords.getOrDefault(entry.getEntryId(), MASKED_PASSWORD);
                tableModel.addRow(new Object[]{
                    entry.getEntryId(),
                    entry.getSiteName(),
                    entry.getSiteUrl(),
                    entry.getLoginUsername(),
                    displayPwd,
                    entry.getNotes()
                });
            }
        }
    }

    private void togglePasswordVisibilityForRow(int row) {
        if (row < 0 || row >= tableModel.getRowCount()) return;
        if (!sessionManager.isUnlocked()) {
            promptUnlockOrSetup();
            return;
        }

        long entryId = ((Number) tableModel.getValueAt(row, 0)).longValue();
        if (revealedPasswords.containsKey(entryId)) {
            revealedPasswords.remove(entryId);
            tableModel.setValueAt(MASKED_PASSWORD, row, 4);
        } else {
            VaultEntry entry = currentEntries.stream()
                .filter(e -> e.getEntryId() == entryId)
                .findFirst()
                .orElse(null);
            if (entry == null) return;
            try {
                String plain = sessionManager.decryptEntryPassword(entry);
                revealedPasswords.put(entryId, plain);
                tableModel.setValueAt(plain, row, 4);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Decryption failed (tampered data or locked vault).", "Security Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private VaultEntry getSelectedEntry() {
        int row = entryTable.getSelectedRow();
        if (row < 0) return null;
        long id = ((Number) tableModel.getValueAt(row, 0)).longValue();
        return currentEntries.stream().filter(e -> e.getEntryId() == id).findFirst().orElse(null);
    }

    private void handleAddEntry() {
        if (!sessionManager.isUnlocked()) {
            promptUnlockOrSetup();
            return;
        }
        showEntryDialog(null);
    }

    private void handleEditEntry() {
        if (!sessionManager.isUnlocked()) {
            promptUnlockOrSetup();
            return;
        }
        VaultEntry selected = getSelectedEntry();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Select a credential row first.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        showEntryDialog(selected);
    }

    private void showEntryDialog(VaultEntry existing) {
        JTextField siteField = new JTextField(existing != null ? existing.getSiteName() : "", 22);
        JTextField urlField = new JTextField(existing != null && existing.getSiteUrl() != null ? existing.getSiteUrl() : "", 22);
        JTextField userField = new JTextField(existing != null ? existing.getLoginUsername() : "", 22);
        JPasswordField passField = new JPasswordField(18);
        char defaultEcho = passField.getEchoChar();

        JToggleButton dialogEyeBtn = new JToggleButton("👁");
        dialogEyeBtn.setToolTipText("Show / Hide Password");
        dialogEyeBtn.setMargin(new Insets(2, 6, 2, 6));
        dialogEyeBtn.addActionListener(e -> {
            if (dialogEyeBtn.isSelected()) {
                passField.setEchoChar((char) 0);
            } else {
                passField.setEchoChar(defaultEcho);
            }
        });

        JPanel passPanel = new JPanel(new BorderLayout(4, 0));
        passPanel.add(passField, BorderLayout.CENTER);
        passPanel.add(dialogEyeBtn, BorderLayout.EAST);

        JTextField notesField = new JTextField(existing != null && existing.getNotes() != null ? existing.getNotes() : "", 22);
        JButton genBtn = new JButton("Generate Strong Password");

        if (existing != null) {
            try {
                passField.setText(sessionManager.decryptEntryPassword(existing));
            } catch (Exception ignored) {}
        }

        genBtn.addActionListener(e -> {
            String generated = VaultCryptoService.generateStrongPassword(16);
            passField.setText(generated);
            passField.setEchoChar((char) 0);
            dialogEyeBtn.setSelected(true);
        });

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Website / Service Name*:"));
        form.add(siteField);
        form.add(new JLabel("Website URL:"));
        form.add(urlField);
        form.add(new JLabel("Login Username / Email*:"));
        form.add(userField);
        form.add(new JLabel("Password*:"));
        form.add(passPanel);
        form.add(new JLabel(""));
        form.add(genBtn);
        form.add(new JLabel("Notes:"));
        form.add(notesField);

        int res = JOptionPane.showConfirmDialog(this, form, existing == null ? "Add Vault Credential" : "Edit Vault Credential", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        String site = siteField.getText().trim();
        String loginUser = userField.getText().trim();
        char[] pwd = passField.getPassword();
        if (site.isEmpty() || loginUser.isEmpty() || pwd.length == 0) {
            JOptionPane.showMessageDialog(this, "Site Name, Login Username, and Password are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            if (existing == null) {
                sessionManager.addEntry(site, urlField.getText().trim(), loginUser, pwd, notesField.getText().trim());
            } else {
                sessionManager.updateEntry(existing.getEntryId(), site, urlField.getText().trim(), loginUser, pwd, notesField.getText().trim());
            }
            reloadFromDatabase();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Save failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleCopyPassword() {
        if (!sessionManager.isUnlocked()) {
            promptUnlockOrSetup();
            return;
        }
        VaultEntry selected = getSelectedEntry();
        if (selected == null) return;

        try {
            String plain = sessionManager.decryptEntryPassword(selected);
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(plain), null);
            statusLabel.setText("Password copied! Clipboard will auto-clear in 15 seconds.");

            Timer clearTimer = new Timer(15_000, e -> {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(""), null);
                if (sessionManager.isUnlocked()) {
                    statusLabel.setText("Vault Status: UNLOCKED (AES-256-GCM Active)");
                }
            });
            clearTimer.setRepeats(false);
            clearTimer.start();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Copy failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDeleteEntry() {
        if (!sessionManager.isUnlocked()) {
            promptUnlockOrSetup();
            return;
        }
        VaultEntry selected = getSelectedEntry();
        if (selected == null) return;

        int confirm = JOptionPane.showConfirmDialog(this, "Delete saved credentials for '" + selected.getSiteName() + "'?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            sessionManager.deleteEntry(selected.getEntryId());
            reloadFromDatabase();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Delete failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private class PasswordEyeCellRenderer extends JPanel implements TableCellRenderer {
        private final JLabel valueLabel = new JLabel();
        private final JButton eyeButton = new JButton("👁");

        PasswordEyeCellRenderer() {
            setLayout(new BorderLayout(4, 0));
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 4));
            eyeButton.setMargin(new Insets(1, 6, 1, 6));
            eyeButton.setFocusable(false);
            add(valueLabel, BorderLayout.CENTER);
            add(eyeButton, BorderLayout.EAST);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            String text = value != null ? value.toString() : MASKED_PASSWORD;
            valueLabel.setText(text);
            boolean revealed = !MASKED_PASSWORD.equals(text);
            valueLabel.setFont(new Font(Font.MONOSPACED, revealed ? Font.BOLD : Font.PLAIN, 12));
            eyeButton.setText(revealed ? "🙈" : "👁");

            if (isSelected) {
                setBackground(table.getSelectionBackground());
                valueLabel.setForeground(table.getSelectionForeground());
            } else {
                setBackground(table.getBackground());
                valueLabel.setForeground(table.getForeground());
            }
            return this;
        }
    }

    private class PasswordEyeCellEditor extends AbstractCellEditor implements TableCellEditor {
        private final JPanel panel = new JPanel(new BorderLayout(4, 0));
        private final JLabel valueLabel = new JLabel();
        private final JButton eyeButton = new JButton("👁");
        private int editingRow = -1;
        private String currentValue = MASKED_PASSWORD;

        PasswordEyeCellEditor() {
            panel.setOpaque(true);
            panel.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 4));
            eyeButton.setMargin(new Insets(1, 6, 1, 6));
            eyeButton.setFocusable(false);
            panel.add(valueLabel, BorderLayout.CENTER);
            panel.add(eyeButton, BorderLayout.EAST);

            eyeButton.addActionListener(e -> {
                int targetRow = editingRow;
                fireEditingStopped();
                togglePasswordVisibilityForRow(targetRow);
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            this.editingRow = row;
            this.currentValue = value != null ? value.toString() : MASKED_PASSWORD;
            valueLabel.setText(currentValue);
            boolean revealed = !MASKED_PASSWORD.equals(currentValue);
            valueLabel.setFont(new Font(Font.MONOSPACED, revealed ? Font.BOLD : Font.PLAIN, 12));
            eyeButton.setText(revealed ? "🙈" : "👁");
            panel.setBackground(table.getSelectionBackground());
            valueLabel.setForeground(table.getSelectionForeground());
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return currentValue;
        }
    }
}