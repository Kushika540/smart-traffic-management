package com.smarttraffic.service;

import com.smarttraffic.ai.*;
import com.smarttraffic.config.AppConfig;
import com.smarttraffic.db.DB;
import com.smarttraffic.edge.EdgeNode;
import com.smarttraffic.edge.EdgePayload;
import com.smarttraffic.edge.EdgePayload.RoadCount;

import java.sql.Timestamp;
import java.util.*;

/**
 * The central server's brain. Every edge result that arrives on /api/detections goes through process():
 *   1. update the edge node's heartbeat & health
 *   2. store vehicle counts and congestion (+ AI prediction)
 *   3. store AI detections above the confidence threshold
 *   4. route violations and emergency vehicles to their modules
 *   5. update parking and signboards
 *   6. compute the new signal plan (adaptive AI or fixed) and return it to the edge node
 */
public final class TrafficService {
    private static final CongestionPredictor predictor = new CongestionPredictor();
    private static volatile boolean apiPaused;                   // demo: simulate a network outage

    public static final Map<String, Integer> FINES = Map.of(
            "SIGNAL_JUMP", 1000, "SPEEDING", 2000, "WRONG_LANE", 500,
            "ILLEGAL_PARKING", 500, "NO_HELMET", 1000, "NO_SEATBELT", 1000);

    private TrafficService() {}

    public static boolean isApiPaused() { return apiPaused; }
    public static void setApiPaused(boolean paused) { apiPaused = paused; }

    public static EdgePayload.SignalPlan process(EdgePayload p) {
        Timestamp at = new Timestamp(p.timestamp);   // keep the original time, even for buffered data
        int inter = p.intersectionId;

        // 1. heartbeat + health (only for live messages)
        if (!p.replayed) {
            DB.update("UPDATE edge_nodes SET status = ?, last_heartbeat = NOW(), cpu_usage = ?, memory_usage = ?, "
                            + "latency_ms = ?, fps = ? WHERE node_id = ?",
                    p.latencyMs > 200 ? "DEGRADED" : "ONLINE", p.cpu, p.memory, p.latencyMs, p.fps, p.nodeId);
        }

        // 2. vehicle counts + density + prediction
        List<Object[]> counts = new ArrayList<>();
        int totalQueue = 0;
        double speedSum = 0;
        for (RoadCount rc : p.roads) {
            counts.add(new Object[]{inter, rc.road, rc.cars, rc.bikes, rc.buses, rc.trucks, rc.total(), at});
            totalQueue += rc.queue;
            speedSum += rc.avgSpeed;
        }
        DB.batch("INSERT INTO vehicle_count (intersection_id, road_name, cars, bikes, buses, trucks, total, recorded_at) "
                + "VALUES (?,?,?,?,?,?,?,?)", counts);

        String mode = String.valueOf(DB.value("SELECT mode FROM traffic_signals WHERE intersection_id = ? LIMIT 1", inter));
        CongestionLevel level = CongestionLevel.fromOccupancy(p.occupancy);
        CongestionLevel predicted = predictor.addAndPredict(inter, p.occupancy);
        DB.update("INSERT INTO traffic_density (intersection_id, avg_speed, queue_length, occupancy, congestion_level, "
                        + "predicted_level, signal_mode, recorded_at) VALUES (?,?,?,?,?,?,?,?)",
                inter, Math.round(speedSum / p.roads.size() * 10) / 10.0, totalQueue,
                Math.round(p.occupancy * 10) / 10.0, level.name(), predicted.name(), mode, at);

        // 3. AI detections - discard low-confidence boxes (lambda filter)
        double threshold = AppConfig.getDouble("ai.confidenceThreshold");
        List<Detection> confident = p.detections.stream().filter(d -> d.confidence >= threshold).toList();
        List<Object[]> rows = new ArrayList<>();
        for (Detection d : confident) {
            rows.add(new Object[]{p.nodeId, inter, d.cameraId, d.type, d.objectClass, d.confidence, d.imageRef, at});
        }
        DB.batch("INSERT INTO ai_detections (node_id, intersection_id, camera_id, detection_type, object_class, "
                + "confidence, image_ref, detected_at) VALUES (?,?,?,?,?,?,?,?)", rows);

        // 4. violations -> pending officer verification;  emergency vehicles -> signal pre-emption
        for (Detection d : confident) {
            if (d.type.equals("VIOLATION")) {
                DB.update("INSERT INTO traffic_violations (intersection_id, violation_type, vehicle_number, image_ref, "
                                + "fine_amount, confidence, source, detected_at) VALUES (?,?,?,?,?,?,'AI',?)",
                        inter, d.objectClass, d.vehicleNumber, d.imageRef, FINES.get(d.objectClass), d.confidence, at);
            } else if (d.type.equals("EMERGENCY") && !p.replayed) {
                EmergencyService.requestFromCamera(inter, d.road, d.objectClass);
            }
        }

        // 5. parking + signboards
        if (p.parkingId != null) {
            DB.update("UPDATE parking_status SET occupied = ?, ev_occupied = ? WHERE parking_id = ?",
                    p.parkingOccupied, p.evOccupied, p.parkingId);
        }
        if (!p.replayed) updateSignboard(inter, level);

        // 6. signal plan
        if (!p.replayed && (mode.equals("ADAPTIVE") || mode.equals("FIXED"))) {
            applySignalPlan(inter, mode, p);
        }
        return currentPlan(inter);
    }

