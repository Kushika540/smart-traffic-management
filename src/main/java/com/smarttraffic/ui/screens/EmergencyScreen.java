package com.smarttraffic.ui.screens;

import com.smarttraffic.db.DB;
import com.smarttraffic.service.Audit;
import com.smarttraffic.service.EmergencyService;
import com.smarttraffic.service.RouteFinder;
import com.smarttraffic.ui.TablePanel;
import com.smarttraffic.ui.UI;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Map;

/**
 * Screen 10: register emergency vehicles and dispatch them. Dispatch computes the shortest route
 * (Dijkstra) and gives green along it. Camera-detected emergencies appear in the log automatically.
 */
public class EmergencyScreen extends TablePanel {
    private final JTable log = UI.table();

    public EmergencyScreen() {
        super("Emergency Vehicle Console", "Ambulances are served before fire engines, fire engines before police (priority queue)");
        button("Register Vehicle", this::register);
        button("Dispatch With Green Route", this::dispatch);

        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.add(UI.muted("Signal priority log (AI_CAMERA = detected automatically by an edge camera)"), BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(log);
        sp.setPreferredSize(new Dimension(100, 300));
        south.add(sp, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
    }

    @Override public boolean live() { return true; }

    @Override
    protected String sql() {
        return "SELECT vehicle_id AS ID, vehicle_number AS Number, vehicle_type AS Type, agency AS Agency, status AS Status "
                + "FROM emergency_vehicles ORDER BY vehicle_id";
    }

    @Override
    public void refresh() {
        super.refresh();
        log.setModel(DB.table("SELECT p.priority_id AS ID, COALESCE(e.vehicle_number, '(camera)') AS Vehicle, "
                + "i.name AS Intersection, p.source AS Source, p.route AS Route, p.response_ms AS `Response ms`, "
                + "p.granted_at AS Granted, COALESCE(p.restored_at, 'ACTIVE') AS Restored FROM signal_priority p "
                + "JOIN traffic_intersections i ON i.intersection_id = p.intersection_id "
                + "LEFT JOIN emergency_vehicles e ON e.vehicle_id = p.vehicle_id ORDER BY p.priority_id DESC LIMIT 100"));
    }

    private void register() {
        String[] v = UI.form(this, "Register emergency vehicle", new String[]{"Vehicle number", "Type", "Agency"},
                new Object[]{"KA01AM", new String[]{"AMBULANCE", "FIRE_ENGINE", "POLICE"}, ""});
        if (v == null) return;
        DB.update("INSERT INTO emergency_vehicles (vehicle_number, vehicle_type, agency) VALUES (?,?,?)", v[0].toUpperCase(), v[1], v[2]);
        Audit.log("EMERGENCY_VEHICLE_ADD", v[0]);
    }

    private void dispatch() {
        int vehicleId = ((Number) selected(0)).intValue();
        String type = (String) selected(2);
        Map<Integer, RouteFinder.Node> nodes = RouteFinder.loadNodes();
        String[] names = nodes.values().stream().map(n -> n.id() + " - " + n.name()).toArray(String[]::new);
        String[] v = UI.form(this, "Dispatch " + selected(1), new String[]{"From", "To (destination)"},
                new Object[]{names, UI.options(names[names.length - 1], names)});
        if (v == null) return;
        int from = Integer.parseInt(v[0].split(" - ")[0]), to = Integer.parseInt(v[1].split(" - ")[0]);
        if (from == to) throw new IllegalArgumentException("From and To must be different");

        List<Integer> route = EmergencyService.dispatch(vehicleId, type, from, to);
        if (route.isEmpty()) throw new IllegalStateException("No route found");
        String text = String.join("  ->  ", route.stream().map(id -> nodes.get(id).name()).toList());
        Audit.log("EMERGENCY_DISPATCH", selected(1) + ": " + text);
        info("Green route for " + selected(1) + ":\n\n" + text
                + "\n\nAll signals on this route switch to EMERGENCY now and return to normal automatically.");
    }
}
