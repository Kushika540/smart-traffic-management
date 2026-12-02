package com.smarttraffic.db;

import com.smarttraffic.config.AppConfig;

import javax.swing.table.DefaultTableModel;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * All JDBC access goes through this class (Module V).
 * Every query uses PreparedStatement with ? parameters, which prevents SQL injection.
 */
public final class DB {
    private DB() {}

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(
                AppConfig.get("db.url"), AppConfig.get("db.user"), AppConfig.get("db.password"));
    }

    private static PreparedStatement prepare(Connection c, String sql, Object... params) throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
        return ps;
    }

    /** INSERT / UPDATE / DELETE. Returns the generated key for inserts, else rows affected. */
    public static long update(String sql, Object... params) {
        try (Connection c = connect(); PreparedStatement ps = prepare(c, sql, params)) {
            int rows = ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
            }
            return rows;
        } catch (SQLException e) {
            throw new DataException(e);
        }
    }

    /** Run the same INSERT many times in one round trip (JDBC batch). */
    public static void batch(String sql, List<Object[]> rows) {
        if (rows.isEmpty()) return;
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (Object[] row : rows) {
                for (int i = 0; i < row.length; i++) ps.setObject(i + 1, row[i]);
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new DataException(e);
        }
    }

    /** SELECT returning a list of rows; each row is an Object[] of column values. */
    public static List<Object[]> query(String sql, Object... params) {
        try (Connection c = connect(); PreparedStatement ps = prepare(c, sql, params);
             ResultSet rs = ps.executeQuery()) {
            int cols = rs.getMetaData().getColumnCount();
            List<Object[]> rows = new ArrayList<>();
            while (rs.next()) {
                Object[] row = new Object[cols];
                for (int i = 0; i < cols; i++) row[i] = rs.getObject(i + 1);
                rows.add(row);
            }
            return rows;
        } catch (SQLException e) {
            throw new DataException(e);
        }
    }

    /** First column of the first row, or null. */
    public static Object value(String sql, Object... params) {
        List<Object[]> rows = query(sql, params);
        return rows.isEmpty() ? null : rows.get(0)[0];
    }

    /** SELECT straight into a read-only Swing table model (column names = SQL aliases). */
    public static DefaultTableModel table(String sql, Object... params) {
        try (Connection c = connect(); PreparedStatement ps = prepare(c, sql, params);
             ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData md = rs.getMetaData();
            String[] names = new String[md.getColumnCount()];
            for (int i = 0; i < names.length; i++) names[i] = md.getColumnLabel(i + 1);
            DefaultTableModel model = new DefaultTableModel(names, 0) {
                @Override public boolean isCellEditable(int r, int col) { return false; }
            };
            while (rs.next()) {
                Object[] row = new Object[names.length];
                for (int i = 0; i < names.length; i++) row[i] = rs.getObject(i + 1);
                model.addRow(row);
            }
            return model;
        } catch (SQLException e) {
            throw new DataException(e);
        }
    }

    /** Unchecked wrapper so callers are not forced to catch SQLException everywhere. */
    public static class DataException extends RuntimeException {
        public DataException(SQLException cause) { super("Database error: " + cause.getMessage(), cause); }
    }
}
