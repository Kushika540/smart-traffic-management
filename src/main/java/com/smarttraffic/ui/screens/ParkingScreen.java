package com.smarttraffic.ui.screens;

import com.smarttraffic.db.DB;
import com.smarttraffic.service.Audit;
import com.smarttraffic.ui.TablePanel;
import com.smarttraffic.ui.UI;

/** Screen 11: smart parking. Occupancy comes live from the edge cameras at each car park. */
public class ParkingScreen extends TablePanel {
    public ParkingScreen() {
        super("Smart Parking", "Occupied counts are updated by edge-camera slot detection");
        button("Add Parking", this::add);
        button("Reserve / Release Slots", this::reserve);
        button("Edit Rate", this::rate);
    }

    @Override public boolean live() { return true; }

    @Override
    protected String sql() {
        return "SELECT l.parking_id AS ID, l.name AS Parking, i.name AS `Near Intersection`, l.total_slots AS Total, "
                + "s.occupied AS Occupied, s.reserved AS Reserved, "
                + "GREATEST(0, l.total_slots - s.occupied - s.reserved) AS Available, "
                + "CONCAT(s.ev_occupied, ' / ', l.ev_slots) AS `EV Used`, l.rate_per_hour AS `Rate Rs/h`, "
                + "ROUND(100 * (s.occupied + s.reserved) / l.total_slots) AS `Full %`, s.updated_at AS Updated "
                + "FROM parking_locations l JOIN parking_status s ON s.parking_id = l.parking_id "
                + "LEFT JOIN traffic_intersections i ON i.intersection_id = l.intersection_id ORDER BY l.parking_id";
    }

    private void add() {
        String[] v = UI.form(this, "Add parking location", new String[]{"Name", "Total slots", "EV slots", "Rate per hour (Rs)"},
                new Object[]{"", "100", "10", "40"});
        if (v == null) return;
        long id = DB.update("INSERT INTO parking_locations (name, total_slots, ev_slots, rate_per_hour) VALUES (?,?,?,?)",
                v[0], Integer.parseInt(v[1]), Integer.parseInt(v[2]), Double.parseDouble(v[3]));
        DB.update("INSERT INTO parking_status (parking_id) VALUES (?)", id);
        Audit.log("PARKING_ADD", v[0]);
    }

    private void reserve() {
        Object id = selected(0);
        String[] v = UI.form(this, "Reserved slots - " + selected(1), new String[]{"Reserved slots"}, new Object[]{selected(5)});
        if (v == null) return;
        int reserved = Integer.parseInt(v[0]);
        int total = ((Number) selected(3)).intValue();
        if (reserved < 0 || reserved > total) throw new IllegalArgumentException("Must be between 0 and " + total);
        DB.update("UPDATE parking_status SET reserved = ? WHERE parking_id = ?", reserved, id);
        Audit.log("PARKING_RESERVE", selected(1) + " reserved=" + reserved);
    }

    private void rate() {
        Object id = selected(0);
        String[] v = UI.form(this, "Rate - " + selected(1), new String[]{"Rate per hour (Rs)"}, new Object[]{selected(8)});
        if (v == null) return;
        DB.update("UPDATE parking_locations SET rate_per_hour = ? WHERE parking_id = ?", Double.parseDouble(v[0]), id);
        Audit.log("PARKING_RATE", selected(1) + " Rs" + v[0]);
    }
}
