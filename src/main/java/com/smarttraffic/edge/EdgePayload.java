package com.smarttraffic.edge;

import com.smarttraffic.ai.Detection;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The JSON message an edge node POSTs to the server after processing camera frames locally.
 * Only these small results travel over the network - never the raw video.
 */
public class EdgePayload {
    public String nodeId;
    public int intersectionId;
    public long timestamp;
    public boolean replayed;          // true when re-sent from the offline buffer

    // edge device health
    public double cpu, memory, fps;
    public int latencyMs;

    // traffic results
    public double occupancy;          // % of road space filled
    public String activeRoad;         // road currently showing green
    public List<RoadCount> roads = new ArrayList<>();
    public List<Detection> detections = new ArrayList<>();

    // parking camera result (only if the intersection has a car park)
    public Integer parkingId, parkingOccupied, evOccupied;

    public static class RoadCount {
        public String road;
        public int cars, bikes, buses, trucks, queue;
        public double avgSpeed;
        public int total() { return cars + bikes + buses + trucks; }
    }

    /** What the server sends back: the signal plan the edge controller should apply. */
    public static class SignalPlan {
        public String mode;
        public Map<String, Integer> greens;
    }
}
