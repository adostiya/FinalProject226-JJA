package Gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.Map;

/** Live staff assignment and Visit care actions for the Swing application. */
public class StaffCarePanel extends JPanel {
    private record VisitOption(String visitId, String patientId, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private final UI.StatusSink status;
    private final BrowserHospitalService hospital;
    private final Runnable onStateChanged;
    private final JPanel rosterHost = new JPanel(new BorderLayout());
    private final JLabel rosterSummary = UI.label("", Font.PLAIN, 10, UI.MUTED);
    private final JComboBox<String> minimumSeniority =
            UI.combo(new String[]{"TECH", "NURSE", "RESIDENT", "ATTENDING"});
    private final JComboBox<VisitOption> assigned = new JComboBox<>();
    private final UI.HintField description = UI.field("", "Describe care provided");
    private final JButton record = UI.primaryButton("Record care");
    private final JButton complete = UI.secondaryButton("Complete visit");

    public StaffCarePanel(UI.StatusSink status, BrowserHospitalService hospital, Runnable onStateChanged) {
        this.status = status;
        this.hospital = hospital;
        this.onStateChanged = onStateChanged;
        minimumSeniority.setSelectedItem("NURSE");

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(UI.left(UI.pageHeader("CLINICAL WORKFLOW", "Staff & Care",
                "Assign available staff and record care on an active visit.")));
        content.add(Box.createVerticalStrut(16));

        JPanel top = new JPanel(new GridBagLayout());
        top.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH;
        gc.gridy = 0;
        gc.gridx = 0;
        gc.weightx = 0.64;
        gc.insets = new Insets(0, 0, 0, 14);
        top.add(rosterCard(), gc);
        gc.gridx = 1;
        gc.weightx = 0.36;
        gc.insets = new Insets(0, 0, 0, 0);
        top.add(assignCard(), gc);
        content.add(UI.left(top));
        content.add(Box.createVerticalStrut(14));
        content.add(UI.left(careCard()));

        UI.asPage(this, content);
        refresh();
    }

    public void refresh() {
        List<BrowserHospitalService.StaffSummary> staff = hospital.getStaffSummary();
        rosterSummary.setText(staff.size() + " staff members in the active roster");
        Object[][] rows = new Object[staff.size()][];
        for (int i = 0; i < staff.size(); i++) {
            BrowserHospitalService.StaffSummary member = staff.get(i);
            rows[i] = new Object[]{
                    UI.label(member.id(), Font.BOLD, 11, UI.TEXT),
                    UI.label(member.name(), Font.BOLD, 12, UI.TEXT),
                    UI.badge(member.seniority()),
                    UI.workload(member.workload())
            };
        }
        rosterHost.removeAll();
        rosterHost.add(UI.grid(new String[]{"STAFF ID", "NAME", "SENIORITY", "WORKLOAD"},
                new double[]{0.8, 1.4, 1.0, 1.2}, rows), BorderLayout.CENTER);

        String selectedVisitId = selectedVisitId();
        DefaultComboBoxModel<VisitOption> visitModel = new DefaultComboBoxModel<>();
        List<BrowserHospitalService.ActiveVisitSummary> activeVisits = hospital.getActiveVisits();
        for (BrowserHospitalService.ActiveVisitSummary visit : activeVisits) {
            visitModel.addElement(new VisitOption(visit.visitId(), visit.patientId(), visit.toString()));
        }
        if (activeVisits.isEmpty()) {
            visitModel.addElement(new VisitOption(null, null, "No assigned visits"));
        }
        assigned.setModel(visitModel);
        if (selectedVisitId != null) {
            for (int i = 0; i < visitModel.getSize(); i++) {
                VisitOption option = visitModel.getElementAt(i);
                if (selectedVisitId.equals(option.visitId())) {
                    assigned.setSelectedIndex(i);
                    break;
                }
            }
        }
        boolean hasActiveVisits = !activeVisits.isEmpty();
        record.setEnabled(hasActiveVisits);
        complete.setEnabled(hasActiveVisits);
        rosterHost.revalidate();
        rosterHost.repaint();
    }

    private JComponent rosterCard() {
        UI.RoundedPanel card = UI.card(0);
        card.setLayout(new BorderLayout());
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setBorder(new EmptyBorder(14, 16, 12, 16));
        head.add(UI.left(UI.label("On-duty roster", Font.BOLD, 13, UI.TEXT)));
        head.add(UI.left(rosterSummary));
        card.add(head, BorderLayout.NORTH);
        rosterHost.setOpaque(false);
        card.add(rosterHost, BorderLayout.CENTER);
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
                + "The lowest-workload qualified staff member is selected automatically.</body></html>")));
        card.add(Box.createVerticalStrut(14));
        card.add(UI.left(UI.labeled("Minimum seniority", minimumSeniority)));
        card.add(Box.createVerticalStrut(14));
        JButton assign = UI.primaryButton("Assign next patient");
        assign.setAlignmentX(Component.LEFT_ALIGNMENT);
        assign.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        assign.addActionListener(e -> perform("assign",
                Map.of("seniority", String.valueOf(minimumSeniority.getSelectedItem()))));
        card.add(assign);
        return card;
    }

    private JComponent careCard() {
        UI.RoundedPanel card = UI.card(18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(UI.left(UI.label("Visit care & completion", Font.BOLD, 13, UI.TEXT)));
        card.add(UI.left(UI.label("Care is linked to the active Visit and assigned staff.", Font.PLAIN, 10, UI.MUTED)));
        card.add(Box.createVerticalStrut(14));

        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.gridy = 0;
        gc.gridx = 0;
        gc.weightx = 1.1;
        gc.insets = new Insets(0, 0, 0, 12);
        row.add(UI.labeled("Assigned visit", assigned), gc);
        gc.gridx = 1;
        gc.weightx = 1.5;
        gc.insets = new Insets(0, 0, 0, 0);
        row.add(UI.labeled("Care description", description), gc);
        card.add(UI.left(row));
        card.add(Box.createVerticalStrut(14));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(record);
        buttons.add(complete);
        card.add(UI.left(buttons));

        record.addActionListener(e -> {
            VisitOption visit = selectedVisit();
            if (visit == null) {
                status.error("Select an active assigned visit.");
                return;
            }
            String care = description.getText().trim();
            if (care.isEmpty()) {
                status.error("Enter a description of the care provided.");
                return;
            }
            if (perform("care", Map.of("patient", visit.patientId(), "care", care))) {
                description.setText("");
            }
        });
        complete.addActionListener(e -> {
            VisitOption visit = selectedVisit();
            if (visit == null) {
                status.error("Select an active assigned visit.");
                return;
            }
            perform("complete", Map.of("patient", visit.patientId()));
        });
        return card;
    }

    private boolean perform(String action, Map<String, String> fields) {
        try {
            status.success(hospital.perform(action, fields));
            onStateChanged.run();
            return true;
        } catch (Exception exception) {
            status.error("Operation failed: " + exception.getMessage());
            return false;
        }
    }

    private VisitOption selectedVisit() {
        Object selected = assigned.getSelectedItem();
        if (selected instanceof VisitOption visit && visit.visitId() != null) {
            return visit;
        }
        return null;
    }

    private String selectedVisitId() {
        VisitOption visit = selectedVisit();
        return visit == null ? null : visit.visitId();
    }
}
