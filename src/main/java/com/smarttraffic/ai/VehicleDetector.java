package com.smarttraffic.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Simulated YOLO vehicle detector: returns a sample of the vehicles seen in a frame. */
public class VehicleDetector implements Detector {
    private static final String[] CLASSES = {"car", "car", "car", "bike", "bike", "bus", "truck", "pedestrian"};

    @Override public String modelName() { return "YOLOv8n-Vehicle"; }

    @Override
    public List<Detection> detect(String nodeId, String road, int vehiclesInFrame, Random rnd) {
        List<Detection> out = new ArrayList<>();
        int sample = Math.min(3, vehiclesInFrame);   // store a sample, not every box, to keep the DB small
        for (int i = 0; i < sample; i++) {
            String cls = CLASSES[rnd.nextInt(CLASSES.length)];
            String type = cls.equals("pedestrian") ? "PEDESTRIAN" : "VEHICLE";
            double conf = 0.45 + rnd.nextDouble() * 0.54;   // some fall below the threshold and get filtered
            out.add(new Detection(type, cls, conf, nodeId + "-CAM-" + road.charAt(0), road, null));
        }
        return out;
    }
}
