package Gui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.Map;

/** Wireframe B: Patient Intake & Search. Sub-tab 1 = registration form, sub-tab 2 = SearchPanel. */
public class IntakePanel extends JPanel {
    private final UI.StatusSink status;
    private final BrowserHospitalService hospital;
    private final Runnable onRegistered;

    private final UI.HintField patientId = UI.field("", "e.g. P00009");
    private final UI.HintField age = UI.field("", "0\u2013120");
    private final UI.HintField firstName = UI.field("", "First name");
    private final UI.HintField lastName = UI.field("", "Last name");
    private final UI.HintField complaint = UI.field("", "Describe the main concern");
    private final UI.DateField arrival = new UI.DateField(UI.nowStamp());
    private final JComboBox<String> triage = UI.combo(new String[]{
            "1 \u2014 most urgent", "2 \u2014 high priority", "3 \u2014 standard priority", "4 \u2014 least urgent"});

    public IntakePanel(UI.StatusSink status, BrowserHospitalService hospital, Runnable onRegistered) {
        this.status = status;
        this.hospital = hospital;
        this.onRegistered = onRegistered;

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(UI.left(UI.pageHeader("PATIENT SERVICES", "Patient Intake & Search",
                "Register new arrivals or review an existing patient record.")));
        content.add(Box.createVerticalStrut(14));

        // sub-tabs
        CardLayout cl = new CardLayout();
        JPanel host = new JPanel(cl);
        host.setOpaque(false);
        host.add(UI.pinTopLeft(buildFormCard(), 640), "form");
        host.add(UI.pinTopLeft(new SearchPanel(status, hospital), 640), "search");

        UI.UnderlineTab tNew = new UI.UnderlineTab("+  New patient intake", null);
        UI.UnderlineTab tSearch = new UI.UnderlineTab("Patient search", null);
        tNew.setActive(true);
        tNew.addActionListener(e -> { cl.show(host, "form"); tNew.setActive(true); tSearch.setActive(false); });
        tSearch.addActionListener(e -> { cl.show(host, "search"); tNew.setActive(false); tSearch.setActive(true); });
        JPanel tabRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabRow.setOpaque(false);
        tabRow.setBorder(new MatteBorder(0, 0, 1, 0, UI.BORDER));
        tabRow.add(tNew);
        tabRow.add(tSearch);
        content.add(UI.left(tabRow));
        content.add(Box.createVerticalStrut(16));
        content.add(UI.left(host));

        UI.asPage(this, content);
    }

    private JComponent buildFormCard() {
        UI.RoundedPanel card = UI.card(0);
        card.setLayout(new BorderLayout());

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setBorder(new EmptyBorder(14, 20, 12, 20));
        head.add(UI.left(UI.label("Register patient and first visit", Font.BOLD, 13, UI.TEXT)));
        head.add(UI.left(UI.label("Required fields are marked with an asterisk.", Font.PLAIN, 10, UI.MUTED)));
        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(head, BorderLayout.CENTER);
        north.add(UI.hr(), BorderLayout.SOUTH);
        card.add(north, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(18, 20, 20, 20));
        add(form, "Patient ID *", patientId, 0, 0, 1);
        add(form, "Age *", age, 1, 0, 1);
        add(form, "First name *", firstName, 0, 1, 1);
        add(form, "Last name *", lastName, 1, 1, 1);
        add(form, "Chief complaint *", complaint, 0, 2, 2);
        add(form, "Arrival time *", arrival, 0, 3, 1);
        add(form, "Triage level *", triage, 1, 3, 1);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        JButton register = UI.primaryButton("Register patient");
        JButton clear = UI.secondaryButton("Clear");
        register.addActionListener(e -> register());
        clear.addActionListener(e -> clear());
        buttons.add(register);
        buttons.add(clear);
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0; gc.gridy = 4; gc.gridwidth = 2; gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(6, 0, 0, 0);
        form.add(buttons, gc);

        card.add(form, BorderLayout.CENTER);
        return card;
    }

    private void add(JPanel form, String label, JComponent input, int x, int y, int w) {
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = x; gc.gridy = y; gc.gridwidth = w;
        gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(0, x == 0 ? 0 : 8, 14, (x == 0 && w == 1) ? 8 : 0);
        form.add(UI.labeled(label, input), gc);
    }

    private void register() {
        String id = patientId.getText().trim();
        if (id.isEmpty() || age.getText().trim().isEmpty() || firstName.getText().trim().isEmpty()
                || lastName.getText().trim().isEmpty() || complaint.getText().trim().isEmpty()
                || arrival.getText().trim().isEmpty()) {
            status.error("Please fill in every required field.");
            return;
        }
        int a;
        try { a = Integer.parseInt(age.getText().trim()); }
        catch (NumberFormatException ex) { status.error("Age must be a whole number from 0 to 120."); return; }
        if (a < 0 || a > 120) { status.error("Age must be a whole number from 0 to 120."); return; }
        if (!id.matches("P\\d{5}")) { status.error("Patient ID must be P followed by 5 digits."); return; }
        try {
            String message = hospital.perform("register", Map.of(
                "id", id,
                "first", firstName.getText().trim(),
                "last", lastName.getText().trim(),
                "age", age.getText().trim(),
                "complaint", complaint.getText().trim(),
                "triage", String.valueOf(triage.getSelectedIndex() + 1)));
            onRegistered.run();
            status.success(message);
            clear();
        } catch (Exception exception) {
            status.error(exception.getMessage());
        }
    }

    private void clear() {
        patientId.setText(""); age.setText(""); firstName.setText(""); lastName.setText(""); complaint.setText("");
        triage.setSelectedIndex(0);
        arrival.setText(UI.nowStamp());
    }
}
