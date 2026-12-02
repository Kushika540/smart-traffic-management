package com.smarttraffic.ui;

import com.smarttraffic.db.DB;

import javax.swing.*;
import javax.swing.table.TableModel;
import java.awt.*;

/**
 * Base class for list-style screens: title, toolbar of buttons, and a table filled from one SQL query.
 * Subclasses only supply the SQL and the buttons. Column 0 of the query must be the row's ID.
 */
public abstract class TablePanel extends JPanel implements Screen {
    protected final JTable table = UI.table();
    protected final JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    private final JLabel countLabel = UI.muted("");

    protected TablePanel(String title, String subtitle) {
        super(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel head = new JPanel(new BorderLayout(0, 4));
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.add(UI.title(title));
        titles.add(UI.muted(subtitle));
        head.add(titles, BorderLayout.NORTH);
        JPanel bar = new JPanel(new BorderLayout());
        bar.add(toolbar, BorderLayout.WEST);
        bar.add(countLabel, BorderLayout.EAST);
        head.add(bar, BorderLayout.SOUTH);

        add(head, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    protected abstract String sql();
    protected Object[] params() { return new Object[0]; }

    @Override
    public void refresh() {
        Object keep = selectedValue(0);
        TableModel model = DB.table(sql(), params());
        table.setModel(model);
        countLabel.setText(model.getRowCount() + " rows");
        if (keep != null) {
            for (int r = 0; r < table.getRowCount(); r++) {
                if (keep.equals(table.getValueAt(r, 0))) { table.setRowSelectionInterval(r, r); break; }
            }
        }
    }

    /** Adds a toolbar button. After the action runs, the table reloads. */
    protected JButton button(String text, UI.Action action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> UI.run(this, () -> { action.run(); refresh(); }));
        toolbar.add(b);
        return b;
    }

    protected Object selectedValue(int column) {
        int row = table.getSelectedRow();
        return row < 0 || column >= table.getColumnCount() ? null : table.getValueAt(row, column);
    }

    /** Value of `column` in the selected row; throws a friendly error when nothing is selected. */
    protected Object selected(int column) {
        Object v = selectedValue(column);
        if (table.getSelectedRow() < 0) throw new IllegalStateException("Please select a row first");
        return v;
    }

    protected boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    protected void info(String message) {
        JOptionPane.showMessageDialog(this, message);
    }
}
