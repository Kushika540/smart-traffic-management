package com.smarttraffic.ui.screens;

import com.smarttraffic.db.DB;
import com.smarttraffic.service.Audit;
import com.smarttraffic.service.AuthService;
import com.smarttraffic.service.Session;
import com.smarttraffic.ui.TablePanel;
import com.smarttraffic.ui.UI;

/** Screen 16: user accounts and roles (admin only). */
public class UserScreen extends TablePanel {
    private static final String[] ROLES = {"ADMIN", "POLICE", "OPERATOR", "EMERGENCY", "MAINTENANCE", "AI_ENGINEER"};

    public UserScreen() {
        super("User Management", "Roles control which screens each user can open");
        button("Add User", this::add);
        button("Change Role", this::changeRole);
        button("Reset Password", this::resetPassword);
        button("Enable / Disable", () -> {
            Object id = selected(0);
            notSelf();
            DB.update("UPDATE users SET active = NOT active WHERE user_id = ?", id);
            Audit.log("USER_TOGGLE", String.valueOf(selected(1)));
        });
        button("Delete", () -> {
            Object id = selected(0);
            notSelf();
            if (!confirm("Delete user " + selected(1) + "?")) return;
            DB.update("DELETE FROM users WHERE user_id = ?", id);
            Audit.log("USER_DELETE", String.valueOf(selected(1)));
        });
    }

    @Override
    protected String sql() {
        return "SELECT user_id AS ID, username AS Username, full_name AS Name, role AS Role, "
                + "IF(active, 'Active', 'Disabled') AS Status, created_at AS Created, "
                + "(SELECT MAX(logged_at) FROM login_log l WHERE l.username = u.username AND l.action = 'LOGIN') AS `Last Login` "
                + "FROM users u ORDER BY user_id";
    }

    private void notSelf() {
        if (String.valueOf(selected(1)).equals(Session.username())) throw new IllegalStateException("You cannot do this to your own account");
    }

    private void add() {
        String[] v = UI.form(this, "Add user", new String[]{"Username", "Full name", "Role", "Password"},
                new Object[]{"", "", ROLES, ""});
        if (v == null) return;
        if (v[3].length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters");
        DB.update("INSERT INTO users (username, password_hash, full_name, role) VALUES (?,?,?,?)",
                v[0], AuthService.hash(v[3]), v[1], v[2]);
        Audit.log("USER_ADD", v[0] + " (" + v[2] + ")");
    }

    private void changeRole() {
        Object id = selected(0);
        notSelf();
        String[] v = UI.form(this, "Role for " + selected(1), new String[]{"Role"},
                new Object[]{UI.options((String) selected(3), ROLES)});
        if (v == null) return;
        DB.update("UPDATE users SET role = ? WHERE user_id = ?", v[0], id);
        Audit.log("USER_ROLE", selected(1) + " -> " + v[0]);
    }

    private void resetPassword() {
        Object id = selected(0);
        String[] v = UI.form(this, "New password for " + selected(1), new String[]{"New password"}, new Object[]{""});
        if (v == null) return;
        if (v[0].length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters");
        DB.update("UPDATE users SET password_hash = ? WHERE user_id = ?", AuthService.hash(v[0]), id);
        Audit.log("USER_PASSWORD_RESET", String.valueOf(selected(1)));
    }
}
