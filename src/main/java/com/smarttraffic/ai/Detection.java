package com.smarttraffic.ai;

/** One object found by an AI model in a camera frame (sent from edge node to server as JSON). */
public class Detection {
    public String type;        // VEHICLE, PEDESTRIAN, EMERGENCY, VIOLATION
    public String objectClass; // car, bike, ambulance, NO_HELMET, ...
    public double confidence;  // 0.0 - 1.0
    public String cameraId;
    public String road;
    public String imageRef;
    public String vehicleNumber; // only for violations / emergency vehicles

    public Detection(String type, String objectClass, double confidence, String cameraId, String road, String imageRef) {
        this.type = type;
        this.objectClass = objectClass;
        this.confidence = Math.round(confidence * 1000) / 1000.0;
        this.cameraId = cameraId;
        this.road = road;
        this.imageRef = imageRef;
    }
}
