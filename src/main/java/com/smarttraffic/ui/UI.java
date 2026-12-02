package com.smarttraffic.ui;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.Map;

/** Small helpers shared by all screens so each screen stays short. */
public final class UI {
    public static final Color NAVY = new Color(20, 33, 61);
    public static final Color ACCENT = new Color(31, 111, 235);
    public static final Font TITLE = new Font("Segoe UI", Font.BOLD, 20);

    /** Words that get a coloured badge in any table. */
    private static final Map<String, Color> STATUS_COLORS = Map.ofEntries(
            Map.entry("GREEN", new Color(46, 160, 67)), Map.entry("YELLOW", new Color(214, 180, 0)),
            Map.entry("ORANGE", new Color(230, 120, 20)), Map.entry("RED", new Color(200, 40, 40)),
            Map.entry("ONLINE", new Color(46, 160, 67)), Map.entry("OFFLINE", new Color(200, 40, 40)),
            Map.entry("DEGRADED", new Color(214, 160, 0)), Map.entry("EMERGENCY", new Color(31, 111, 235)),
            Map.entry("PENDING", new Color(214, 160, 0)), Map.entry("VERIFIED", new Color(46, 160, 67)),
            Map.entry("REJECTED", new Color(130, 130, 130)), Map.entry("OPEN", new Color(200, 40, 40)),
            Map.entry("IN_PROGRESS", new Color(214, 160, 0)), Map.entry("RESOLVED", new Color(46, 160, 67)));

    /** An action that may fail; errors are shown in a dialog instead of crashing the app. */
    @FunctionalInterface
    public interface Action { void run() throws Exception; }

    private UI() {}

    public static void installLookAndFeel() {
        FlatLightLaf.setup();
        UIManager.put("Button.arc", 8);
        UIManager.put("Component.arc", 8);
        UIManager.put("Table.rowHeight", 28);
        UIManager.put("Table.showHorizontalLines", true);
    }

    public static void run(Component parent, Action action) {
        try {
            action.run();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static JTable table() {
        JTable t = new JTable();
        t.setAutoCreateRowSorter(true);
        t.setFillsViewportHeight(true);
        t.getTableHeader().setReorderingAllowed(false);   // keeps column numbers stable for selected(col)
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setDefaultRenderer(Object.class, new StatusRenderer());
        return t;
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(TITLE);
        return l;
    }

    public static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Color.GRAY);
        return l;
    }

    /**
     * Quick form dialog. Each default is either a String (text field) or a String[] (drop-down, first = selected).
     * @return the entered values, or null if cancelled
     */
    public static String[] form(Component parent, String title, String[] labels, Object[] defaults) {
        JPanel p = new JPanel(new GridLayout(0, 2, 8, 8));
        JComponent[] inputs = new JComponent[labels.length];
        for (int i = 0; i < labels.length; i++) {
            p.add(new JLabel(labels[i]));
            if (defaults[i] instanceof String[] options) {
                inputs[i] = new JComboBox<>(options);
            } else {
                inputs[i] = new JTextField(defaults[i] == null ? "" : defaults[i].toString(), 18);
            }
            p.add(inputs[i]);
        }
        if (JOptionPane.showConfirmDialog(parent, p, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                != JOptionPane.OK_OPTION) return null;
        String[] out = new String[labels.length];
        for (int i = 0; i < labels.length; i++) {
            out[i] = inputs[i] instanceof JComboBox<?> c ? String.valueOf(c.getSelectedItem())
                    : ((JTextField) inputs[i]).getText().trim();
            if (out[i].isEmpty()) throw new IllegalArgumentException(labels[i] + " is required");
        }
        return out;
    }

    /** Put `selected` first in the options so the drop-down starts on it. */
    public static String[] options(String selected, String... all) {
        String[] out = new String[all.length];
        out[0] = selected;
        int k = 1;
        for (String s : all) if (!s.equals(selected) && k < out.length) out[k++] = s;
        return out;
    }

    public static JPanel kpiCard(String label, JLabel value) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 229, 236)), BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        value.setFont(new Font("Segoe UI", Font.BOLD, 24));
        card.add(value, BorderLayout.CENTER);
        card.add(muted(label), BorderLayout.SOUTH);
        return card;
    }

    /** Colours known status words (GREEN, OFFLINE, PENDING ...) as badges. */
    static class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            super.getTableCellRendererComponent(t, v, sel, focus, r, c);
            Color color = v == null ? null : STATUS_COLORS.get(v.toString());
            if (color != null && !sel) {
                setBackground(color);
                setForeground(Color.WHITE);
                setFont(getFont().deriveFont(Font.BOLD));
            } else if (!sel) {
                setBackground(t.getBackground());
                setForeground(t.getForeground());
            }
            if (v == null) setText("-");
            return this;
        }
    }
}
