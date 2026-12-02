package com.smarttraffic.ui;

import com.smarttraffic.service.AuthService;
import com.smarttraffic.service.Session;
import com.smarttraffic.ui.screens.*;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Main window: sidebar menu (filtered by role) + one screen at a time (CardLayout).
 * A Swing Timer refreshes the visible screen every 3 seconds if it shows live data.
 */
public class MainFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, Screen> screens = new LinkedHashMap<>();
    private Screen current;
    private final Timer timer;

    public MainFrame() {
        super("Smart Traffic - AI Traffic Management (Edge Computing)");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1320, 800);
        setLocationRelativeTo(null);

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(UI.NAVY);
        sidebar.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));
        JLabel brand = new JLabel("Smart Traffic");
        brand.setForeground(Color.WHITE);
        brand.setFont(new Font("Segoe UI", Font.BOLD, 18));
        sidebar.add(brand);
        JLabel who = new JLabel(Session.get().fullName());
        who.setForeground(new Color(184, 194, 214));
        sidebar.add(who);
        sidebar.add(Box.createVerticalStrut(14));

        ButtonGroup group = new ButtonGroup();
        String first = null;
        for (Map.Entry<String, Supplier<Screen>> e : menu().entrySet()) {
            if (!allowed(e.getKey())) continue;
            Screen s = e.getValue().get();
            screens.put(e.getKey(), s);
            content.add((Component) s, e.getKey());
            JToggleButton b = navButton(e.getKey());
            b.addActionListener(ev -> show(e.getKey()));
            group.add(b);
            sidebar.add(b);
            sidebar.add(Box.createVerticalStrut(3));
            if (first == null) { first = e.getKey(); b.setSelected(true); }
        }
        sidebar.add(Box.createVerticalGlue());
        JButton logout = new JButton("Logout");
        logout.addActionListener(e -> logout());
        logout.setAlignmentX(LEFT_ALIGNMENT);
        sidebar.add(logout);

        add(sidebar, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        show(first);

        timer = new Timer(3000, e -> {
            if (current != null && current.live()) {
                try { current.refresh(); } catch (RuntimeException ignored) { /* keep the UI running */ }
            }
        });
        timer.start();
    }

    /** Menu label -> screen factory, in sidebar order. */
    private static Map<String, Supplier<Screen>> menu() {
        Map<String, Supplier<Screen>> m = new LinkedHashMap<>();
        m.put("Dashboard", DashboardScreen::new);
        m.put("Traffic Map", TrafficMapScreen::new);
        m.put("Intersections", IntersectionScreen::new);
        m.put("Signal Management", SignalScreen::new);
        m.put("Edge Node Monitor", EdgeNodeScreen::new);
        m.put("AI Detection Feed", DetectionFeedScreen::new);
        m.put("AI Model Manager", AiModelScreen::new);
        m.put("Emergency Console", EmergencyScreen::new);
        m.put("Parking", ParkingScreen::new);
        m.put("Violations", ViolationScreen::new);
        m.put("Signboards", SignboardScreen::new);
        m.put("Incidents", IncidentScreen::new);
        m.put("Reports", ReportScreen::new);
        m.put("Users", UserScreen::new);
        m.put("Settings & Backup", SettingsScreen::new);
        m.put("About", AboutScreen::new);
        return m;
    }

    /** Role-based access control: which roles see which screens. */
    private static boolean allowed(String screen) {
        return switch (screen) {
            case "Dashboard", "Traffic Map", "About" -> true;
            case "Intersections", "Signal Management", "Parking", "Signboards" -> Session.hasRole("ADMIN", "OPERATOR");
            case "Edge Node Monitor" -> Session.hasRole("ADMIN", "MAINTENANCE", "AI_ENGINEER");
            case "AI Detection Feed", "AI Model Manager" -> Session.hasRole("ADMIN", "AI_ENGINEER");
            case "Emergency Console" -> Session.hasRole("ADMIN", "EMERGENCY", "POLICE");
            case "Violations" -> Session.hasRole("ADMIN", "POLICE");
            case "Incidents" -> !Session.hasRole("AI_ENGINEER");
            case "Reports" -> !Session.hasRole("EMERGENCY");
            case "Settings & Backup" -> Session.hasRole("ADMIN", "AI_ENGINEER");
            default -> Session.hasRole("ADMIN");   // Users
        };
    }

    private void show(String name) {
        current = screens.get(name);
        cards.show(content, name);
        UI.run(this, current::refresh);
    }

    private JToggleButton navButton(String text) {
        JToggleButton b = new JToggleButton(text);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        b.setAlignmentX(LEFT_ALIGNMENT);
        b.setFocusPainted(false);
        return b;
    }

    private void logout() {
        if (JOptionPane.showConfirmDialog(this, "Log out?", "Logout", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        UI.run(this, () -> AuthService.logout(Session.username(), "DESKTOP"));
        Session.set(null);
        timer.stop();
        dispose();
        new LoginFrame().setVisible(true);
    }
}
