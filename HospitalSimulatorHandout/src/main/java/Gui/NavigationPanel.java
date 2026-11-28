package Gui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.Map;

/** Wireframe D: Hospital Navigation. */
public class NavigationPanel extends JPanel {
    private static final String PROMPT = "Select a start location and a destination.";
    private static final String[] LOCATIONS = {"Select location", "Entrance", "Registration", "Waiting Room", "Triage",
            "Treatment Room 1", "Treatment Room 2", "Radiology", "Laboratory", "Pharmacy", "Elevator Lobby",
            "Cafeteria", "Storage Annex"};

    private final UI.StatusSink status;
    private final BrowserHospitalService hospital;
    private final JComboBox<String> visit = UI.combo(new String[]{
            "V00004 \u00B7 Maya Thompson", "V00007 \u00B7 Liam Foster", "V00003 \u00B7 Sofia Bennett"});
    private final JComboBox<String> start = UI.combo(LOCATIONS);
    private final JComboBox<String> dest = UI.combo(LOCATIONS);
    private final JTextArea route = new JTextArea(PROMPT);

    public NavigationPanel(UI.StatusSink status, BrowserHospitalService hospital) {
        this.status = status;
        this.hospital = hospital;

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(UI.left(UI.pageHeader("WAYFINDING", "Hospital Navigation",
                "Find the shortest route and update a patient's location.")));
        content.add(Box.createVerticalStrut(16));

        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH; gc.gridy = 0; gc.weighty = 1;
        gc.gridx = 0; gc.weightx = 0.38; gc.insets = new Insets(0, 0, 0, 14);
        row.add(planCard(), gc);
        gc.gridx = 1; gc.weightx = 0.62; gc.insets = new Insets(0, 0, 0, 0);
        row.add(detailsCard(), gc);
        content.add(UI.left(row));

        UI.asPage(this, content);
    }

    private JComponent planCard() {
        UI.RoundedPanel card = UI.card(18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(UI.left(UI.label("Plan a route", Font.BOLD, 13, UI.TEXT)));
        card.add(UI.left(UI.label("Choose an active visit and destination.", Font.PLAIN, 10, UI.MUTED)));
        card.add(Box.createVerticalStrut(14));

        card.add(UI.left(UI.labeled("Visit", visit)));
        card.add(Box.createVerticalStrut(12));
        card.add(UI.left(UI.labeled("Start", start)));
        card.add(Box.createVerticalStrut(4));
        JButton use = UI.linkButton("<html><span style='color:#3358E4'><b>Use visit location</b></span>"
                + " <span style='color:#7A8296'>(Waiting Room)</span></html>");
        use.setAlignmentX(Component.LEFT_ALIGNMENT);
        use.addActionListener(e -> start.setSelectedItem("Waiting Room"));
        card.add(use);
        card.add(Box.createVerticalStrut(8));
        card.add(UI.left(UI.labeled("Destination", dest)));
        card.add(Box.createVerticalStrut(16));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        JButton find = UI.primaryButton("Find route");
        JButton move = UI.secondaryButton("Move visit here");
        find.addActionListener(e -> findRoute());
        move.addActionListener(e -> {
            if (dest.getSelectedIndex() <= 0) { status.error("Select a start location and a destination."); return; }
            status.success("Moved visit " + ((String) visit.getSelectedItem()).substring(0, 6)
                    + " to " + dest.getSelectedItem() + ".");
        });
        buttons.add(find);
        buttons.add(move);
        card.add(UI.left(buttons));
        return card;
    }

    private JComponent detailsCard() {
        UI.RoundedPanel card = UI.card(18);
        card.setLayout(new BorderLayout(0, 12));
        card.setPreferredSize(new Dimension(520, 330));

        JPanel head = new JPanel(new BorderLayout(10, 0));
        head.setOpaque(false);
        head.add(new UI.IconBox(UI.IconBox.ROUTE, 30, UI.ACCENT_SOFT, UI.ACCENT), BorderLayout.WEST);
        JPanel t = new JPanel();
        t.setOpaque(false);
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.add(UI.left(UI.label("Route details", Font.BOLD, 13, UI.TEXT)));
        t.add(UI.left(UI.label("Shortest available path", Font.PLAIN, 10, UI.MUTED)));
        head.add(t, BorderLayout.CENTER);
        card.add(head, BorderLayout.NORTH);

        JPanel mid = new JPanel(new GridBagLayout());
        mid.setOpaque(false);
        mid.add(new UI.IconBox(UI.IconBox.ROUTE, 64, null, new Color(0xC3C8D4)));
        card.add(mid, BorderLayout.CENTER);

        route.setEditable(false);
        route.setLineWrap(true);
        route.setWrapStyleWord(true);
        route.setOpaque(false);
        route.setFont(UI.font(Font.PLAIN, 12));
        route.setForeground(UI.TEXT);
        route.setBorder(new EmptyBorder(12, 14, 12, 14));
        UI.RoundedPanel box = new UI.RoundedPanel(Color.WHITE, UI.BORDER, 10);
        box.setLayout(new BorderLayout());
        box.add(route);
        card.add(box, BorderLayout.SOUTH);
        return card;
    }

    private void findRoute() {
        if (start.getSelectedIndex() <= 0 || dest.getSelectedIndex() <= 0) { route.setText(PROMPT); return; }
        String s = (String) start.getSelectedItem(), d = (String) dest.getSelectedItem();
        try {
            String result = hospital.perform("route", Map.of("start", s, "destination", d));
            route.setText(result);
            status.success(result);
        } catch (Exception exception) {
            route.setText(exception.getMessage());
            status.error(exception.getMessage());
        }
    }
}
