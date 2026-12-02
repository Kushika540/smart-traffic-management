package com.smarttraffic.ai;

import java.awt.Color;

/** Four congestion levels shown in green / yellow / orange / red. */
public enum CongestionLevel {
    GREEN(new Color(46, 160, 67)),
    YELLOW(new Color(214, 180, 0)),
    ORANGE(new Color(230, 120, 20)),
    RED(new Color(200, 40, 40));

    public final Color color;

    CongestionLevel(Color color) { this.color = color; }

    /** Classify by road occupancy (% of road space filled with vehicles). */
    public static CongestionLevel fromOccupancy(double occupancy) {
        if (occupancy < 30) return GREEN;
        if (occupancy < 55) return YELLOW;
        if (occupancy < 75) return ORANGE;
        return RED;
    }

    public static Color colorOf(Object name) {
        try { return valueOf(String.valueOf(name)).color; } catch (IllegalArgumentException e) { return null; }
    }
}
