package com.smarttraffic.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Simulated safety model: signal jumps, helmet/seat-belt violations, wrong lane, speeding. */
public class ViolationDetector implements Detector {
    private static final String[] TYPES = {"SIGNAL_JUMP", "SPEEDING", "WRONG_LANE", "ILLEGAL_PARKING", "NO_HELMET", "NO_SEATBELT"};

    @Override public String modelName() { return "SafetyNet"; }

    @Override
    public List<Detection> detect(String nodeId, String road, int vehiclesInFrame, Random rnd) {
        List<Detection> out = new ArrayList<>();
        if (vehiclesInFrame > 0 && rnd.nextDouble() < 0.03) {     // ~3% chance per road per frame
            Detection d = new Detection("VIOLATION", TYPES[rnd.nextInt(TYPES.length)],
                    0.50 + rnd.nextDouble() * 0.49, nodeId + "-CAM-" + road.charAt(0), road,
                    Detector.imageRef(nodeId, road));
            d.vehicleNumber = Detector.randomPlate(rnd);
            out.add(d);
        }
        return out;
    }
}
