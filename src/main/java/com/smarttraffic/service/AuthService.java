package com.smarttraffic.service;

import com.smarttraffic.db.DB;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

/** Login / logout for both desktop and web. Passwords are stored only as SHA-256 hashes. */
public final class AuthService {
    private AuthService() {}

    public static String hash(String password) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** @return the user, or null when the username/password is wrong or the account is disabled */
    public static Session.User login(String username, String password, String channel) {
        List<Object[]> rows = DB.query("SELECT user_id, username, full_name, role FROM users "
                + "WHERE username = ? AND password_hash = ? AND active = TRUE", username, hash(password));
        if (rows.isEmpty()) {
            DB.update("INSERT INTO login_log (username, action, channel) VALUES (?, 'FAILED', ?)", username, channel);
            return null;
        }
        Object[] r = rows.get(0);
        DB.update("INSERT INTO login_log (username, action, channel) VALUES (?, 'LOGIN', ?)", username, channel);
        return new Session.User(((Number) r[0]).intValue(), (String) r[1], (String) r[2], (String) r[3]);
    }

    public static void logout(String username, String channel) {
        DB.update("INSERT INTO login_log (username, action, channel) VALUES (?, 'LOGOUT', ?)", username, channel);
    }
}
