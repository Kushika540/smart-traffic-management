package com.smarttraffic.service;

import com.smarttraffic.db.DB;

import java.io.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Writes every table as SQL INSERT statements into backups/backup_yyyyMMdd_HHmmss.sql (pure JDBC). */
public final class BackupService {
    private BackupService() {}

    public static File backup() throws IOException, SQLException {
        File dir = new File("backups");
        dir.mkdirs();
        File file = new File(dir, "backup_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".sql");
        int rows = 0;
        try (Connection c = DB.connect(); PrintWriter w = new PrintWriter(new FileWriter(file))) {
            w.println("-- Smart Traffic backup " + LocalDateTime.now());
            w.println("USE smart_traffic;");
            w.println("SET FOREIGN_KEY_CHECKS = 0;");
            try (ResultSet tables = c.getMetaData().getTables(c.getCatalog(), null, "%", new String[]{"TABLE"})) {
                while (tables.next()) {
                    String table = tables.getString("TABLE_NAME");
                    w.println("DELETE FROM " + table + ";");
                    try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM " + table)) {
                        int cols = rs.getMetaData().getColumnCount();
                        while (rs.next()) {
                            StringBuilder sb = new StringBuilder("INSERT INTO ").append(table).append(" VALUES (");
                            for (int i = 1; i <= cols; i++) {
                                Object v = rs.getObject(i);
                                if (i > 1) sb.append(',');
                                if (v == null) sb.append("NULL");
                                else if (v instanceof Number || v instanceof Boolean) sb.append(v instanceof Boolean b ? (b ? 1 : 0) : v);
                                else sb.append('\'').append(v.toString().replace("\\", "\\\\").replace("'", "''")).append('\'');
                            }
                            w.println(sb.append(");"));
                            rows++;
                        }
                    }
                }
            }
            w.println("SET FOREIGN_KEY_CHECKS = 1;");
        }
        Audit.log("DB_BACKUP", rows + " rows -> " + file.getName());
        return file;
    }
}
