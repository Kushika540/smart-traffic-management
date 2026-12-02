package com.smarttraffic.edge;

/** Raspberry Pi 4: CPU only, so inference is slower and the CPU works harder. */
public class RaspberryPiNode extends EdgeNode {
    public RaspberryPiNode(String nodeId, int intersectionId, String name, double busyness) {
        super(nodeId, intersectionId, name, busyness);
    }

    @Override public String deviceType() { return "Raspberry Pi 4"; }
    @Override protected int inferenceLatencyMs() { return 90 + rnd.nextInt(120); }
    @Override protected double framesPerSecond() { return 8 + rnd.nextDouble() * 4; }
    @Override protected double cpuLoad(int vehicles) { return 45 + vehicles * 0.6 + rnd.nextDouble() * 12; }
}
