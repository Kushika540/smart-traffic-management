package com.smarttraffic.edge;

import com.smarttraffic.ai.*;

import java.util.*;

/**
 * A simulated edge computer at one intersection (Inheritance - Module II).
 * Subclasses differ in hardware: inference speed, frame rate and CPU load.
 *
 * Traffic model per signal cycle, per road:
 *   arrivals  = base demand that rises and falls over time + random noise
 *   capacity  = green seconds * 1 vehicle/second (two lanes discharging)
 *   queue     = max(0, previous queue + arrivals - capacity)
 * So better green times (adaptive AI) really do produce shorter queues.
 */
public abstract class EdgeNode {
    public static final String[] ROADS = {"North", "South", "East", "West"};

    protected final String nodeId;
    protected final int intersectionId;
    protected final String intersectionName;
    protected final Random rnd = new Random();
    private final List<Detector> detectors = List.of(new VehicleDetector(), new ViolationDetector(), new EmergencyDetector());
    private final double[] baseDemand = new double[ROADS.length];
    private final int[] queue = new int[ROADS.length];
    private final Map<String, Integer> greens = new HashMap<>();
    private final double phaseShift = rnd.nextDouble() * Math.PI * 2;
    private int activePhase;

    // parking camera (optional)
    Integer parkingId; int parkingTotal, parkingEv; private int parkingOccupied = -1;

    private volatile long failedUntil;   // simulated hardware failure

    protected EdgeNode(String nodeId, int intersectionId, String intersectionName, double busyness) {
        this.nodeId = nodeId;
        this.intersectionId = intersectionId;
        this.intersectionName = intersectionName;
        for (int i = 0; i < ROADS.length; i++) {
            baseDemand[i] = busyness * (0.6 + rnd.nextDouble() * 0.8);  // roads are unequal
            greens.put(ROADS[i], 26);
        }
    }

    public abstract String deviceType();
    protected abstract int inferenceLatencyMs();
    protected abstract double framesPerSecond();
    protected abstract double cpuLoad(int vehicles);

    public String getNodeId() { return nodeId; }
    public String getIntersectionName() { return intersectionName; }
    public boolean isFailed() { return System.currentTimeMillis() < failedUntil; }
    public void failFor(int seconds) { failedUntil = System.currentTimeMillis() + seconds * 1000L; }

    /** Process one signal cycle of camera frames and build the result message. */
    public EdgePayload sense() {
        EdgePayload p = new EdgePayload();
        p.nodeId = nodeId;
        p.intersectionId = intersectionId;
        p.timestamp = System.currentTimeMillis();

        double wave = 1 + 0.45 * Math.sin(p.timestamp / 120_000.0 * Math.PI * 2 + phaseShift); // slow rush-hour wave
        int totalQueue = 0, totalVehicles = 0;

        for (int i = 0; i < ROADS.length; i++) {
            int arrivals = (int) Math.max(0, Math.round(baseDemand[i] * wave + rnd.nextGaussian() * 2));
            int capacity = greens.get(ROADS[i]);
            queue[i] = Math.min(150, Math.max(0, queue[i] + arrivals - capacity));

            EdgePayload.RoadCount rc = new EdgePayload.RoadCount();
            rc.road = ROADS[i];
            rc.cars = (int) Math.round(arrivals * 0.55);
            rc.bikes = (int) Math.round(arrivals * 0.30);
            rc.buses = (int) Math.round(arrivals * 0.05);
            rc.trucks = Math.max(0, arrivals - rc.cars - rc.bikes - rc.buses);
            rc.queue = queue[i];
            rc.avgSpeed = Math.max(5, 45 - queue[i] * 0.6 + rnd.nextGaussian() * 2);
            p.roads.add(rc);

            for (Detector d : detectors) p.detections.addAll(d.detect(nodeId, ROADS[i], arrivals, rnd));
            totalQueue += queue[i];
            totalVehicles += arrivals;
        }

        // occupancy = waiting vehicles + half of the moving ones, against road space for ~40 vehicles per approach
        p.occupancy = Math.min(98, (totalQueue + totalVehicles * 0.5) / (ROADS.length * 40.0) * 100);
        p.activeRoad = ROADS[activePhase];
        activePhase = (activePhase + 1) % ROADS.length;

        p.latencyMs = inferenceLatencyMs();
        p.fps = Math.round(framesPerSecond() * 10) / 10.0;
        p.cpu = Math.min(99, Math.round(cpuLoad(totalVehicles) * 10) / 10.0);
        p.memory = Math.round((45 + rnd.nextDouble() * 20) * 10) / 10.0;

        if (parkingId != null) {
            if (parkingOccupied < 0) parkingOccupied = parkingTotal / 2;
            parkingOccupied = Math.max(0, Math.min(parkingTotal, parkingOccupied + rnd.nextInt(11) - 5));
            p.parkingId = parkingId;
            p.parkingOccupied = parkingOccupied;
            p.evOccupied = Math.min(parkingEv, parkingOccupied * parkingEv / Math.max(1, parkingTotal) + rnd.nextInt(3));
        }
        return p;
    }

    /** Apply the green times the server decided (the edge controller drives the real lights). */
    public void applyPlan(EdgePayload.SignalPlan plan) {
        if (plan != null && plan.greens != null) greens.putAll(plan.greens);
    }
}
