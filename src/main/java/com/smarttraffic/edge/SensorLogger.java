package com.smarttraffic.edge;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Appends sensor/edge events to logs/sensor_data.log. synchronized because many threads write. */
public final class SensorLogger {
    private static final File FILE = new File("logs/sensor_data.log");
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private SensorLogger() {}

    public static synchronized void log(String message) {
        FILE.getParentFile().mkdirs();
        try (PrintWriter w = new PrintWriter(new FileWriter(FILE, true))) {
            w.println(LocalDateTime.now().format(TS) + "  " + message);
        } catch (IOException e) {
            System.err.println("Could not write sensor log: " + e.getMessage());
        }
    }
}
