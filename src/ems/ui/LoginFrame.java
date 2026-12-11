package ems.ui;

import ems.model.UserSession;
import ems.util.EMSException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;

/**
 * Login window (Phase 7).
 *
 * Authentication itself happens in LoginService - this class only collects
 * the username, hides the password behind a JPasswordField, and routes the
 * resulting UserSession to the matching dashboard. No password text ever
 * appears in GUI code, logs or labels.
 */
public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient AppContext context;
    private final JTextField usernameField = new JTextField(16);
    private final JPasswordField passwordField = new JPasswordField(16);

    public LoginFrame(AppContext context) {
        super("Employee Management System - Login");
        this.context = context;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(460, 540);
        setResizable(false);
        setLocationRelativeTo(null); // center on screen

        JPanel background = new JPanel(new BorderLayout());
        background.setBackground(Theme.SIDEBAR);

        JPanel card = Theme.card();
        card.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridy = 0;
        JLabel logo = new JLabel("EMS", JLabel.CENTER);
        logo.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 64));
        logo.setForeground(Theme.ACCENT);
        card.add(logo, gbc);

        gbc.gridy = 1;
        JLabel appTitle = new JLabel("Employee Management", JLabel.CENTER);
        appTitle.setFont(Theme.H2);
        appTitle.setForeground(Theme.TEXT);
        card.add(appTitle, gbc);

        gbc.gridy = 2;
        JLabel payrollTitle = new JLabel("and Payroll System", JLabel.CENTER);
        payrollTitle.setFont(Theme.H2);
        payrollTitle.setForeground(Theme.TEXT);
        card.add(payrollTitle, gbc);

        gbc.gridy = 3;
        card.add(Theme.muted("Sign in with your account"), gbc);

        gbc.gridy = 4;
        card.add(Theme.fieldLabel("Username"), gbc);
        gbc.gridy = 5;
        usernameField.setFont(Theme.BASE);
        card.add(usernameField, gbc);

        gbc.gridy = 6;
        card.add(Theme.fieldLabel("Password"), gbc);
        gbc.gridy = 7;
        passwordField.setFont(Theme.BASE);
        card.add(passwordField, gbc);

        gbc.gridy = 8;
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setBackground(Theme.CARD);
        JButton loginButton = new JButton("Login");
        Theme.stylePrimaryButton(loginButton);
        loginButton.addActionListener(this::onLogin);
        JButton clearButton = new JButton("Clear");
        Theme.styleActionButton(clearButton, Theme.MUTED);
        clearButton.addActionListener(this::onClear);
        buttons.add(loginButton);
        buttons.add(clearButton);
        card.add(buttons, gbc);

        gbc.gridy = 9;
        card.add(Theme.muted("Default admin: admin / admin123"), gbc);

        background.add(card, BorderLayout.CENTER);
        background.setBorder(BorderFactory.createEmptyBorder(40, 40, 40, 40));
        setContentPane(background);
        getRootPane().setDefaultButton(loginButton);
    }

    private void onLogin(ActionEvent event) {
        try {
            UserSession session = context.login()
                    .login(usernameField.getText().trim(), new String(passwordField.getPassword()));
            openDashboardFor(session);
        } catch (EMSException problem) {
            passwordField.setText("");
            UiUtil.showError(this, problem.getMessage());
        }
    }

    private void onClear(ActionEvent event) {
        usernameField.setText("");
        passwordField.setText("");
        usernameField.requestFocusInWindow();
    }

    /** Role-based routing: admins land on the admin dashboard, employees on theirs. */
    private void openDashboardFor(UserSession session) {
        // Clear credentials before switching windows; the fields are discarded
        // with this frame anyway, but wiping them also covers reused references.
        usernameField.setText("");
        passwordField.setText("");
        setVisible(false);
        dispose();
        if (session.isAdmin()) {
            new AdminDashboard(context, session).setVisible(true);
        } else {
            new EmployeeDashboard(context, session).setVisible(true);
        }
    }
}
