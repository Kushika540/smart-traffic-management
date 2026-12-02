package com.smarttraffic.ui.screens;

import com.smarttraffic.db.DB;
import com.smarttraffic.service.DashboardQueries;
import com.smarttraffic.ui.Screen;
import com.smarttraffic.ui.UI;

import javax.swing.*;
import java.awt.*;

/** Screen 3: city overview - KPIs, live congestion per intersection, latest alerts. */
public class DashboardScreen extends JPanel implements Screen {
    private final JLabel intersections = new JLabel(), nodes = new JLabel(), detections = new JLabel(),
            violations = new JLabel(), emergencies = new JLabel(), incidents = new JLabel();
    private final JTable live = UI.table();
    private final JTable alerts = UI.table();

    public DashboardScreen() {
        super(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.add(UI.title("City Traffic Dashboard"), BorderLayout.NORTH);
        JPanel kpis = new JPanel(new GridLayout(1, 6, 10, 0));
        kpis.add(UI.kpiCard("Intersections", intersections));
        kpis.add(UI.kpiCard("Edge nodes online", nodes));
        kpis.add(UI.kpiCard("AI detections today", detections));
        kpis.add(UI.kpiCard("Violations to verify", violations));
        kpis.add(UI.kpiCard("Emergency overrides", emergencies));
        kpis.add(UI.kpiCard("Open incidents", incidents));
        top.add(kpis, BorderLayout.CENTER);

        JPanel liveBox = new JPanel(new BorderLayout(0, 6));
        liveBox.add(UI.muted("Live congestion (Green < 30% occupancy < Yellow < 55% < Orange < 75% < Red). "
                + "Predicted = AI forecast for the next readings."), BorderLayout.NORTH);
        liveBox.add(new JScrollPane(live), BorderLayout.CENTER);

        JPanel alertBox = new JPanel(new BorderLayout(0, 6));
        alertBox.add(UI.muted("Active alerts on signboards"), BorderLayout.NORTH);
        alertBox.add(new JScrollPane(alerts), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, liveBox, alertBox);
        split.setResizeWeight(0.7);
        split.setBorder(null);

        add(top, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
    }

    @Override public boolean live() { return true; }

    @Override
    public void refresh() {
        DashboardQueries.Kpis k = DashboardQueries.kpis();
        intersections.setText(String.valueOf(k.intersections()));
        nodes.setText(k.nodesOnline() + " / " + k.nodesTotal());
        detections.setText(String.valueOf(k.detectionsToday()));
        violations.setText(String.valueOf(k.pendingViolations()));
        emergencies.setText(String.valueOf(k.activeEmergencies()));
        incidents.setText(String.valueOf(k.openIncidents()));
        live.setModel(DB.table(DashboardQueries.LIVE_INTERSECTIONS));
        alerts.setModel(DB.table("SELECT location AS Board, message_type AS Type, message AS Message, updated_at AS Since "
                + "FROM digital_signboards WHERE message_type <> 'INFO' ORDER BY updated_at DESC"));
    }
}
