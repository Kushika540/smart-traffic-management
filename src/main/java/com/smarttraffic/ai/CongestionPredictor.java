package com.smarttraffic.ai;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Short-term congestion prediction using simple linear regression on the last N occupancy readings.
 * We fit occupancy = a + b * t, then extrapolate STEPS_AHEAD readings into the future.
 */
public class CongestionPredictor {
    private static final int WINDOW = 8;
    private static final int STEPS_AHEAD = 6;
    private final Map<Integer, Deque<Double>> history = new ConcurrentHashMap<>();

    public CongestionLevel addAndPredict(int intersectionId, double occupancy) {
        Deque<Double> q = history.computeIfAbsent(intersectionId, k -> new ArrayDeque<>());
        synchronized (q) {
            q.addLast(occupancy);
            if (q.size() > WINDOW) q.removeFirst();
            return CongestionLevel.fromOccupancy(predict(q.toArray(new Double[0])));
        }
    }

    /** Least-squares line through the points (0,y0), (1,y1) ... then read it off at a future t. */
    static double predict(Double[] y) {
        int n = y.length;
        if (n < 3) return y[n - 1];
        double sumT = 0, sumY = 0, sumTY = 0, sumTT = 0;
        for (int t = 0; t < n; t++) {
            sumT += t; sumY += y[t]; sumTY += t * y[t]; sumTT += t * t;
        }
        double slope = (n * sumTY - sumT * sumY) / (n * sumTT - sumT * sumT);
        double intercept = (sumY - slope * sumT) / n;
        double future = intercept + slope * (n - 1 + STEPS_AHEAD);
        return Math.max(0, Math.min(100, future));
    }
}
