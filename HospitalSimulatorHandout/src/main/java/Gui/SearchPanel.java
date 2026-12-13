package Gui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.Optional;

/** Patient ID search backed by the current hospital service state. */
public class SearchPanel extends JPanel {
    private final UI.HintField idField = UI.field("", "e.g. P00002");
    private final JTextArea result = new JTextArea();

    public SearchPanel(UI.StatusSink status, BrowserHospitalService hospital) {
        setOpaque(false);
        setLayout(new BorderLayout());

        UI.RoundedPanel card = UI.card(0);
        card.setLayout(new BorderLayout());

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setBorder(new EmptyBorder(14, 20, 12, 20));
        head.add(UI.left(UI.label("Find a patient", Font.BOLD, 13, UI.TEXT)));
        head.add(UI.left(UI.label("Enter a patient ID to see their visit and care history.", Font.PLAIN, 10, UI.MUTED)));
        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(head, BorderLayout.CENTER);
        north.add(UI.hr(), BorderLayout.SOUTH);
        card.add(north, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(18, 20, 20, 20));

        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.add(UI.labeled("Patient ID *", idField), BorderLayout.CENTER);
        JPanel btnWrap = new JPanel(new BorderLayout());
        btnWrap.setOpaque(false);
        JButton search = UI.primaryButton("Search");
        btnWrap.add(search, BorderLayout.SOUTH);
        row.add(btnWrap, BorderLayout.EAST);
        body.add(UI.left(row));
        body.add(Box.createVerticalStrut(14));

        result.setEditable(false);
        result.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        result.setForeground(UI.TEXT);
        result.setOpaque(false);
        result.setBorder(new EmptyBorder(10, 12, 10, 12));
        JScrollPane sp = new JScrollPane(result);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        UI.RoundedPanel resultBox = new UI.RoundedPanel(UI.HEADER_BG, UI.BORDER, 10);
        resultBox.setLayout(new BorderLayout());
        resultBox.setPreferredSize(new Dimension(560, 250));
        resultBox.add(sp);
        body.add(UI.left(UI.label("Result", Font.BOLD, 11, UI.TEXT)));
        body.add(Box.createVerticalStrut(5));
        body.add(UI.left(resultBox));
        card.add(body, BorderLayout.CENTER);
        add(card, BorderLayout.NORTH);

        search.addActionListener(e -> {
            String id = idField.getText().trim();
            if (id.isEmpty()) { status.error("Enter a patient ID to search."); return; }
            Optional<BrowserHospitalService.PatientSearchSummary> found = hospital.searchPatient(id);
            if (found.isPresent()) {
                result.setText(format(found.get()));
                result.setCaretPosition(0);
                status.success("Found patient " + found.get().patientId() + ".");
            } else {
                result.setText("");
                status.error("No patient found with ID " + id + ".");
            }
        });
    }

    private String format(BrowserHospitalService.PatientSearchSummary patient) {
        StringBuilder text = new StringBuilder("PATIENT\n")
                .append("  ID:               ").append(patient.patientId()).append('\n')
                .append("  Name:             ").append(patient.patientName()).append('\n')
                .append("  Age:              ").append(patient.age()).append('\n')
                .append("  Stage:            ").append(patient.currentStage()).append("\n\n")
                .append("VISIT\n")
                .append("  Visit ID:         ").append(patient.visitId()).append('\n')
                .append("  Status:           ").append(patient.visitStatus()).append('\n')
                .append("  Triage level:     ").append(patient.triageLevel()).append('\n')
                .append("  Chief complaint:  ").append(patient.complaint()).append('\n')
                .append("  Staff:            ").append(patient.staffName()).append('\n')
                .append("  Location:         ").append(patient.location()).append("\n\n")
                .append("CARE ENTRIES\n");
        if (patient.careEntries().isEmpty()) {
            text.append("  No care entries.\n");
        } else {
            for (int i = 0; i < patient.careEntries().size(); i++) {
                BrowserHospitalService.CareEntrySummary entry = patient.careEntries().get(i);
                text.append("  ").append(i + 1).append(". ").append(entry.timestamp())
                        .append("  ").append(entry.description())
                        .append("  \u2014 ").append(entry.performedBy()).append('\n');
            }
        }
        return text.toString();
    }
}
