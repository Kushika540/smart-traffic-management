package com.smarttraffic.service;

import com.smarttraffic.db.DB;

import javax.swing.table.TableModel;
import java.io.*;
import java.util.LinkedHashMap;
import java.util.Map;

/** All reports are plain SQL; the result goes straight into a JTable and can be exported to CSV. */
public final class ReportService {
    public static final Map<String, String> REPORTS = new LinkedHashMap<>();

    static {
        REPORTS.put("Daily Traffic Report",
                "SELECT i.name AS Intersection, SUM(v.total) AS Vehicles, SUM(v.cars) AS Cars, SUM(v.bikes) AS Bikes, "
                + "SUM(v.buses) AS Buses, SUM(v.trucks) AS Trucks FROM vehicle_count v "
                + "JOIN traffic_intersections i ON i.intersection_id = v.intersection_id "
                + "WHERE DATE(v.recorded_at) = CURDATE() GROUP BY i.name ORDER BY Vehicles DESC");
        REPORTS.put("Peak Hour Analysis",
                "SELECT HOUR(recorded_at) AS Hour, SUM(total) AS Vehicles FROM vehicle_count "
                + "WHERE DATE(recorded_at) = CURDATE() GROUP BY HOUR(recorded_at) ORDER BY Vehicles DESC");
        REPORTS.put("Vehicle Density Report",
                "SELECT i.name AS Intersection, ROUND(AVG(d.occupancy),1) AS `Avg Occupancy %`, "
                + "ROUND(AVG(d.queue_length),1) AS `Avg Queue`, ROUND(AVG(d.avg_speed),1) AS `Avg Speed km/h`, "
                + "SUM(d.congestion_level = 'RED') AS `Red Readings` FROM traffic_density d "
                + "JOIN traffic_intersections i ON i.intersection_id = d.intersection_id "
                + "WHERE DATE(d.recorded_at) = CURDATE() GROUP BY i.name ORDER BY `Avg Occupancy %` DESC");
        REPORTS.put("Signal Performance (Adaptive vs Fixed)",
                "SELECT signal_mode AS Mode, COUNT(*) AS Readings, ROUND(AVG(queue_length),1) AS `Avg Queue`, "
                + "ROUND(AVG(occupancy),1) AS `Avg Occupancy %`, ROUND(AVG(avg_speed),1) AS `Avg Speed km/h` "
                + "FROM traffic_density GROUP BY signal_mode");
        REPORTS.put("Congestion Prediction Accuracy",
                "SELECT i.name AS Intersection, COUNT(*) AS Predictions, "
                + "ROUND(100 * SUM(d.predicted_level = d.congestion_level) / COUNT(*), 1) AS `Same As Current %` "
                + "FROM traffic_density d JOIN traffic_intersections i ON i.intersection_id = d.intersection_id "
                + "GROUP BY i.name");
        REPORTS.put("Emergency Response Report",
                "SELECT p.priority_id AS ID, COALESCE(e.vehicle_number, 'Camera detected') AS Vehicle, "
                + "i.name AS Intersection, p.source AS Source, p.route AS Route, p.response_ms AS `Response ms`, "
                + "p.granted_at AS Granted, p.restored_at AS Restored FROM signal_priority p "
                + "JOIN traffic_intersections i ON i.intersection_id = p.intersection_id "
                + "LEFT JOIN emergency_vehicles e ON e.vehicle_id = p.vehicle_id ORDER BY p.priority_id DESC");
        REPORTS.put("Parking Utilization Report",
                "SELECT l.name AS Parking, l.total_slots AS Total, s.occupied AS Occupied, s.reserved AS Reserved, "
                + "ROUND(100 * s.occupied / l.total_slots, 1) AS `Utilization %`, "
                + "ROUND(s.occupied * l.rate_per_hour, 2) AS `Revenue / hour (Rs)` "
                + "FROM parking_locations l JOIN parking_status s ON s.parking_id = l.parking_id");
        REPORTS.put("Violation Summary",
                "SELECT violation_type AS Violation, COUNT(*) AS Total, SUM(verification = 'VERIFIED') AS Verified, "
                + "SUM(verification = 'PENDING') AS Pending, SUM(verification = 'REJECTED') AS Rejected, "
                + "SUM(IF(verification = 'VERIFIED', fine_amount, 0)) AS `Fines (Rs)` "
                + "FROM traffic_violations GROUP BY violation_type");
        REPORTS.put("AI Detection Accuracy",
                "SELECT detection_type AS Type, object_class AS Class, COUNT(*) AS Detections, "
                + "ROUND(AVG(confidence), 3) AS `Avg Confidence` FROM ai_detections "
                + "GROUP BY detection_type, object_class ORDER BY Detections DESC");
        REPORTS.put("Edge Node Health Report",
                "SELECT n.node_id AS Node, n.device_type AS Device, i.name AS Intersection, n.status AS Status, "
                + "n.latency_ms AS `Latency ms`, n.cpu_usage AS `CPU %`, n.fps AS FPS, "
                + "CONCAT(m.model_name, ' v', m.version) AS Model, "
                + "(SELECT COUNT(*) FROM incident_reports r WHERE r.incident_type = 'EDGE_NODE_FAILURE' "
                + " AND r.intersection_id = i.intersection_id) AS Failures "
                + "FROM edge_nodes n LEFT JOIN traffic_intersections i ON i.edge_node_id = n.node_id "
                + "LEFT JOIN ai_models m ON m.model_id = n.model_id ORDER BY n.node_id");
        REPORTS.put("Intersection Health Report",
                "SELECT i.name AS Intersection, i.status AS Status, n.status AS `Edge Node`, "
                + "(SELECT COUNT(*) FROM iot_sensors s WHERE s.intersection_id = i.intersection_id AND s.status = 'FAULTY') AS `Faulty Sensors`, "
                + "(SELECT COUNT(*) FROM incident_reports r WHERE r.intersection_id = i.intersection_id AND r.status <> 'RESOLVED') AS `Open Incidents` "
                + "FROM traffic_intersections i LEFT JOIN edge_nodes n ON n.node_id = i.edge_node_id");
        REPORTS.put("Hourly Analytics (traffic_analytics)",
                "SELECT i.name AS Intersection, a.stat_date AS Date, a.stat_hour AS Hour, a.total_vehicles AS Vehicles, "
                + "a.avg_occupancy AS `Avg Occupancy %`, a.avg_speed AS `Avg Speed` FROM traffic_analytics a "
                + "JOIN traffic_intersections i ON i.intersection_id = a.intersection_id "
                + "ORDER BY a.stat_date DESC, a.stat_hour DESC, i.name");
    }

