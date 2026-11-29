package com.finance.ui;

import com.finance.dto.UserSession;
import com.finance.exception.AppException;
import com.finance.service.AuthService;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.util.function.Consumer;

public class LoginFrame extends JFrame {

    private final transient AuthService authService;
    private final transient Consumer<UserSession> onSuccess;

    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JButton loginButton = new JButton("Sign in");
    private final JButton registerButton = new JButton("Register");

    public LoginFrame(AuthService authService, Consumer<UserSession> onSuccess) {
        super("Finance Tracker - Sign in");
        this.authService = authService;
        this.onSuccess = onSuccess;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setContentPane(buildContent());
        getRootPane().setDefaultButton(loginButton);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }


    private JPanel buildContent() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(20, 24, 20, 24));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0;
        c.gridy = 0;
        panel.add(new JLabel("Username:"), c);
        c.gridx = 1;
        panel.add(usernameField, c);

        c.gridx = 0;
        c.gridy = 1;
        panel.add(new JLabel("Password:"), c);
        c.gridx = 1;
        panel.add(passwordField, c);

        JPanel buttons = new JPanel();
        buttons.add(loginButton);
        buttons.add(registerButton);
        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 2;
        panel.add(buttons, c);

        loginButton.addActionListener(e -> doLogin());
        registerButton.addActionListener(e -> doRegister());
        return panel;
    }

    private void doLogin() {
        String password = readPassword();
        try {
            UserSession session = authService.login(usernameField.getText(), password);
            dispose();
            onSuccess.accept(session);
        } catch (AppException e) {
            ErrorHandler.show(this, e);
        }
    }

    private void doRegister() {
        String password = readPassword();
        try {
            UserSession session = authService.register(usernameField.getText(), password);
            JOptionPane.showMessageDialog(this,
                    "User '" + session.username() + "' registered. You can sign in now.",
                    "Registration", JOptionPane.INFORMATION_MESSAGE);
        } catch (AppException e) {
            ErrorHandler.show(this, e);
        }
    }

    /** Пароль берём как char[] и сразу затираем массив: в памяти не должен лежать лишнее время. */
    private String readPassword() {
        char[] chars = passwordField.getPassword();
        try {
            return new String(chars);
        } finally {
            Arrays.fill(chars, '\0');
        }
    }
}