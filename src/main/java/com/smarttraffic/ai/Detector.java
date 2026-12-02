package com.smarttraffic.ai;

import java.util.List;
import java.util.Random;

/**
 * An AI model running on an edge node (Interface + Polymorphism - Module II).
 * Real system: wraps a YOLO / CNN model. Here: simulated inference with realistic confidence scores.
 */
public interface Detector {
    String modelName();

    /** Run "inference" on one frame of the given camera/road. */
    List<Detection> detect(String nodeId, String road, int vehiclesInFrame, Random rnd);

    static String imageRef(String nodeId, String road) {
        return "edge://" + nodeId + "/cam-" + road.toLowerCase() + "/frame_" + System.currentTimeMillis() + ".jpg";
    }

    static String randomPlate(Random rnd) {
        String letters = "ABCDEFGHJKLMNPRSTUVWXYZ";
        return String.format("KA%02d%c%c%04d", 1 + rnd.nextInt(60),
                letters.charAt(rnd.nextInt(letters.length())), letters.charAt(rnd.nextInt(letters.length())),
                rnd.nextInt(10000));
    }
}