    private ReportService() {}

    /** Aggregate raw readings into hourly rows in traffic_analytics (safe to run repeatedly). */
    public static void refreshAnalytics() {
        DB.update("INSERT INTO traffic_analytics (intersection_id, stat_date, stat_hour, total_vehicles, avg_occupancy, avg_speed) "
                + "SELECT v.intersection_id, DATE(v.recorded_at), HOUR(v.recorded_at), SUM(v.total), "
                + "  (SELECT ROUND(AVG(d.occupancy),1) FROM traffic_density d WHERE d.intersection_id = v.intersection_id "
                + "     AND DATE(d.recorded_at) = DATE(v.recorded_at) AND HOUR(d.recorded_at) = HOUR(v.recorded_at)), "
                + "  (SELECT ROUND(AVG(d.avg_speed),1) FROM traffic_density d WHERE d.intersection_id = v.intersection_id "
                + "     AND DATE(d.recorded_at) = DATE(v.recorded_at) AND HOUR(d.recorded_at) = HOUR(v.recorded_at)) "
                + "FROM vehicle_count v GROUP BY v.intersection_id, DATE(v.recorded_at), HOUR(v.recorded_at) "
                + "ON DUPLICATE KEY UPDATE total_vehicles = VALUES(total_vehicles), "
                + "avg_occupancy = VALUES(avg_occupancy), avg_speed = VALUES(avg_speed)");
    }

    public static void exportCsv(TableModel model, File file) throws IOException {
        try (PrintWriter w = new PrintWriter(new FileWriter(file))) {
            String[] cells = new String[model.getColumnCount()];
            for (int c = 0; c < cells.length; c++) cells[c] = csv(model.getColumnName(c));
            w.println(String.join(",", cells));
            for (int r = 0; r < model.getRowCount(); r++) {
                for (int c = 0; c < cells.length; c++) cells[c] = csv(model.getValueAt(r, c));
                w.println(String.join(",", cells));
            }
        }
    }

    private static String csv(Object value) {
        String s = value == null ? "" : value.toString();
        return s.contains(",") || s.contains("\"") ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }
}
