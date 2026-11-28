package Gui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Wireframe A: Operations Dashboard / Waiting Room. */
public class WaitingRoomPanel extends JPanel {
    private final BrowserHospitalService hospital;
    private final JLabel refreshed = UI.label("", Font.PLAIN, 11, UI.TEXT);
    private final JLabel nextPatient = UI.label("", Font.BOLD, 12, UI.TEXT);
    private final JPanel lanes = new JPanel(new GridLayout(2, 2, 14, 14));

    public WaitingRoomPanel(UI.StatusSink status, BrowserHospitalService hospital) {
        this.hospital = hospital;

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        // header + last refreshed
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(UI.pageHeader("LIVE OPERATIONS", "Waiting Room", "Queue visibility across all triage lanes."), BorderLayout.WEST);
        JPanel r = new JPanel(new GridLayout(2, 1));
        r.setOpaque(false);
        JLabel rl = UI.label("Last refreshed", Font.PLAIN, 10, UI.MUTED);
        rl.setHorizontalAlignment(SwingConstants.RIGHT);
        refreshed.setHorizontalAlignment(SwingConstants.RIGHT);
        r.add(rl);
        r.add(refreshed);
        JPanel rWrap = new JPanel(new BorderLayout());
        rWrap.setOpaque(false);
        rWrap.add(r, BorderLayout.SOUTH);
        head.add(rWrap, BorderLayout.EAST);
        content.add(UI.left(head));
        content.add(Box.createVerticalStrut(18));

        // next to be served
        UI.RoundedPanel banner = new UI.RoundedPanel(new Color(0xEEF3FF), new Color(0xD3E0FF), 14);
        banner.setLayout(new BorderLayout(12, 0));
        banner.setBorder(new EmptyBorder(12, 16, 12, 16));
        banner.add(new UI.IconBox(UI.IconBox.PERSON, 34, Color.WHITE, UI.ACCENT), BorderLayout.WEST);
        JPanel bt = new JPanel();
        bt.setOpaque(false);
        bt.setLayout(new BoxLayout(bt, BoxLayout.Y_AXIS));
        bt.add(UI.left(UI.label("NEXT TO BE SERVED", Font.BOLD, 10, UI.ACCENT)));
        bt.add(UI.left(nextPatient));
        banner.add(bt, BorderLayout.CENTER);
        content.add(UI.left(banner));
        content.add(Box.createVerticalStrut(16));

        // 2x2 lane grid
        lanes.setOpaque(false);
        content.add(UI.left(lanes));
        content.add(Box.createVerticalStrut(14));

        // refresh button
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnRow.setOpaque(false);
        JButton refresh = UI.secondaryButton("Refresh queues");
        refresh.addActionListener(e -> {
            refresh();
            status.success("Waiting room refreshed.");
        });
        btnRow.add(refresh);
        content.add(UI.left(btnRow));

        refresh();
        UI.asPage(this, content);
    }

    public void refresh() {
        List<BrowserHospitalService.WaitingPatient> waiting = hospital.getWaitingPatients();
        if (waiting.isEmpty()) {
            nextPatient.setText("No patients are waiting.");
        } else {
            BrowserHospitalService.WaitingPatient first = waiting.get(0);
            nextPatient.setText(first.id() + " \u00B7 " + first.name() + " \u00B7 Lane " + first.triageLevel());
        }
        lanes.removeAll();
        String[] descriptions = {"Most urgent", "High priority", "Standard priority", "Least urgent"};
        for (int level = 1; level <= 4; level++) {
            List<String[]> rows = new ArrayList<>();
            for (BrowserHospitalService.WaitingPatient patient : waiting) {
                if (patient.triageLevel() == level) {
                    rows.add(new String[]{patient.id(), patient.name(), patient.complaint(),
                            String.format("%02d:00", patient.arrivalHour())});
                }
            }
            lanes.add(lane("Lane " + level, descriptions[level - 1], rows.toArray(new String[0][])));
        }
        stamp();
        lanes.revalidate();
        lanes.repaint();
    }

    private void stamp() {
        refreshed.setText("Today, " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
    }

    private JComponent lane(String title, String sub, String[][] data) {
        UI.RoundedPanel card = UI.card(0);
        card.setLayout(new BorderLayout());

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(new EmptyBorder(12, 14, 10, 14));
        JPanel t = new JPanel();
        t.setOpaque(false);
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.add(UI.left(UI.label(title, Font.BOLD, 13, UI.TEXT)));
        t.add(UI.left(UI.label(sub, Font.PLAIN, 10, UI.MUTED)));
        head.add(t, BorderLayout.WEST);
        JPanel pillWrap = new JPanel(new GridBagLayout());
        pillWrap.setOpaque(false);
        pillWrap.add(UI.pill(data.length + " waiting", new Color(0xF1F3F7), UI.MUTED, 10, 20));
        head.add(pillWrap, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        Object[][] rows = new Object[data.length][];
        for (int i = 0; i < data.length; i++) {
            String[] d = data[i];
            rows[i] = new Object[]{UI.badge(String.valueOf(i + 1)),
                UI.label(d[0], Font.BOLD, 11, UI.TEXT), UI.label(d[1], Font.BOLD, 12, UI.TEXT),
                d[2], d[3]};
        }
        card.add(UI.grid(new String[]{"POSITION", "PATIENT ID", "NAME", "CHIEF COMPLAINT", "ARRIVAL"},
            new double[]{0.6, 0.9, 1.3, 1.7, 0.7}, rows), BorderLayout.CENTER);
        return card;
    }
}
