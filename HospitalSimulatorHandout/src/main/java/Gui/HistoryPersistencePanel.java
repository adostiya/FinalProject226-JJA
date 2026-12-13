package Gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.Map;

/** Displays the live care history and SQLite save/reload controls. */
public class HistoryPersistencePanel extends JPanel {
    private final UI.StatusSink status;
    private final BrowserHospitalService hospital;
    private final Runnable onStateChanged;
    private final JPanel logHost = new JPanel(new BorderLayout());

    public HistoryPersistencePanel(
            UI.StatusSink status, BrowserHospitalService hospital, Runnable onStateChanged) {
        this.status = status;
        this.hospital = hospital;
        this.onStateChanged = onStateChanged;

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(UI.left(UI.pageHeader("RECORDS", "History & Persistence",
                "Review care actions and save or reload the hospital state.")));
        content.add(Box.createVerticalStrut(16));
        content.add(UI.left(logCard()));
        content.add(Box.createVerticalStrut(14));
        content.add(UI.left(persistenceCard()));
        UI.asPage(this, content);
        refresh();
    }

    public void refresh() {
        List<BrowserHospitalService.CareEntrySummary> entries = hospital.getCareHistory();
        logHost.removeAll();
        if (entries.isEmpty()) {
            JLabel empty = UI.label("No care entries recorded.", Font.PLAIN, 12, UI.MUTED);
            empty.setBorder(new EmptyBorder(16, 16, 20, 16));
            logHost.add(empty, BorderLayout.CENTER);
        } else {
            Object[][] rows = new Object[entries.size()][];
            for (int i = 0; i < entries.size(); i++) {
                BrowserHospitalService.CareEntrySummary entry = entries.get(i);
                rows[i] = new Object[]{
                        UI.badge(String.valueOf(i + 1)),
                        UI.label(valueOrDash(entry.visitId()), Font.BOLD, 11, UI.TEXT),
                        UI.label(entry.patientId(), Font.BOLD, 11, UI.TEXT),
                        entry.description(),
                        entry.timestamp(),
                        valueOrDash(entry.performedBy())
                };
            }
            logHost.add(UI.grid(
                    new String[]{"RECENT", "VISIT ID", "PATIENT ID", "CARE", "TIMESTAMP", "STAFF ID"},
                    new double[]{0.5, 0.8, 0.8, 2.0, 1.4, 0.8}, rows), BorderLayout.CENTER);
        }
        logHost.revalidate();
        logHost.repaint();
    }

    private JComponent logCard() {
        UI.RoundedPanel card = UI.card(0);
        card.setLayout(new BorderLayout());

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(new EmptyBorder(14, 16, 12, 16));
        JPanel title = new JPanel();
        title.setOpaque(false);
        title.setLayout(new BoxLayout(title, BoxLayout.Y_AXIS));
        title.add(UI.left(UI.label("Hospital-wide care log", Font.BOLD, 13, UI.TEXT)));
        title.add(UI.left(UI.label("Newest entry first. Undo removes the newest entry only.",
                Font.PLAIN, 10, UI.MUTED)));
        head.add(title, BorderLayout.WEST);
        JButton undo = UI.secondaryButton("Undo newest entry");
        undo.addActionListener(e -> perform("undo"));
        head.add(undo, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        logHost.setOpaque(false);
        JScrollPane scroll = new JScrollPane(logHost);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setPreferredSize(new Dimension(900, 260));
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JComponent persistenceCard() {
        UI.RoundedPanel card = UI.card(18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(UI.left(UI.label("Save & restore", Font.BOLD, 13, UI.TEXT)));
        card.add(UI.left(UI.label("Unsaved changes remain in memory until saved.", Font.PLAIN, 10, UI.MUTED)));
        card.add(Box.createVerticalStrut(14));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        JButton save = UI.primaryButton("Save to SQLite");
        JButton reload = UI.secondaryButton("Reload from SQLite");
        save.addActionListener(e -> perform("save"));
        reload.addActionListener(e -> perform("reload"));
        buttons.add(save);
        buttons.add(reload);
        card.add(UI.left(buttons));
        card.add(Box.createVerticalStrut(14));

        Object[][] files = {
                {UI.label("data/hospital.db", Font.BOLD, 11, UI.TEXT),
                        "Patients, staff, Visits, waiting queues, workloads, and care records"},
                {UI.label("data/live/hospital-layout.csv", Font.BOLD, 11, UI.TEXT),
                        "Hospital locations and weighted connections"}
        };
        JPanel grid = UI.grid(new String[]{"FILE", "SAVED STATE"}, new double[]{1.3, 3.0}, files);
        UI.RoundedPanel box = new UI.RoundedPanel(Color.WHITE, UI.BORDER, 10);
        box.setLayout(new BorderLayout());
        box.setBorder(new EmptyBorder(1, 1, 1, 1));
        box.add(grid);
        card.add(UI.left(box));
        return card;
    }

    private void perform(String action) {
        try {
            String message = hospital.perform(action, Map.of());
            onStateChanged.run();
            status.success(message);
        } catch (Exception exception) {
            status.error("Operation failed: " + exception.getMessage());
        }
    }

    private static String valueOrDash(String value) {
        return value == null || value.isBlank() ? "\u2014" : value;
    }
}
