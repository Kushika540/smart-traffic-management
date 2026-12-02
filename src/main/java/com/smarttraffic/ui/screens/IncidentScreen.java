package com.smarttraffic.ui.screens;

import com.smarttraffic.db.DB;
import com.smarttraffic.service.Audit;
import com.smarttraffic.service.Session;
import com.smarttraffic.ui.TablePanel;
import com.smarttraffic.ui.UI;

/** Screen 14: accidents, breakdowns, signal faults and edge node failures (raised automatically). */
public class IncidentScreen extends TablePanel {
    public IncidentScreen() {
        super("Incident Management", "Edge node failures are raised automatically by the heartbeat monitor");
        button("Report Incident", this::report);
        button("Mark In Progress", () -> setStatus("IN_PROGRESS"));
        button("Resolve", () -> setStatus("RESOLVED"));
    }

    @Override public boolean live() { return true; }

    @Override
    protected String sql() {
        return "SELECT r.incident_id AS ID, r.reported_at AS Reported, i.name AS Intersection, r.incident_type AS Type, "
                + "r.description AS Description, r.status AS Status, r.reported_by AS `Reported By`, r.resolved_at AS Resolved "
                + "FROM incident_reports r LEFT JOIN traffic_intersections i ON i.intersection_id = r.intersection_id "
                + "ORDER BY (r.status = 'RESOLVED'), r.incident_id DESC";
    }

    private void report() {
        String[] inters = DB.query("SELECT CONCAT(intersection_id, ' - ', name) FROM traffic_intersections").stream()
                .map(r -> (String) r[0]).toArray(String[]::new);
        String[] v = UI.form(this, "Report incident", new String[]{"Intersection", "Type", "Description"},
                new Object[]{inters, new String[]{"ACCIDENT", "BREAKDOWN", "ROAD_BLOCK", "SIGNAL_FAULT", "EDGE_NODE_FAILURE"}, ""});
        if (v == null) return;
        DB.update("INSERT INTO incident_reports (intersection_id, incident_type, description, reported_by) VALUES (?,?,?,?)",
                Integer.parseInt(v[0].split(" - ")[0]), v[1], v[2], Session.username());
        Audit.log("INCIDENT_REPORT", v[1] + ": " + v[2]);
    }

    private void setStatus(String status) {
        Object id = selected(0);
        DB.update("UPDATE incident_reports SET status = ?, resolved_at = IF(? = 'RESOLVED', NOW(), NULL) WHERE incident_id = ?",
                status, status, id);
        Audit.log("INCIDENT_" + status, "Incident " + id);
    }
}
