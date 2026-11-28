package Gui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;

/** Wireframe B (Search tab): Patient ID field, Search button, large read-only result area. */
public class SearchPanel extends JPanel {
    private final UI.HintField idField = UI.field("", "e.g. P00002");
    private final JTextArea result = new JTextArea();

    public SearchPanel(UI.StatusSink status) {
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
            if (id.equalsIgnoreCase("P00002")) {          // wireframe sample data (from the PDF)
                result.setText(SAMPLE);
                result.setCaretPosition(0);
                status.success("Found patient P00002.");
            } else {
                result.setText("");
                status.error("No patient found with ID " + id + ".");
            }
        });
    }

    private static final String SAMPLE =
            "PATIENT\n"
          + "  ID:               P00002\n"
          + "  Name:             Jonas Okafor\n"
          + "  Age:              61\n\n"
          + "VISIT\n"
          + "  Visit ID:         V00002\n"
          + "  Status:           ASSIGNED\n"
          + "  Triage level:     2\n"
          + "  Chief complaint:  Chest tightness\n"
          + "  Arrival:          2026-11-18 08:20\n"
          + "  Staff:            Rita Shah (00004)\n"
          + "  Location:         Triage\n\n"
          + "CARE ENTRIES (oldest first)\n"
          + "  1. 2026-11-18 08:25  Vital signs check  \u2014 00004\n"
          + "  2. 2026-11-18 08:40  ECG recorded       \u2014 00004\n";
}
