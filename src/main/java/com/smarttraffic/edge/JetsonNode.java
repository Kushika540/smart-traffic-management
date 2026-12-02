package com.smarttraffic.edge;

/** NVIDIA Jetson Nano: has a GPU, so AI inference is fast. */
public class JetsonNode extends EdgeNode {
    public JetsonNode(String nodeId, int intersectionId, String name, double busyness) {
        super(nodeId, intersectionId, name, busyness);
    }

    @Override public String deviceType() { return "Jetson Nano"; }
    @Override protected int inferenceLatencyMs() { return 25 + rnd.nextInt(40); }
    @Override protected double framesPerSecond() { return 24 + rnd.nextDouble() * 6; }
    @Override protected double cpuLoad(int vehicles) { return 25 + vehicles * 0.4 + rnd.nextDouble() * 10; }
}
