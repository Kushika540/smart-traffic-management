package com.smarttraffic.ui.screens;

import com.smarttraffic.db.DB;
import com.smarttraffic.edge.EdgeSimulatorManager;
import com.smarttraffic.service.Audit;
import com.smarttraffic.service.TrafficService;
import com.smarttraffic.ui.TablePanel;
import com.smarttraffic.ui.UI;

import javax.swing.*;

/** Screen 7: health of every edge computer - heartbeat, CPU, inference latency, frame rate, AI model. */
public class EdgeNodeScreen extends TablePanel {
    private final JToggleButton outage = new JToggleButton("Simulate Network Outage");

    public EdgeNodeScreen() {
        super("Edge Node Monitor", "Nodes missing heartbeats for 15 s go OFFLINE; latency over 200 ms = DEGRADED");
        button("Simulate Node Failure (30 s)", () -> {
            String node = (String) selected(0);
            if (!EdgeSimulatorManager.simulateFailure(node, 30)) throw new IllegalStateException(node + " is not running");
            Audit.log("EDGE_FAILURE_TEST", node);
            info(node + " stops reporting for 30 s.\nWatch it turn OFFLINE in ~15 s and an incident get raised, then recover.");
        });
        button("Register Node", this::register);
        outage.addActionListener(e -> {
            TrafficService.setApiPaused(outage.isSelected());
            UI.run(this, () -> Audit.log("NETWORK_OUTAGE_TEST", outage.isSelected() ? "started" : "ended"));
            if (outage.isSelected()) info("The server now rejects edge messages.\nNodes keep working and buffer results in "
                    + "edge_buffer/*.jsonl.\nTurn this off to watch them sync the buffered data.");
        });
        toolbar.add(outage);
    }

    @Override public boolean live() { return true; }

    @Override
    protected String sql() {
        return "SELECT n.node_id AS Node, n.device_type AS Device, n.ip_address AS IP, i.name AS Intersection, "
                + "n.status AS Status, n.last_heartbeat AS `Last Heartbeat`, n.cpu_usage AS `CPU %`, "
                + "n.memory_usage AS `Memory %`, n.latency_ms AS `Latency ms`, n.fps AS FPS, "
                + "CONCAT(m.model_name, ' v', m.version) AS `AI Model` FROM edge_nodes n "
                + "LEFT JOIN traffic_intersections i ON i.edge_node_id = n.node_id "
                + "LEFT JOIN ai_models m ON m.model_id = n.model_id ORDER BY n.node_id";
    }

    private void register() {
        String[] v = UI.form(this, "Register edge node", new String[]{"Node ID", "Device type", "IP address"},
                new Object[]{"EN-09", new String[]{"Jetson Nano", "Raspberry Pi 4"}, "10.10.1.19"});
        if (v == null) return;
        DB.update("INSERT INTO edge_nodes (node_id, device_type, ip_address, model_id) "
                + "VALUES (?, ?, ?, (SELECT MAX(model_id) FROM ai_models WHERE model_name = 'YOLOv8n-Vehicle'))", v[0], v[1], v[2]);
        Audit.log("EDGE_REGISTER", v[0]);
        info("Registered. Link it to an intersection on the Intersections screen.\n"
                + "(Restart the app to start its simulator thread.)");
    }
}
