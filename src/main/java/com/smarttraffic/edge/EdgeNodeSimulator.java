package com.smarttraffic.edge;

import com.smarttraffic.config.AppConfig;

import java.io.IOException;
import java.util.List;

/** One thread per edge node (Multithreading - Module III): sense -> send -> apply plan, forever. */
public class EdgeNodeSimulator implements Runnable {
    private final EdgeNode node;
    private final EdgeClient client = new EdgeClient();
    private final OfflineBuffer buffer;

    public EdgeNodeSimulator(EdgeNode node) {
        this.node = node;
        this.buffer = new OfflineBuffer(node.getNodeId());
    }

    @Override
    public void run() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                if (!node.isFailed()) tick();      // a failed node sends nothing -> heartbeat stops
                Thread.sleep(AppConfig.getInt("simulator.intervalSeconds") * 1000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (RuntimeException e) {         // never let one bad cycle kill the node thread
                SensorLogger.log(node.getNodeId() + " ERROR " + e.getMessage());
            }
        }
    }

    private void tick() {
        EdgePayload payload = node.sense();
        String json = EdgeClient.toJson(payload);
        try {
            node.applyPlan(client.send(json));
            SensorLogger.log(node.getNodeId() + " sent " + payload.roads.size() + " road counts, "
                    + payload.detections.size() + " detections, occupancy " + Math.round(payload.occupancy) + "%");
            if (buffer.hasData()) replayBuffer();
        } catch (EdgeLinkDownException e) {
            try {
                buffer.append(json);
                SensorLogger.log(node.getNodeId() + " LINK DOWN (" + e.getMessage() + ") - buffered locally");
            } catch (IOException io) {
                SensorLogger.log(node.getNodeId() + " could not buffer: " + io.getMessage());
            }
        }
    }

    private void replayBuffer() {
        try {
            List<String> pending = buffer.drain();
            for (String line : pending) {
                EdgePayload old = EdgeClient.fromJson(line);
                old.replayed = true;
                client.send(EdgeClient.toJson(old));
            }
            SensorLogger.log(node.getNodeId() + " link restored - synced " + pending.size() + " buffered results");
        } catch (IOException | EdgeLinkDownException e) {
            SensorLogger.log(node.getNodeId() + " sync failed: " + e.getMessage());
        }
    }
}
