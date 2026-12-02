package com.smarttraffic.ui.screens;

import com.smarttraffic.ai.CongestionLevel;
import com.smarttraffic.db.DB;
import com.smarttraffic.service.EmergencyService;
import com.smarttraffic.service.RouteFinder;
import com.smarttraffic.ui.Screen;
import com.smarttraffic.ui.UI;

import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;

/**
 * Screen 4: congestion heat map. Intersections are drawn at their GPS position, coloured by
 * their latest congestion level. Blue ring = emergency override; grey X = edge node offline.
 */
public class TrafficMapScreen extends JPanel implements Screen {
    private Map<Integer, RouteFinder.Node> nodes = Map.of();
    private Map<Integer, List<Integer>> roads = Map.of();
    private final Map<Integer, String> level = new HashMap<>();
    private final Map<Integer, String> nodeStatus = new HashMap<>();
    private final Map<Integer, String> occupancy = new HashMap<>();

    public TrafficMapScreen() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JPanel head = new JPanel(new GridLayout(2, 1));
        head.add(UI.title("Traffic Map - Congestion Heat Map"));
        head.add(UI.muted("Circle colour = congestion. Blue ring = emergency vehicle priority. X = edge node offline."));
        add(head, BorderLayout.NORTH);
        add(new MapCanvas(), BorderLayout.CENTER);
    }

    @Override public boolean live() { return true; }

    @Override
    public void refresh() {
        nodes = RouteFinder.loadNodes();
        roads = RouteFinder.graph(nodes);
        level.clear(); nodeStatus.clear(); occupancy.clear();
        for (Object[] r : DB.query("SELECT i.intersection_id, d.congestion_level, n.status, d.occupancy "
                + "FROM traffic_intersections i LEFT JOIN edge_nodes n ON n.node_id = i.edge_node_id "
                + "LEFT JOIN traffic_density d ON d.density_id = "
                + "(SELECT MAX(density_id) FROM traffic_density x WHERE x.intersection_id = i.intersection_id)")) {
            int id = ((Number) r[0]).intValue();
            level.put(id, r[1] == null ? null : r[1].toString());
            nodeStatus.put(id, r[2] == null ? "OFFLINE" : r[2].toString());
            occupancy.put(id, r[3] == null ? "-" : r[3] + "%");
        }
        repaint();
    }

    private class MapCanvas extends JPanel {
        MapCanvas() { setBackground(new Color(236, 240, 245)); }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            if (nodes.isEmpty()) return;
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // bounding box of all GPS points -> screen coordinates
            double minLat = 90, maxLat = -90, minLon = 180, maxLon = -180;
            for (RouteFinder.Node n : nodes.values()) {
                minLat = Math.min(minLat, n.lat()); maxLat = Math.max(maxLat, n.lat());
                minLon = Math.min(minLon, n.lon()); maxLon = Math.max(maxLon, n.lon());
            }
            int pad = 70, w = getWidth() - 2 * pad - 160, h = getHeight() - 2 * pad;
            Map<Integer, Point> pos = new HashMap<>();
            for (RouteFinder.Node n : nodes.values()) {
                int x = pad + (int) ((n.lon() - minLon) / Math.max(1e-6, maxLon - minLon) * w);
                int y = pad + (int) ((maxLat - n.lat()) / Math.max(1e-6, maxLat - minLat) * h);
                pos.put(n.id(), new Point(x, y));
            }

            g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(200, 206, 216));
            roads.forEach((a, list) -> list.forEach(b -> {
                Point p = pos.get(a), q = pos.get(b);
                g.drawLine(p.x, p.y, q.x, q.y);
            }));

            Set<Integer> emergency = EmergencyService.activeIntersections();
            for (RouteFinder.Node n : nodes.values()) {
                Point p = pos.get(n.id());
                Color c = level.get(n.id()) == null ? Color.GRAY : CongestionLevel.colorOf(level.get(n.id()));
                if (emergency.contains(n.id())) {
                    g.setColor(UI.ACCENT);
                    g.setStroke(new BasicStroke(5));
                    g.drawOval(p.x - 30, p.y - 30, 60, 60);
                }
                g.setColor(c);
                g.fillOval(p.x - 20, p.y - 20, 40, 40);
                if ("OFFLINE".equals(nodeStatus.get(n.id()))) {
                    g.setColor(Color.DARK_GRAY);
                    g.setStroke(new BasicStroke(4));
                    g.drawLine(p.x - 12, p.y - 12, p.x + 12, p.y + 12);
                    g.drawLine(p.x + 12, p.y - 12, p.x - 12, p.y + 12);
                }
                g.setColor(new Color(29, 36, 51));
                g.setFont(new Font("Segoe UI", Font.BOLD, 13));
                g.drawString(n.name(), p.x + 28, p.y - 2);              // label to the right of the circle
                g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                g.drawString(occupancy.get(n.id()) + " occupied", p.x + 28, p.y + 14);
            }
        }
    }
}
