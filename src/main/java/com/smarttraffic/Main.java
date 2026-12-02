package com.smarttraffic;

import com.smarttraffic.db.DB;
import com.smarttraffic.edge.EdgeSimulatorManager;
import com.smarttraffic.ui.LoginFrame;
import com.smarttraffic.ui.SplashScreen;
import com.smarttraffic.ui.UI;
import com.smarttraffic.web.WebServer;

import javax.swing.*;

/**
 * Starts everything:
 *   1. checks the MySQL connection
 *   2. starts the embedded web server (web dashboard + /api/detections)
 *   3. starts one simulated edge node thread per intersection
 *   4. shows the splash screen, then the login window
 * Run with --headless to start only the server and simulators (no windows).
 */
public class Main {
    public static void main(String[] args) throws Exception {
        boolean headless = args.length > 0 && args[0].equals("--headless");
        if (!headless) UI.installLookAndFeel();
        SplashScreen splash = headless ? null : SplashScreen.showSplash();

        try {
            step(splash, "Connecting to MySQL...", 15);
            DB.connect().close();
            step(splash, "Starting web server and edge API...", 45);
            WebServer.start();
            step(splash, "Starting edge node simulators...", 75);
            EdgeSimulatorManager.start();
            step(splash, "Ready", 100);
        } catch (Exception e) {
            String msg = "Startup failed: " + e.getMessage()
                    + "\n\nCheck that MySQL is running, schema.sql was loaded, and db.password in config.properties is correct.";
            if (headless) { System.err.println(msg); System.exit(1); }
            if (splash != null) splash.dispose();
            JOptionPane.showMessageDialog(null, msg, "Smart Traffic", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            EdgeSimulatorManager.stop();
            WebServer.stop();
        }));

        if (headless) {
            System.out.println("Server running. Web dashboard: http://localhost:8080/login");
            Thread.currentThread().join();
        } else {
            Thread.sleep(400);
            SwingUtilities.invokeLater(() -> {
                splash.dispose();
                new LoginFrame().setVisible(true);
            });
        }
    }

    private static void step(SplashScreen splash, String text, int percent) {
        if (splash != null) splash.progress(text, percent);
        else System.out.println(text);
    }
}
