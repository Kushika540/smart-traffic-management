package com.smarttraffic.ui.screens;

import com.smarttraffic.db.DB;
import com.smarttraffic.service.Audit;
import com.smarttraffic.service.Session;
import com.smarttraffic.service.TrafficService;
import com.smarttraffic.ui.TablePanel;
import com.smarttraffic.ui.UI;

import javax.swing.*;

/**
 * Screen 12: AI-detected violations wait for an officer to verify or reject them
 * (human-in-the-loop: the AI never fines anyone on its own).
 */
public class ViolationScreen extends TablePanel {
    private final JComboBox<String> show = new JComboBox<>(new String[]{"PENDING", "VERIFIED", "REJECTED", "ALL"});

    public ViolationScreen() {
        super("Traffic Violations", "AI detections are PENDING until an officer verifies them");
        show.addActionListener(e -> UI.run(this, this::refresh));
        toolbar.add(new JLabel("Show:"));
        toolbar.add(show);
        button("Verify", () -> decide("VERIFIED"));
        button("Reject", () -> decide("REJECTED"));
        button("Add Manual Violation", this::addManual);
    }

    @Override public boolean live() { return true; }

    @Override
    protected String sql() {
        return "SELECT v.violation_id AS ID, v.detected_at AS Time, i.name AS Intersection, v.violation_type AS Violation, "
                + "v.vehicle_number AS Vehicle, v.confidence AS `AI Confidence`, v.source AS Source, "
                + "v.fine_amount AS `Fine Rs`, v.verification AS Status, v.verified_by AS `Verified By`, v.image_ref AS Image "
                + "FROM traffic_violations v JOIN traffic_intersections i ON i.intersection_id = v.intersection_id "
                + "WHERE (? = 'ALL' OR v.verification = ?) ORDER BY v.violation_id DESC LIMIT 500";
    }

    @Override
    protected Object[] params() {
        Object s = show.getSelectedItem();
        return new Object[]{s, s};
    }

    private void decide(String status) {
        Object id = selected(0);
        DB.update("UPDATE traffic_violations SET verification = ?, verified_by = ? WHERE violation_id = ?",
                status, Session.username(), id);
        Audit.log("VIOLATION_" + status, "Violation " + id + " " + selected(4));
    }

    private void addManual() {
        String[] inters = DB.query("SELECT CONCAT(intersection_id, ' - ', name) FROM traffic_intersections").stream()
                .map(r -> (String) r[0]).toArray(String[]::new);
        String[] types = TrafficService.FINES.keySet().stream().sorted().toArray(String[]::new);
        String[] v = UI.form(this, "Record violation", new String[]{"Intersection", "Violation", "Vehicle number"},
                new Object[]{inters, types, "KA01"});
        if (v == null) return;
        DB.update("INSERT INTO traffic_violations (intersection_id, violation_type, vehicle_number, fine_amount, source, "
                        + "verification, verified_by) VALUES (?,?,?,?, 'MANUAL', 'VERIFIED', ?)",
                Integer.parseInt(v[0].split(" - ")[0]), v[1], v[2].toUpperCase(), TrafficService.FINES.get(v[1]), Session.username());
        Audit.log("VIOLATION_MANUAL", v[1] + " " + v[2]);
    }
}
