package com.smarttraffic.service;

import com.smarttraffic.db.DB;

import java.util.List;

/** Queries shared by the Swing dashboard and the web dashboard. */
public final class DashboardQueries {
    private DashboardQueries() {}

    /** Latest reading for every intersection. */
    public static final String LIVE_INTERSECTIONS =
            "SELECT i.intersection_id AS ID, i.name AS Intersection, n.node_id AS `Edge Node`, n.status AS `Node Status`, "
            + "(SELECT s.mode FROM traffic_signals s WHERE s.intersection_id = i.intersection_id LIMIT 1) AS `Signal Mode`, "
            + "d.congestion_level AS Congestion, d.predicted_level AS Predicted, d.occupancy AS `Occupancy %`, "
            + "d.queue_length AS Queue, d.avg_speed AS `Speed km/h`, d.recorded_at AS Updated "
            + "FROM traffic_intersections i LEFT JOIN edge_nodes n ON n.node_id = i.edge_node_id "
            + "LEFT JOIN traffic_density d ON d.density_id = "
            + "  (SELECT MAX(density_id) FROM traffic_density x WHERE x.intersection_id = i.intersection_id) "
            + "ORDER BY i.intersection_id";

    public record Kpis(long intersections, long nodesOnline, long nodesTotal, long detectionsToday,
                       long pendingViolations, int activeEmergencies, long openIncidents) {}

    public static Kpis kpis() {
        List<Object[]> r = DB.query("SELECT "
                + "(SELECT COUNT(*) FROM traffic_intersections), "
                + "(SELECT COUNT(*) FROM edge_nodes WHERE status <> 'OFFLINE'), "
                + "(SELECT COUNT(*) FROM edge_nodes), "
                + "(SELECT COUNT(*) FROM ai_detections WHERE detected_at >= CURDATE()), "
                + "(SELECT COUNT(*) FROM traffic_violations WHERE verification = 'PENDING'), "
                + "(SELECT COUNT(*) FROM incident_reports WHERE status <> 'RESOLVED')");
        Object[] v = r.get(0);
        return new Kpis(n(v[0]), n(v[1]), n(v[2]), n(v[3]), n(v[4]), EmergencyService.activeCount(), n(v[5]));
    }

    private static long n(Object o) { return o == null ? 0 : ((Number) o).longValue(); }
}
