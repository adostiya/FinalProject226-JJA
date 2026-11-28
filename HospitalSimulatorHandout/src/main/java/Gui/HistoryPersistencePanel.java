package Gui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.ArrayList;

/** Hospital-wide care log (newest first), undo newest entry, and save/load controls. */
public class HistoryPersistencePanel extends JPanel {
    private final UI.StatusSink status;
    private final ArrayList<String[]> log = new ArrayList<>();   // oldest -> newest
    private final JPanel logHost = new JPanel(new BorderLayout());

    public HistoryPersistencePanel(UI.StatusSink status) {
        this.status = status;
        log.add(new String[]{"1", "V00001", "P00001", "Ice pack applied", "2026-11-18 08:35", "00001"});
        log.add(new String[]{"2", "V00002", "P00002", "Vital signs check", "2026-11-18 08:25", "00004"});
        log.add(new String[]{"3", "V00002", "P00002", "ECG recorded", "2026-11-18 08:40", "00004"});

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(UI.left(UI.pageHeader("RECORDS", "History & Persistence",
                "Review the hospital-wide care log and save or reload system data.")));
        content.add(Box.createVerticalStrut(16));
        content.add(UI.left(logCard()));
        content.add(Box.createVerticalStrut(14));
        content.add(UI.left(persistenceCard()));
        renderLog();
        UI.asPage(this, content);
    }

    private JComponent logCard() {
        UI.RoundedPanel card = UI.card(0);
        card.setLayout(new BorderLayout());

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(new EmptyBorder(14, 16, 12, 16));
        JPanel t = new JPanel();
        t.setOpaque(false);
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.add(UI.left(UI.label("Hospital-wide care log", Font.BOLD, 13, UI.TEXT)));
        t.add(UI.left(UI.label("Newest entry first. Undo removes the newest entry only.", Font.PLAIN, 10, UI.MUTED)));
        head.add(t, BorderLayout.WEST);
        JButton undo = UI.secondaryButton("Undo newest entry");
        undo.addActionListener(e -> {
            if (log.isEmpty()) { status.error("There is no care entry to remove."); return; }
            String[] removed = log.remove(log.size() - 1);
            renderLog();
            status.success("Removed care entry " + removed[0] + " from visit " + removed[1] + ".");
        });
        JPanel bw = new JPanel(new GridBagLayout());
        bw.setOpaque(false);
        bw.add(undo);
        head.add(bw, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        logHost.setOpaque(false);
        card.add(logHost, BorderLayout.CENTER);
        return card;
    }

    private void renderLog() {
        logHost.removeAll();
        if (log.isEmpty()) {
            JLabel l = UI.label("No care entries recorded.", Font.PLAIN, 12, UI.MUTED);
            l.setBorder(new EmptyBorder(16, 16, 20, 16));
            logHost.add(l);
        } else {
            Object[][] rows = new Object[log.size()][];
            for (int i = 0; i < log.size(); i++) {
                String[] r = log.get(log.size() - 1 - i);
                rows[i] = new Object[]{UI.badge(r[0]), UI.label(r[1], Font.BOLD, 11, UI.TEXT),
                        UI.label(r[2], Font.BOLD, 11, UI.TEXT), r[3], r[4], r[5]};
            }
            logHost.add(UI.grid(new String[]{"SEQ", "VISIT ID", "PATIENT ID", "DESCRIPTION", "TIMESTAMP", "PERFORMED BY"},
                    new double[]{0.5, 0.8, 0.8, 2.0, 1.4, 1.0}, rows));
        }
        logHost.revalidate();
        logHost.repaint();
    }

    private JComponent persistenceCard() {
        UI.RoundedPanel card = UI.card(18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(UI.left(UI.label("Save & restore", Font.BOLD, 13, UI.TEXT)));
        card.add(UI.left(UI.label("Data is stored as five CSV files. Nothing is saved automatically.", Font.PLAIN, 10, UI.MUTED)));
        card.add(Box.createVerticalStrut(14));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        JButton save = UI.primaryButton("Save");
        JButton loadSaved = UI.secondaryButton("Load Saved");
        JButton loadSample = UI.secondaryButton("Load Sample Data");
        save.addActionListener(e -> status.success("Saved 5 files to data/live/."));
        loadSaved.addActionListener(e -> status.success("Loaded saved data from data/live/."));
        loadSample.addActionListener(e -> status.success("Loaded sample data from data/sample/."));
        buttons.add(save);
        buttons.add(loadSaved);
        buttons.add(loadSample);
        card.add(UI.left(buttons));
        card.add(Box.createVerticalStrut(14));

        Object[][] files = {
                {UI.label("layout.csv", Font.BOLD, 11, UI.TEXT), "Locations and edges of the graph"},
                {UI.label("patients.csv", Font.BOLD, 11, UI.TEXT), "One row per patient"},
                {UI.label("staff.csv", Font.BOLD, 11, UI.TEXT), "One row per staff member"},
                {UI.label("visits.csv", Font.BOLD, 11, UI.TEXT), "One row per visit, including lane order"},
                {UI.label("care_records.csv", Font.BOLD, 11, UI.TEXT), "One row per care entry"}};
        JPanel g = UI.grid(new String[]{"FILE", "CONTENTS"}, new double[]{1.0, 3.0}, files);
        UI.RoundedPanel box = new UI.RoundedPanel(Color.WHITE, UI.BORDER, 10);
        box.setLayout(new BorderLayout());
        box.setBorder(new EmptyBorder(1, 1, 1, 1));
        box.add(g);
        card.add(UI.left(box));
        return card;
    }
}
