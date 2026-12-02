package com.smarttraffic.service;

import com.smarttraffic.db.DB;

import java.util.*;

/**
 * Emergency route = shortest path through the road network (Dijkstra's algorithm).
 * Nodes are intersections, edge weights are straight-line distances in km.
 */
public final class RouteFinder {
    /** Road links between intersections (by intersection_id). */
    private static final int[][] ROADS = {
            {1, 8}, {8, 6}, {6, 7}, {7, 2}, {2, 3}, {3, 4}, {4, 1}, {1, 5}, {6, 3}, {8, 4}
    };

    public record Node(int id, String name, double lat, double lon) {}

    private RouteFinder() {}

    public static Map<Integer, Node> loadNodes() {
        Map<Integer, Node> nodes = new LinkedHashMap<>();
        for (Object[] r : DB.query("SELECT intersection_id, name, latitude, longitude FROM traffic_intersections")) {
            int id = ((Number) r[0]).intValue();
            nodes.put(id, new Node(id, (String) r[1], ((Number) r[2]).doubleValue(), ((Number) r[3]).doubleValue()));
        }
        return nodes;
    }

    /** Adjacency list. Intersections added later (no predefined roads) are linked to their 2 nearest neighbours. */
    public static Map<Integer, List<Integer>> graph(Map<Integer, Node> nodes) {
        Map<Integer, List<Integer>> adj = new HashMap<>();
        nodes.keySet().forEach(id -> adj.put(id, new ArrayList<>()));
        for (int[] e : ROADS) link(adj, e[0], e[1]);
        for (Node n : nodes.values()) {
            if (!adj.get(n.id()).isEmpty()) continue;
            nodes.values().stream().filter(o -> o.id() != n.id())
                    .sorted(Comparator.comparingDouble(o -> km(n, o))).limit(2)
                    .forEach(o -> link(adj, n.id(), o.id()));
        }
        return adj;
    }

    private static void link(Map<Integer, List<Integer>> adj, int a, int b) {
        if (adj.containsKey(a) && adj.containsKey(b)) {
            adj.get(a).add(b);
            adj.get(b).add(a);
        }
    }

    /** Dijkstra: returns the list of intersection ids from source to target (empty if unreachable). */
    public static List<Integer> shortestPath(int source, int target) {
        Map<Integer, Node> nodes = loadNodes();
        Map<Integer, List<Integer>> adj = graph(nodes);
        Map<Integer, Double> dist = new HashMap<>();
        Map<Integer, Integer> prev = new HashMap<>();
        PriorityQueue<double[]> pq = new PriorityQueue<>(Comparator.comparingDouble(a -> a[1]));
        dist.put(source, 0.0);
        pq.add(new double[]{source, 0});

        while (!pq.isEmpty()) {
            double[] cur = pq.poll();
            int u = (int) cur[0];
            if (cur[1] > dist.getOrDefault(u, Double.MAX_VALUE)) continue;
            if (u == target) break;
            for (int v : adj.getOrDefault(u, List.of())) {
                double nd = dist.get(u) + km(nodes.get(u), nodes.get(v));
                if (nd < dist.getOrDefault(v, Double.MAX_VALUE)) {
                    dist.put(v, nd);
                    prev.put(v, u);
                    pq.add(new double[]{v, nd});
                }
            }
        }
        if (!dist.containsKey(target)) return List.of();
        LinkedList<Integer> path = new LinkedList<>();
        for (Integer at = target; at != null; at = prev.get(at)) path.addFirst(at);
        return path;
    }

    /** Haversine distance between two GPS points. */
    public static double km(Node a, Node b) {
        double dLat = Math.toRadians(b.lat() - a.lat()), dLon = Math.toRadians(b.lon() - a.lon());
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(a.lat())) * Math.cos(Math.toRadians(b.lat())) * Math.pow(Math.sin(dLon / 2), 2);
        return 6371 * 2 * Math.asin(Math.sqrt(h));
    }
}
