package com.smarttraffic.ui;

import com.smarttraffic.service.AuthService;
import com.smarttraffic.service.Session;

import javax.swing.*;
import java.awt.*;

/** Screen 2: login. */
public class LoginFrame extends JFrame {
    private final JTextField username = new JTextField(18);
    private final JPasswordField password = new JPasswordField(18);

    public LoginFrame() {
        super("Smart Traffic - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(24, 30, 24, 30));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(4, 0, 4, 0);

        form.add(UI.title("Sign in"), g);
        form.add(UI.muted("Demo: admin / admin123"), g);
        form.add(new JLabel("Username"), g);
        form.add(username, g);
        form.add(new JLabel("Password"), g);
        form.add(password, g);
        JButton login = new JButton("Login");
        login.setBackground(UI.ACCENT);
        login.setForeground(Color.WHITE);
        g.insets = new Insets(14, 0, 0, 0);
        form.add(login, g);

        login.addActionListener(e -> doLogin());
        getRootPane().setDefaultButton(login);   // Enter key = Login

        setContentPane(form);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void doLogin() {
        UI.run(this, () -> {
            Session.User user = AuthService.login(username.getText().trim(), new String(password.getPassword()), "DESKTOP");
            if (user == null) {
                JOptionPane.showMessageDialog(this, "Invalid username or password", "Login failed", JOptionPane.WARNING_MESSAGE);
                password.setText("");
                return;
            }
            Session.set(user);
            dispose();
            new MainFrame().setVisible(true);
        });
    }
}
