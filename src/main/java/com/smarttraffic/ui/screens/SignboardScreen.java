package com.smarttraffic.ui.screens;

import com.smarttraffic.db.DB;
import com.smarttraffic.service.Audit;
import com.smarttraffic.ui.TablePanel;
import com.smarttraffic.ui.UI;

/** Screen 13: variable message signboards. Congestion and emergency messages are also set automatically. */
public class SignboardScreen extends TablePanel {
    private static final String[] TYPES = {"INFO", "CONGESTION", "ROAD_CLOSURE", "DIVERSION", "WEATHER", "EMERGENCY"};
    private static final String DEFAULT = "Drive safely. Follow lane discipline.";

    public SignboardScreen() {
        super("Digital Signboards", "AUTO = message set by the system (congestion / emergency)");
        button("Edit Message", this::edit);
        button("Broadcast To All Boards", this::broadcast);
        button("Reset Board", () -> {
            Object id = selected(0);
            DB.update("UPDATE digital_signboards SET message_type = 'INFO', message = ?, auto_generated = FALSE "
                    + "WHERE board_id = ?", DEFAULT, id);
            Audit.log("SIGNBOARD_RESET", String.valueOf(selected(1)));
        });
    }

    @Override public boolean live() { return true; }

    @Override
    protected String sql() {
        return "SELECT board_id AS ID, location AS Board, message_type AS Type, message AS Message, "
                + "IF(auto_generated, 'AUTO', 'MANUAL') AS `Set By`, updated_at AS Updated FROM digital_signboards ORDER BY board_id";
    }

    private void edit() {
        Object id = selected(0);
        String[] v = UI.form(this, "Message for " + selected(1), new String[]{"Type", "Message"},
                new Object[]{UI.options((String) selected(2), TYPES), selected(3)});
        if (v == null) return;
        DB.update("UPDATE digital_signboards SET message_type = ?, message = ?, auto_generated = FALSE WHERE board_id = ?", v[0], v[1], id);
        Audit.log("SIGNBOARD_EDIT", selected(1) + ": " + v[1]);
    }

    private void broadcast() {
        String[] v = UI.form(this, "Broadcast to every board", new String[]{"Type", "Message"},
                new Object[]{UI.options("WEATHER", TYPES), "Heavy rain expected. Drive slowly."});
        if (v == null) return;
        DB.update("UPDATE digital_signboards SET message_type = ?, message = ?, auto_generated = FALSE", v[0], v[1]);
        Audit.log("SIGNBOARD_BROADCAST", v[1]);
    }
}
