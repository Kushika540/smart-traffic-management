package com.smarttraffic.ui.screens;

import com.smarttraffic.db.DB;
import com.smarttraffic.service.Audit;
import com.smarttraffic.service.ReportService;
import com.smarttraffic.ui.Screen;
import com.smarttraffic.ui.UI;

import javax.swing.*;
import java.awt.*;
import java.io.File;

/** Screen 15: pick a report, view it, export it to CSV. */
public class ReportScreen extends JPanel implements Screen {
    private final JComboBox<String> report = new JComboBox<>(ReportService.REPORTS.keySet().toArray(new String[0]));
    private final JTable table = UI.table();

    public ReportScreen() {
        super(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel head = new JPanel(new BorderLayout(0, 6));
        head.add(UI.title("Reports & Analytics"), BorderLayout.NORTH);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        bar.add(report);
        JButton gen = new JButton("Generate");
        JButton csv = new JButton("Export CSV");
        JButton agg = new JButton("Refresh Hourly Analytics");
        bar.add(gen); bar.add(csv); bar.add(agg);
        head.add(bar, BorderLayout.SOUTH);

        gen.addActionListener(e -> UI.run(this, this::refresh));
        report.addActionListener(e -> UI.run(this, this::refresh));
        agg.addActionListener(e -> UI.run(this, () -> {
            ReportService.refreshAnalytics();
            report.setSelectedItem("Hourly Analytics (traffic_analytics)");
        }));
        csv.addActionListener(e -> UI.run(this, this::export));

        add(head, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        table.setModel(DB.table(ReportService.REPORTS.get((String) report.getSelectedItem())));
    }

    private void export() throws Exception {
        String name = ((String) report.getSelectedItem()).replaceAll("[^A-Za-z0-9]+", "_") + ".csv";
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(name));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        ReportService.exportCsv(table.getModel(), fc.getSelectedFile());
        Audit.log("REPORT_EXPORT", fc.getSelectedFile().getName());
        JOptionPane.showMessageDialog(this, "Saved " + fc.getSelectedFile().getAbsolutePath());
    }
}
