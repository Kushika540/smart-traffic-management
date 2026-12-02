package com.smarttraffic.ui.screens;

import com.smarttraffic.config.AppConfig;
import com.smarttraffic.db.DB;
import com.smarttraffic.service.Audit;
import com.smarttraffic.service.BackupService;
import com.smarttraffic.ui.Screen;
import com.smarttraffic.ui.UI;

import javax.swing.*;
import java.awt.*;
import java.io.File;

/** Screen 17: AI / signal settings saved to config.properties, database backup, and the audit log. */
public class SettingsScreen extends JPanel implements Screen {
    private static final String[][] FIELDS = {
            {"ai.confidenceThreshold", "AI confidence threshold (0-1)"},
            {"signal.minGreen", "Adaptive minimum green (s)"},
            {"signal.maxGreen", "Adaptive maximum green (s)"},
            {"signal.cycleSeconds", "Signal cycle length (s)"},
            {"simulator.intervalSeconds", "Edge report interval (s)"},
            {"emergency.holdSeconds", "Emergency green hold (s)"}};
    private final JTextField[] inputs = new JTextField[FIELDS.length];
    private final JTable audit = UI.table();

    public SettingsScreen() {
        super(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        for (int i = 0; i < FIELDS.length; i++) {
            form.add(new JLabel(FIELDS[i][1]));
            inputs[i] = new JTextField(10);
            form.add(inputs[i]);
        }
        JButton save = new JButton("Save Settings");
        JButton backup = new JButton("Backup Database Now");
        form.add(save);
        form.add(backup);
        save.addActionListener(e -> UI.run(this, this::save));
        backup.addActionListener(e -> UI.run(this, () -> {
            File f = BackupService.backup();
            JOptionPane.showMessageDialog(this, "Backup written to\n" + f.getAbsolutePath());
            refresh();
        }));

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(UI.title("Settings & Database Backup"), BorderLayout.NORTH);
        JPanel formWrap = new JPanel(new FlowLayout(FlowLayout.LEFT));
        formWrap.add(form);
        top.add(formWrap, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.add(UI.muted("Audit log - last 200 actions"), BorderLayout.NORTH);
        bottom.add(new JScrollPane(audit), BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(bottom, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        for (int i = 0; i < FIELDS.length; i++) inputs[i].setText(AppConfig.get(FIELDS[i][0]));
        audit.setModel(DB.table("SELECT audit_id AS ID, created_at AS Time, username AS User, action AS Action, "
                + "details AS Details FROM audit_log ORDER BY audit_id DESC LIMIT 200"));
    }

    private void save() {
        double threshold = Double.parseDouble(inputs[0].getText().trim());
        int min = Integer.parseInt(inputs[1].getText().trim()), max = Integer.parseInt(inputs[2].getText().trim());
        int cycle = Integer.parseInt(inputs[3].getText().trim());
        if (threshold < 0 || threshold > 1) throw new IllegalArgumentException("Threshold must be between 0 and 1");
        if (min < 5 || max <= min || cycle < 4 * min + 16) throw new IllegalArgumentException(
                "Need min >= 5, max > min, and cycle >= 4 x min + 16 (four roads plus yellows)");
        for (int i = 0; i < FIELDS.length; i++) {
            String value = inputs[i].getText().trim();
            if (i > 0) Integer.parseInt(value);           // whole numbers only
            AppConfig.set(FIELDS[i][0], value);
        }
        AppConfig.save();
        Audit.log("SETTINGS_SAVE", "threshold=" + threshold + " minGreen=" + min + " maxGreen=" + max + " cycle=" + cycle);
        JOptionPane.showMessageDialog(this, "Saved. New values apply from the next edge report.");
        refresh();
    }
}
