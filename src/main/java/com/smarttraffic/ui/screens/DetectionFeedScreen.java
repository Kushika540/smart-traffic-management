package com.smarttraffic.ui.screens;

import com.smarttraffic.config.AppConfig;
import com.smarttraffic.ui.TablePanel;
import com.smarttraffic.ui.UI;

import javax.swing.*;

/** Screen 8: live stream of what the edge AI models are detecting. */
public class DetectionFeedScreen extends TablePanel {
    private final JComboBox<String> type = new JComboBox<>(new String[]{"ALL", "VEHICLE", "PEDESTRIAN", "VIOLATION", "EMERGENCY"});

    public DetectionFeedScreen() {
        super("Live AI Detection Feed", "Latest 200 detections sent by edge nodes. Detections below the confidence "
                + "threshold (Settings) are discarded on arrival.");
        type.addActionListener(e -> UI.run(this, this::refresh));
        toolbar.add(new JLabel("Type:"));
        toolbar.add(type);
    }

    @Override public boolean live() { return true; }

    @Override
    protected String sql() {
        return "SELECT d.detection_id AS ID, d.detected_at AS Time, d.node_id AS Node, i.name AS Intersection, "
                + "d.camera_id AS Camera, d.detection_type AS Type, d.object_class AS Class, d.confidence AS Confidence, "
                + "d.image_ref AS `Image Ref` FROM ai_detections d "
                + "JOIN traffic_intersections i ON i.intersection_id = d.intersection_id "
                + "WHERE (? = 'ALL' OR d.detection_type = ?) ORDER BY d.detection_id DESC LIMIT 200";
    }

    @Override
    protected Object[] params() {
        Object t = type.getSelectedItem();
        return new Object[]{t, t};
    }

    @Override
    public void refresh() {
        super.refresh();
        type.setToolTipText("Confidence threshold: " + AppConfig.get("ai.confidenceThreshold"));
    }
}
