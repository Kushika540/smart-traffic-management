package com.smarttraffic.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Simulated siren/livery classifier that recognises ambulances, fire engines and police cars. */
public class EmergencyDetector implements Detector {
    private static final String[] CLASSES = {"AMBULANCE", "AMBULANCE", "FIRE_ENGINE", "POLICE"};

    @Override public String modelName() { return "SirenNet"; }

    @Override
    public List<Detection> detect(String nodeId, String road, int vehiclesInFrame, Random rnd) {
        List<Detection> out = new ArrayList<>();
        if (rnd.nextDouble() < 0.002) {                            // rare event
            out.add(new Detection("EMERGENCY", CLASSES[rnd.nextInt(CLASSES.length)],
                    0.80 + rnd.nextDouble() * 0.19, nodeId + "-CAM-" + road.charAt(0), road,
                    Detector.imageRef(nodeId, road)));
        }
        return out;
    }
}
