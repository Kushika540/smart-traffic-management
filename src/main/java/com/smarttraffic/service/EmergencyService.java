package com.smarttraffic.service;

import com.smarttraffic.config.AppConfig;
import com.smarttraffic.db.DB;
import com.smarttraffic.edge.SensorLogger;

import java.util.*;
import java.util.concurrent.*;

/**
 * Emergency vehicle priority.
 * Requests (from AI cameras or the Emergency Console) go into a PriorityQueue:
 * ambulance first, then fire engine, then police. A worker thread takes the most urgent request,
 * turns every signal on its route to EMERGENCY (green for the vehicle), and restores normal
 * operation after emergency.holdSeconds.
 */
public final class EmergencyService {

    public static final class Request implements Comparable<Request> {
        final String vehicleType;   // AMBULANCE, FIRE_ENGINE, POLICE
        final Integer vehicleId;    // null when spotted by a camera
        final List<Integer> route;
        final String approachRoad;  // road that gets green (camera requests)
        final String source;        // AI_CAMERA or CONSOLE
        final long createdAt = System.currentTimeMillis();

        Request(String vehicleType, Integer vehicleId, List<Integer> route, String approachRoad, String source) {
            this.vehicleType = vehicleType;
            this.vehicleId = vehicleId;
            this.route = route;
            this.approachRoad = approachRoad;
            this.source = source;
        }

        int priority() {
            return switch (vehicleType) { case "AMBULANCE" -> 1; case "FIRE_ENGINE" -> 2; default -> 3; };
        }

        @Override public int compareTo(Request o) {
            int c = Integer.compare(priority(), o.priority());
            return c != 0 ? c : Long.compare(createdAt, o.createdAt);
        }
    }

    private static final PriorityBlockingQueue<Request> queue = new PriorityBlockingQueue<>();
    private static final Map<Integer, String> overridden = new ConcurrentHashMap<>();   // intersection -> previous mode
    private static final ScheduledExecutorService restorer = Executors.newSingleThreadScheduledExecutor(daemon("emergency-restore"));

    static {
        Thread worker = daemon("emergency-worker").newThread(() -> {
            while (true) {
                try {
                    handle(queue.take());
                } catch (InterruptedException e) {
                    return;
                } catch (RuntimeException e) {
                    SensorLogger.log("Emergency worker error: " + e.getMessage());
                }
            }
        });
        worker.start();
    }

    private EmergencyService() {}

    public static int activeCount() { return overridden.size(); }
    public static Set<Integer> activeIntersections() { return overridden.keySet(); }

    /** An edge camera recognised an emergency vehicle. Ignored if that junction is already overridden. */
    public static void requestFromCamera(int intersectionId, String road, String vehicleType) {
        if (overridden.containsKey(intersectionId)) return;
        queue.add(new Request(vehicleType, null, List.of(intersectionId), road, "AI_CAMERA"));
    }

    /** Dispatcher sends a registered vehicle from one junction to another: green wave along the shortest path. */
    public static List<Integer> dispatch(int vehicleId, String vehicleType, int from, int to) {
        List<Integer> route = RouteFinder.shortestPath(from, to);
        if (route.isEmpty()) return route;
        DB.update("UPDATE emergency_vehicles SET status = 'ON_DUTY' WHERE vehicle_id = ?", vehicleId);
        queue.add(new Request(vehicleType, vehicleId, route, null, "CONSOLE"));
        return route;
    }

    private static void handle(Request req) {
        String routeText = String.join(" -> ", req.route.stream().map(String::valueOf).toList());
        int hold = AppConfig.getInt("emergency.holdSeconds");
        int step = 0;
        for (int inter : req.route) {
            String previous = String.valueOf(DB.value("SELECT mode FROM traffic_signals WHERE intersection_id = ? LIMIT 1", inter));
            overridden.putIfAbsent(inter, previous.equals("EMERGENCY") ? "ADAPTIVE" : previous);

            String greenRoad = req.approachRoad != null ? req.approachRoad : "North";
            DB.update("UPDATE traffic_signals SET mode = 'EMERGENCY', "
                    + "current_state = IF(road_name = ?, 'GREEN', 'RED') WHERE intersection_id = ?", greenRoad, inter);
            long responseMs = System.currentTimeMillis() - req.createdAt;
            long priorityId = DB.update("INSERT INTO signal_priority (vehicle_id, intersection_id, source, route, granted_at, response_ms) "
                    + "VALUES (?, ?, ?, ?, NOW(), ?)", req.vehicleId, inter, req.source, routeText, responseMs);
            DB.update("UPDATE digital_signboards SET message_type = 'EMERGENCY', auto_generated = TRUE, "
                    + "message = 'Emergency vehicle approaching. Please give way.' WHERE intersection_id = ?", inter);
            SensorLogger.log("EMERGENCY " + req.vehicleType + " priority at intersection " + inter + " (" + req.source + ")");

            // later junctions on the route are released later, like a green wave
            restorer.schedule(() -> restore(inter, priorityId, req.vehicleId), hold + step * 5L, TimeUnit.SECONDS);
            step++;
        }
    }

    private static void restore(int inter, long priorityId, Integer vehicleId) {
        String previous = overridden.remove(inter);
        DB.update("UPDATE traffic_signals SET mode = ? WHERE intersection_id = ? AND mode = 'EMERGENCY'",
                previous == null ? "ADAPTIVE" : previous, inter);
        DB.update("UPDATE signal_priority SET restored_at = NOW() WHERE priority_id = ?", priorityId);
        DB.update("UPDATE digital_signboards SET message_type = 'INFO', auto_generated = FALSE, "
                + "message = 'Drive safely. Follow lane discipline.' WHERE intersection_id = ? AND message_type = 'EMERGENCY'", inter);
        if (vehicleId != null && overridden.isEmpty()) {
            DB.update("UPDATE emergency_vehicles SET status = 'AVAILABLE' WHERE vehicle_id = ?", vehicleId);
        }
        SensorLogger.log("Normal traffic restored at intersection " + inter);
    }

    private static ThreadFactory daemon(String name) {
        return r -> {
            Thread t = new Thread(r, name);
            t.setDaemon(true);
            return t;
        };
    }
}
