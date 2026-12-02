package com.smarttraffic.service;

import com.smarttraffic.db.DB;

/** Records who changed what, for accountability (audit_log table). */
public final class Audit {
    private Audit() {}

    public static void log(String action, String details) {
        DB.update("INSERT INTO audit_log (username, action, details) VALUES (?, ?, ?)",
                Session.username(), action, details);
    }
}
