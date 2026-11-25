package Gui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;

/** Wireframe C: Patient / Visit Workflow (Staff & Care tab). */
public class StaffCarePanel extends JPanel {
    private static final String NONE = "No assigned visits";
    private final UI.StatusSink status;
    private final JComboBox<String> assigned = UI.combo(new String[]{NONE});
    private final UI.HintField description = UI.field("", "Describe care provided");
    private final JButton record = UI.primaryButton("Record care");
    private final JButton complete = UI.secondaryButton("Complete visit");

    public StaffCarePanel(UI.StatusSink status) {
        this.status = status;

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(UI.left(UI.pageHeader("CLINICAL WORKFLOW", "Staff & Care",
                "Balance workloads, assign the next patient and document care.")));
        content.add(Box.createVerticalStrut(16));

        JPanel top = new JPanel(new GridBagLayout());
        top.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH; gc.gridy = 0;
        gc.gridx = 0; gc.weightx = 0.64; gc.insets = new Insets(0, 0, 0, 14);
        top.add(rosterCard(), gc);
        gc.gridx = 1; gc.weightx = 0.36; gc.insets = new Insets(0, 0, 0, 0);
        top.add(assignCard(), gc);
        content.add(UI.left(top));
        content.add(Box.createVerticalStrut(14));
        content.add(UI.left(careCard()));

        record.setEnabled(false);
        complete.setEnabled(false);
        UI.asPage(this, content);
    }

    private JComponent rosterCard() {
        UI.RoundedPanel card = UI.card(0);
        card.setLayout(new BorderLayout());
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setBorder(new EmptyBorder(14, 16, 12, 16));
        head.add(UI.left(UI.label("On-duty roster", Font.BOLD, 13, UI.TEXT)));
        head.add(UI.left(UI.label("4 staff members available", Font.PLAIN, 10, UI.MUTED)));
        card.add(head, BorderLayout.NORTH);

        Object[][] rows = {
                {UI.label("00001", Font.BOLD, 11, UI.TEXT), UI.label("Marcus Lee", Font.BOLD, 12, UI.TEXT), UI.badge("TECH"), UI.workload(2)},
                {UI.label("00002", Font.BOLD, 11, UI.TEXT), UI.label("Nina Park", Font.BOLD, 12, UI.TEXT), UI.badge("NURSE"), UI.workload(0)},
                {UI.label("00003", Font.BOLD, 11, UI.TEXT), UI.label("Samuel Ortiz", Font.BOLD, 12, UI.TEXT), UI.badge("RESIDENT"), UI.workload(1)},
                {UI.label("00004", Font.BOLD, 11, UI.TEXT), UI.label("Anika Shah", Font.BOLD, 12, UI.TEXT), UI.badge("ATTENDING"), UI.workload(1)}};
        card.add(UI.grid(new String[]{"STAFF ID", "NAME", "SENIORITY", "WORKLOAD"},
                new double[]{0.8, 1.4, 1.0, 1.2}, rows), BorderLayout.CENTER);
        return card;
    }

    private JComponent assignCard() {
        UI.RoundedPanel card = UI.card(18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(UI.left(new UI.IconBox(UI.IconBox.CLIPBOARD, 34, UI.ACCENT_SOFT, UI.ACCENT)));
        card.add(Box.createVerticalStrut(12));
        card.add(UI.left(UI.label("Assign next patient", Font.BOLD, 13, UI.TEXT)));
        card.add(Box.createVerticalStrut(4));
        card.add(UI.left(new JLabel("<html><body style='width:250px;color:#7A8296;font-size:10px'>"
                + "Select the minimum clinical seniority required. The lowest-workload qualified staff member will be assigned.</body></html>")));
        card.add(Box.createVerticalStrut(14));
        card.add(UI.left(UI.label("Minimum seniority", Font.BOLD, 11, UI.TEXT)));
        card.add(Box.createVerticalStrut(5));
        JComboBox<String> seniority = UI.combo(new String[]{"TECH", "NURSE", "RESIDENT", "ATTENDING"});
        seniority.setSelectedItem("NURSE");
        seniority.setAlignmentX(Component.LEFT_ALIGNMENT);
        seniority.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        card.add(seniority);
        card.add(Box.createVerticalStrut(14));
        JButton assign = UI.primaryButton("Assign next patient");
        assign.setAlignmentX(Component.LEFT_ALIGNMENT);
        assign.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        assign.addActionListener(e -> {
            assigned.removeAllItems();
            assigned.addItem("V00004 \u00B7 Maya Thompson");
            record.setEnabled(true);
            complete.setEnabled(true);
            status.success("Assigned Nina Park (00002) to visit V00004 for patient P00004. Workload is now 1.");
        });
        card.add(assign);
        return card;
    }

    private JComponent careCard() {
        UI.RoundedPanel card = UI.card(18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(UI.left(UI.label("Visit care & completion", Font.BOLD, 13, UI.TEXT)));
        card.add(UI.left(UI.label("Record an entry or complete an assigned visit.", Font.PLAIN, 10, UI.MUTED)));
        card.add(Box.createVerticalStrut(14));

        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL; gc.gridy = 0;
        gc.gridx = 0; gc.weightx = 1.0; gc.insets = new Insets(0, 0, 0, 12);
        row.add(UI.labeled("Assigned visit", assigned), gc);
        gc.gridx = 1; gc.weightx = 1.0;
        row.add(UI.labeled("Description", description), gc);
        gc.gridx = 2; gc.weightx = 0.8; gc.insets = new Insets(0, 0, 0, 0);
        row.add(UI.labeled("Timestamp", new UI.DateField(UI.nowStamp())), gc);
        card.add(UI.left(row));
        card.add(Box.createVerticalStrut(14));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(record);
        buttons.add(complete);
        card.add(UI.left(buttons));

        record.addActionListener(e -> {
            if (description.getText().trim().isEmpty()) { status.error("Enter a description of the care provided."); return; }
            status.success("Recorded care on visit V00004.");
            description.setText("");
        });
        complete.addActionListener(e -> {
            status.success("Completed visit V00004.");
            assigned.removeAllItems();
            assigned.addItem(NONE);
            record.setEnabled(false);
            complete.setEnabled(false);
        });
        return card;
    }
}
