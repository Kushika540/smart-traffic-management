package com.smarttraffic.ui.screens;

import com.smarttraffic.db.DB;
import com.smarttraffic.service.Audit;
import com.smarttraffic.ui.TablePanel;
import com.smarttraffic.ui.UI;

import javax.swing.*;

/**
 * Screen 6: signal timings per road.
 * ADAPTIVE = AI sets green times from vehicle counts every cycle; FIXED = equal split;
 * MANUAL = operator's own timings / override; EMERGENCY = set automatically for emergency vehicles.
 */
public class SignalScreen extends TablePanel {
    private final JComboBox<String> filter = new JComboBox<>();

    public SignalScreen() {
        super("Signal Management", "Adaptive AI timing, fixed timing, manual override and emergency mode");
        filter.addItem("All intersections");
        for (Object[] r : DB.query("SELECT name FROM traffic_intersections ORDER BY intersection_id")) filter.addItem((String) r[0]);
        filter.addActionListener(e -> UI.run(this, this::refresh));
        toolbar.add(filter);
        button("Set Mode (whole junction)", this::setMode);
        button("Manual Timing", this::manualTiming);
        button("Override: Green This Road", this::override);
    }

    @Override public boolean live() { return true; }

    @Override
    protected String sql() {
        return "SELECT s.signal_id AS ID, i.name AS Intersection, s.intersection_id AS IID, s.road_name AS Road, s.mode AS Mode, "
                + "s.current_state AS State, s.green_sec AS `Green s`, s.yellow_sec AS `Yellow s`, s.red_sec AS `Red s`, "
                + "s.updated_at AS Updated FROM traffic_signals s JOIN traffic_intersections i ON i.intersection_id = s.intersection_id "
                + "WHERE (? = 'All intersections' OR i.name = ?) ORDER BY s.intersection_id, s.signal_id";
    }

    @Override
    protected Object[] params() {
        Object f = filter.getSelectedItem();
        return new Object[]{f, f};
    }

    private void setMode() {
        Object iid = selected(2);
        String[] v = UI.form(this, "Signal mode for " + selected(1), new String[]{"Mode"},
                new Object[]{new String[]{"ADAPTIVE", "FIXED", "MANUAL"}});
        if (v == null) return;
        DB.update("UPDATE traffic_signals SET mode = ? WHERE intersection_id = ?", v[0], iid);
        Audit.log("SIGNAL_MODE", selected(1) + " -> " + v[0]);
    }

    private void manualTiming() {
        Object id = selected(0);
        String[] v = UI.form(this, "Manual timing - " + selected(1) + " / " + selected(3),
                new String[]{"Green (s)", "Yellow (s)", "Red (s)"}, new Object[]{selected(6), selected(7), selected(8)});
        if (v == null) return;
        int green = Integer.parseInt(v[0]), yellow = Integer.parseInt(v[1]), red = Integer.parseInt(v[2]);
        if (green < 5 || yellow < 3 || red < 5) throw new IllegalArgumentException("Green and red must be >= 5 s, yellow >= 3 s");
        DB.update("UPDATE traffic_signals SET mode = 'MANUAL' WHERE intersection_id = ?", selected(2));
        DB.update("UPDATE traffic_signals SET green_sec = ?, yellow_sec = ?, red_sec = ? WHERE signal_id = ?", green, yellow, red, id);
        Audit.log("SIGNAL_TIMING", selected(1) + " " + selected(3) + " G" + green + " Y" + yellow + " R" + red);
    }

    private void override() {
        Object iid = selected(2);
        if (!confirm("Switch " + selected(1) + " to MANUAL and give green to " + selected(3) + "?")) return;
        DB.update("UPDATE traffic_signals SET mode = 'MANUAL', current_state = IF(road_name = ?, 'GREEN', 'RED') "
                + "WHERE intersection_id = ?", selected(3), iid);
        Audit.log("SIGNAL_OVERRIDE", selected(1) + " green for " + selected(3));
    }
}
