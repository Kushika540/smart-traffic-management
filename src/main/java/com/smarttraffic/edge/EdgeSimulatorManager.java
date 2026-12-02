package com.smarttraffic.edge;

import com.smarttraffic.db.DB;

import java.util.Map;
import java.util.concurrent.*;

/** Creates one simulated edge node per intersection and runs each on its own thread. */
public final class EdgeSimulatorManager {
    private static final Map<String, EdgeNode> nodes = new ConcurrentHashMap<>();
    private static ExecutorService pool;
    private static ScheduledExecutorService monitor;

    private EdgeSimulatorManager() {}

    public static synchronized void start() {
        if (pool != null) return;
        String sql = "SELECT n.node_id, n.device_type, i.intersection_id, i.name, "
                + "p.parking_id, p.total_slots, p.ev_slots "
                + "FROM traffic_intersections i JOIN edge_nodes n ON n.node_id = i.edge_node_id "
                + "LEFT JOIN parking_locations p ON p.intersection_id = i.intersection_id "
                + "WHERE i.status = 'ACTIVE'";
        for (Object[] r : DB.query(sql)) {
            String id = (String) r[0];
            int interId = ((Number) r[2]).intValue();
            double busyness = 13 + (interId * 7 % 9) * 1.3;     // some junctions are busier than others
            EdgeNode node = String.valueOf(r[1]).startsWith("Jetson")
                    ? new JetsonNode(id, interId, (String) r[3], busyness)
                    : new RaspberryPiNode(id, interId, (String) r[3], busyness);
            if (r[4] != null && !nodes.containsKey(id)) {
                node.parkingId = ((Number) r[4]).intValue();
                node.parkingTotal = ((Number) r[5]).intValue();
                node.parkingEv = ((Number) r[6]).intValue();
            }
            nodes.putIfAbsent(id, node);
        }
        pool = Executors.newFixedThreadPool(Math.max(1, nodes.size()), r -> {
            Thread t = new Thread(r, "edge-node");
            t.setDaemon(true);
            return t;
        });
        nodes.values().forEach(n -> pool.submit(new EdgeNodeSimulator(n)));

        monitor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "heartbeat-monitor");
            t.setDaemon(true);
            return t;
        });
        monitor.scheduleAtFixedRate(new HeartbeatMonitor(), 10, 5, TimeUnit.SECONDS);
        SensorLogger.log("Started " + nodes.size() + " edge node simulators");
    }

    /** Demo helper: make a node stop sending for N seconds (it goes OFFLINE, then recovers). */
    public static boolean simulateFailure(String nodeId, int seconds) {
        EdgeNode n = nodes.get(nodeId);
        if (n == null) return false;
        n.failFor(seconds);
        SensorLogger.log(nodeId + " simulated hardware failure for " + seconds + "s");
        return true;
    }

    public static synchronized void stop() {
        if (pool != null) pool.shutdownNow();
        if (monitor != null) monitor.shutdownNow();
        pool = null;
    }
}
