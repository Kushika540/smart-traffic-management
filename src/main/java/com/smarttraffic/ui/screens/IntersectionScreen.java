package com.smarttraffic.ui.screens;

import com.smarttraffic.db.DB;
import com.smarttraffic.edge.EdgeNode;
import com.smarttraffic.service.Audit;
import com.smarttraffic.service.CsvImporter;
import com.smarttraffic.ui.TablePanel;
import com.smarttraffic.ui.UI;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

/** Screen 5: add / edit / delete intersections, link edge nodes, import from CSV. */
public class IntersectionScreen extends TablePanel {
    public IntersectionScreen() {
        super("Intersections", "Junctions under management and the edge node installed at each");
        button("Add", this::add);
        button("Edit", this::edit);
        button("Delete", this::delete);
        button("Toggle Maintenance", () -> {
            Object id = selected(0);
            DB.update("UPDATE traffic_intersections SET status = IF(status = 'ACTIVE', 'MAINTENANCE', 'ACTIVE') "
                    + "WHERE intersection_id = ?", id);
            Audit.log("INTERSECTION_STATUS", "Toggled maintenance for intersection " + id);
        });
        button("Import CSV", this::importCsv);
    }

    @Override
    protected String sql() {
        return "SELECT i.intersection_id AS ID, i.name AS Name, i.latitude AS Latitude, i.longitude AS Longitude, "
                + "i.num_roads AS Roads, i.edge_node_id AS `Edge Node`, n.device_type AS Device, n.status AS `Node Status`, "
                + "i.status AS Status FROM traffic_intersections i LEFT JOIN edge_nodes n ON n.node_id = i.edge_node_id "
                + "ORDER BY i.intersection_id";
    }

    private String[] freeNodes(String current) {
        List<String> list = new ArrayList<>();
        list.add(current == null ? "(none)" : current);
        for (Object[] r : DB.query("SELECT node_id FROM edge_nodes WHERE node_id NOT IN "
                + "(SELECT edge_node_id FROM traffic_intersections WHERE edge_node_id IS NOT NULL)")) list.add((String) r[0]);
        if (current != null) list.add("(none)");
        return list.toArray(new String[0]);
    }

    private void add() {
        String[] v = UI.form(this, "Add intersection", new String[]{"Name", "Latitude", "Longitude", "Number of roads", "Edge node"},
                new Object[]{"", "12.97", "77.59", "4", freeNodes(null)});
        if (v == null) return;
        long id = DB.update("INSERT INTO traffic_intersections (name, latitude, longitude, num_roads, edge_node_id) VALUES (?,?,?,?,?)",
                v[0], Double.parseDouble(v[1]), Double.parseDouble(v[2]), Integer.parseInt(v[3]), v[4].equals("(none)") ? null : v[4]);
        for (String road : EdgeNode.ROADS) {
            DB.update("INSERT INTO traffic_signals (intersection_id, road_name) VALUES (?, ?)", id, road);
        }
        Audit.log("INTERSECTION_ADD", v[0]);
    }

    private void edit() {
        Object id = selected(0);
        String[] v = UI.form(this, "Edit intersection", new String[]{"Name", "Latitude", "Longitude", "Number of roads", "Edge node"},
                new Object[]{selected(1), selected(2), selected(3), selected(4), freeNodes((String) selected(5))});
        if (v == null) return;
        DB.update("UPDATE traffic_intersections SET name = ?, latitude = ?, longitude = ?, num_roads = ?, edge_node_id = ? "
                        + "WHERE intersection_id = ?", v[0], Double.parseDouble(v[1]), Double.parseDouble(v[2]),
                Integer.parseInt(v[3]), v[4].equals("(none)") ? null : v[4], id);
        Audit.log("INTERSECTION_EDIT", "Intersection " + id);
    }

    private void delete() {
        Object id = selected(0);
        if (!confirm("Delete " + selected(1) + " and all its readings?")) return;
        DB.update("DELETE FROM traffic_intersections WHERE intersection_id = ?", id);
        Audit.log("INTERSECTION_DELETE", String.valueOf(selected(1)));
    }

    private void importCsv() throws Exception {
        JFileChooser fc = new JFileChooser(new java.io.File("sample-data"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        int[] result = CsvImporter.importIntersections(fc.getSelectedFile());
        info(result[0] + " imported, " + result[1] + " skipped (bad or duplicate rows).\n"
                + "Note: imported junctions have no edge node yet - link one with Edit.");
    }
}
