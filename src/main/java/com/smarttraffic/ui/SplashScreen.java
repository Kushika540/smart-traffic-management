package com.smarttraffic.ui;

import javax.swing.*;
import java.awt.*;

/** Screen 1: splash with a progress bar while the system starts. */
public class SplashScreen extends JWindow {
    private final JProgressBar bar = new JProgressBar(0, 100);
    private final JLabel status = new JLabel("Starting...");

    public static SplashScreen showSplash() {
        SplashScreen s = new SplashScreen();
        s.setVisible(true);
        return s;
    }

    private SplashScreen() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(UI.NAVY);
        p.setBorder(BorderFactory.createEmptyBorder(30, 30, 24, 30));

        JLabel title = new JLabel("Smart Traffic");
        title.setFont(new Font("Segoe UI", Font.BOLD, 30));
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("AI-Powered Traffic Management using Edge Computing");
        sub.setForeground(new Color(184, 194, 214));
        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.add(title);
        text.add(sub);

        status.setForeground(new Color(184, 194, 214));
        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setOpaque(false);
        bottom.add(bar, BorderLayout.NORTH);
        bottom.add(status, BorderLayout.SOUTH);

        p.add(text, BorderLayout.CENTER);
        p.add(bottom, BorderLayout.SOUTH);
        setContentPane(p);
        setSize(520, 220);
        setLocationRelativeTo(null);
    }

    public void progress(String text, int percent) {
        SwingUtilities.invokeLater(() -> {
            status.setText(text);
            bar.setValue(percent);
        });
    }
}
