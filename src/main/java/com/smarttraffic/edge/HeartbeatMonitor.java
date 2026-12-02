package com.smarttraffic.edge;

import com.smarttraffic.db.DB;

/**
 * Runs every 5 s on the server. Any node that has not reported for 15 s is marked OFFLINE
 * and an EDGE_NODE_FAILURE incident is raised for the maintenance team.
 */
public class HeartbeatMonitor implements Runnable {
    @Override
    public void run() {
        try {
            var lost = DB.query("SELECT n.node_id, i.intersection_id FROM edge_nodes n "
                    + "LEFT JOIN traffic_intersections i ON i.edge_node_id = n.node_id "
                    + "WHERE n.status <> 'OFFLINE' AND n.last_heartbeat < NOW() - INTERVAL 15 SECOND");
            for (Object[] r : lost) {
                DB.update("UPDATE edge_nodes SET status = 'OFFLINE' WHERE node_id = ?", r[0]);
                DB.update("INSERT INTO incident_reports (intersection_id, incident_type, description, reported_by) "
                        + "VALUES (?, 'EDGE_NODE_FAILURE', ?, 'system')", r[1], "Edge node " + r[0] + " missed heartbeats");
                SensorLogger.log("HEARTBEAT LOST " + r[0] + " -> marked OFFLINE");
            }
        } catch (RuntimeException e) {
            SensorLogger.log("Heartbeat monitor error: " + e.getMessage());
        }
    }
}