    private static void applySignalPlan(int inter, String mode, EdgePayload p) {
        int cycle = AppConfig.getInt("signal.cycleSeconds");
        int yellow = 4;
        int[] demand = new int[p.roads.size()];
        for (int i = 0; i < demand.length; i++) demand[i] = p.roads.get(i).queue + p.roads.get(i).total();

        SignalController controller = mode.equals("ADAPTIVE")
                ? new AdaptiveAIController(AppConfig.getInt("signal.minGreen"), AppConfig.getInt("signal.maxGreen"))
                : new FixedController();
        int[] greens = controller.greenTimes(demand, cycle, yellow);

        List<Object[]> updates = new ArrayList<>();
        for (int i = 0; i < greens.length; i++) {
            String road = p.roads.get(i).road;
            String state = road.equals(p.activeRoad) ? "GREEN" : "RED";
            updates.add(new Object[]{greens[i], yellow, cycle - greens[i] - yellow, state, inter, road});
        }
        DB.batch("UPDATE traffic_signals SET green_sec = ?, yellow_sec = ?, red_sec = ?, current_state = ? "
                + "WHERE intersection_id = ? AND road_name = ? AND mode IN ('ADAPTIVE','FIXED')", updates);
    }

    public static EdgePayload.SignalPlan currentPlan(int inter) {
        EdgePayload.SignalPlan plan = new EdgePayload.SignalPlan();
        plan.greens = new HashMap<>();
        for (Object[] r : DB.query("SELECT road_name, green_sec, mode FROM traffic_signals WHERE intersection_id = ?", inter)) {
            plan.greens.put((String) r[0], ((Number) r[1]).intValue());
            plan.mode = (String) r[2];
        }
        if (plan.greens.isEmpty()) for (String road : EdgeNode.ROADS) plan.greens.put(road, 26);
        return plan;
    }

    /** Heavy congestion -> automatic alert on the junction's display board; back to normal when it clears. */
    private static void updateSignboard(int inter, CongestionLevel level) {
        if (level == CongestionLevel.RED) {
            DB.update("UPDATE digital_signboards b JOIN traffic_intersections i ON i.intersection_id = b.intersection_id "
                    + "SET b.message_type = 'CONGESTION', b.auto_generated = TRUE, "
                    + "b.message = CONCAT('Heavy congestion at ', i.name, '. Please use alternate routes.') "
                    + "WHERE b.intersection_id = ? AND b.message_type IN ('INFO','CONGESTION')", inter);
        } else if (level == CongestionLevel.GREEN || level == CongestionLevel.YELLOW) {
            DB.update("UPDATE digital_signboards SET message_type = 'INFO', auto_generated = FALSE, "
                    + "message = 'Drive safely. Follow lane discipline.' "
                    + "WHERE intersection_id = ? AND message_type = 'CONGESTION' AND auto_generated = TRUE", inter);
        }
    }
}
