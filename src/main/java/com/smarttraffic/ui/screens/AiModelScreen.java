package com.smarttraffic.ui.screens;

import com.smarttraffic.db.DB;
import com.smarttraffic.service.Audit;
import com.smarttraffic.ui.TablePanel;
import com.smarttraffic.ui.UI;

import java.util.List;

/** Screen 9: AI model versions, which edge nodes run them, deploy and roll back. */
public class AiModelScreen extends TablePanel {
    public AiModelScreen() {
        super("AI Model Manager", "Versioned AI models and the edge nodes they are deployed on");
        button("Add Model Version", this::add);
        button("Deploy To Node", this::deploy);
        button("Roll Back Node", this::rollback);
    }

    @Override
    protected String sql() {
        return "SELECT m.model_id AS ID, m.model_name AS Model, m.version AS Version, m.task AS Task, "
                + "m.accuracy AS `Accuracy %`, m.deployed_on AS Released, "
                + "(SELECT GROUP_CONCAT(n.node_id ORDER BY n.node_id) FROM edge_nodes n WHERE n.model_id = m.model_id) AS `Running On` "
                + "FROM ai_models m ORDER BY m.model_name, m.version";
    }

    private void add() {
        String[] v = UI.form(this, "New model version", new String[]{"Model name", "Version", "Task", "Accuracy %"},
                new Object[]{"YOLOv8n-Vehicle", "1.3", "Vehicle detection & counting", "92.0"});
        if (v == null) return;
        DB.update("INSERT INTO ai_models (model_name, version, task, accuracy, deployed_on) VALUES (?,?,?,?, CURDATE())",
                v[0], v[1], v[2], Double.parseDouble(v[3]));
        Audit.log("MODEL_ADD", v[0] + " v" + v[1]);
    }

    private void deploy() {
        Object modelId = selected(0);
        List<Object[]> nodes = DB.query("SELECT node_id FROM edge_nodes ORDER BY node_id");
        String[] options = new String[nodes.size() + 1];
        options[0] = "ALL NODES";
        for (int i = 0; i < nodes.size(); i++) options[i + 1] = (String) nodes.get(i)[0];
        String[] v = UI.form(this, "Deploy " + selected(1) + " v" + selected(2), new String[]{"Edge node"}, new Object[]{options});
        if (v == null) return;
        DB.update("UPDATE edge_nodes SET model_id = ? WHERE ? = 'ALL NODES' OR node_id = ?", modelId, v[0], v[0]);
        Audit.log("MODEL_DEPLOY", selected(1) + " v" + selected(2) + " -> " + v[0]);
    }

    /** Move a node back to the previous version of the model it is running. */
    private void rollback() {
        String[] v = UI.form(this, "Roll back", new String[]{"Edge node"},
                new Object[]{DB.query("SELECT node_id FROM edge_nodes ORDER BY node_id").stream()
                        .map(r -> (String) r[0]).toArray(String[]::new)});
        if (v == null) return;
        Object previous = DB.value("SELECT p.model_id FROM edge_nodes n JOIN ai_models cur ON cur.model_id = n.model_id "
                + "JOIN ai_models p ON p.model_name = cur.model_name AND p.model_id < cur.model_id "
                + "WHERE n.node_id = ? ORDER BY p.model_id DESC LIMIT 1", v[0]);
        if (previous == null) throw new IllegalStateException(v[0] + " is already on the oldest version");
        DB.update("UPDATE edge_nodes SET model_id = ? WHERE node_id = ?", previous, v[0]);
        Audit.log("MODEL_ROLLBACK", v[0] + " -> model " + previous);
    }
}
