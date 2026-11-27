package gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import auth.LoginAttemptManager;
import auth.LoginService;
import auth.RegistrationService;
import database.UserRepository;

public class MainFrame extends JFrame {
    private final UserRepository repository = new UserRepository();
    private final RegistrationService registration = new RegistrationService(repository);
    private final LoginAttemptManager attempts = new LoginAttemptManager(repository);
    private final LoginService login = new LoginService(repository, attempts);

    public MainFrame() {
        super("SecureAuth - Password Authentication");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(560, 290);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(12, 12));

        JLabel title = new JLabel("Secure Password Authentication", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        add(title, BorderLayout.NORTH);

        add(new JLabel("<html><center>PBKDF2-HMAC-SHA-256 password protection<br>with unique random salts</center></html>", SwingConstants.CENTER), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout());
        JButton l = new JButton("Login");
        JButton r = new JButton("Create account");
        JButton a = new JButton("Security analysis");
        JButton admin = new JButton("Database / Admin Access");

        l.addActionListener(e -> new LoginFrame(this, login).setVisible(true));
        r.addActionListener(e -> new RegisterFrame(this, registration).setVisible(true));
        a.addActionListener(e -> new SecurityAnalysisFrame(this).setVisible(true));
        admin.addActionListener(e -> new AdminAccessFrame(this).setVisible(true));

        buttons.add(l);
        buttons.add(r);
        buttons.add(a);
        buttons.add(admin);
        add(buttons, BorderLayout.SOUTH);
    }

    public void showDashboard(String username) {
        new DashboardFrame(this, username).setVisible(true);
    }
}