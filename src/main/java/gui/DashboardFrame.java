package gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class DashboardFrame extends JDialog {
    public DashboardFrame(MainFrame owner, String username) {
        super(owner, "Dashboard", false);
        setSize(420, 210);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(8, 8));

        JLabel welcome = new JLabel("Welcome, " + username + "!", SwingConstants.CENTER);
        welcome.setFont(new Font("SansSerif", Font.BOLD, 20));
        add(welcome, BorderLayout.NORTH);

        JLabel status = new JLabel("You have successfully authenticated.", SwingConstants.CENTER);
        add(status, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 8));
        JButton openVaultButton = new JButton("Open Encrypted Password Vault");
        JButton closeButton = new JButton("Logout");

        openVaultButton.addActionListener(e -> new VaultFrame(username).setVisible(true));
        closeButton.addActionListener(e -> dispose());

        buttonPanel.add(openVaultButton);
        buttonPanel.add(closeButton);
        add(buttonPanel, BorderLayout.SOUTH);
    }
}