package com.smarttraffic.ui.screens;

import com.smarttraffic.config.AppConfig;
import com.smarttraffic.ui.Screen;
import com.smarttraffic.ui.UI;

import javax.swing.*;
import java.awt.*;

/** Screen 18: about the system. */
public class AboutScreen extends JPanel implements Screen {
    public AboutScreen() {
        super(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        add(UI.title("About Smart Traffic"), BorderLayout.NORTH);
        JEditorPane text = new JEditorPane("text/html", """
                <html><body style='font-family:Segoe UI; font-size:12px'>
                <p><b>AI-Powered Smart Traffic Management System using Edge Computing</b> - Java microproject, version 1.0</p>
                <p><b>Architecture:</b> each intersection has an edge node that runs AI models on its camera feed locally and
                sends only the results (counts, congestion, detections) as JSON to the central server's REST endpoint
                <code>/api/detections</code>. The server stores them in MySQL, decides adaptive signal timings and returns
                the signal plan to the edge node. Desktop (Swing) and web (Servlet/JSP) dashboards show live data.</p>
                <p><b>Simulation:</b> edge nodes, cameras and AI models are simulated by Java threads producing realistic data.
                A real device (e.g. a Raspberry Pi running YOLO in Python) could POST to the same endpoint.</p>
                <p><b>Technology:</b> Java 17, Swing + FlatLaf, JDBC + MySQL 8, embedded Tomcat 10 (Servlets, JSP), Gson.</p>
                <p><b>Web dashboard:</b> http://localhost:%s/login</p>
                </body></html>""".formatted(AppConfig.get("web.port")));
        text.setEditable(false);
        add(new JScrollPane(text), BorderLayout.CENTER);
    }

    @Override public void refresh() { }
}
