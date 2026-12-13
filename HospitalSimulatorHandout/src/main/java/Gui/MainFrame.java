package Gui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.ArrayList;

/**
 * Main window: header, six-page tab bar (Intake + Search share one tab, as in the wireframe),
 * and a status bar at the bottom (dark green = success, dark red = error).
 */
public class MainFrame extends JFrame implements UI.StatusSink {
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final ArrayList<UI.UnderlineTab> tabs = new ArrayList<>();
    private final String[] names = {"Waiting Room", "Patient Intake", "Staff & Care", "Navigation", "History"};
    private final WaitingRoomPanel waitingRoom;
    private final StaffCarePanel staffCare;
    private final NavigationPanel navigation;
    private final HistoryPersistencePanel history;

    private final UI.Dot statusDot = new UI.Dot(UI.MUTED);
    private final JLabel statusText = UI.label("Ready.", Font.PLAIN, 12, UI.MUTED);

    public MainFrame(BrowserHospitalService hospital) {
        super("Northstar Medical \u2014 Emergency Operations");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180, 780);
        setMinimumSize(new Dimension(1000, 700));
        setLocationRelativeTo(null);
        getContentPane().setBackground(UI.BG);
        setLayout(new BorderLayout());

        JPanel top = new JPanel(new BorderLayout());
        top.add(buildHeader(), BorderLayout.NORTH);
        top.add(buildTabBar(), BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        body.setBackground(UI.BG);
        waitingRoom = new WaitingRoomPanel(this, hospital);
        body.add(waitingRoom, names[0]);
        body.add(new IntakePanel(this, hospital, this::refreshWaitingRoom), names[1]);
        staffCare = new StaffCarePanel(this, hospital, this::refreshWorkflowViews);
        body.add(staffCare, names[2]);
        navigation = new NavigationPanel(this, hospital);
        body.add(navigation, names[3]);
        history = new HistoryPersistencePanel(this, hospital, this::refreshWorkflowViews);
        body.add(history, names[4]);
        add(body, BorderLayout.CENTER);

        add(buildStatusBar(), BorderLayout.SOUTH);
        select(names[0]);
        success(hospital.getLayoutSummary());
    }

    private void refreshWaitingRoom() {
        waitingRoom.refresh();
    }

    private void refreshWorkflowViews() {
        waitingRoom.refresh();
        staffCare.refresh();
        history.refresh();
    }

    private JComponent buildHeader() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, UI.BORDER), new EmptyBorder(10, 24, 10, 24)));

        JPanel logo = new UI.RoundedPanel(UI.ACCENT, null, 9);
        logo.setLayout(new GridBagLayout());
        logo.setPreferredSize(new Dimension(30, 30));
        logo.add(UI.label("+", Font.BOLD, 20, Color.WHITE));

        JPanel names2 = new JPanel();
        names2.setOpaque(false);
        names2.setLayout(new BoxLayout(names2, BoxLayout.Y_AXIS));
        names2.add(UI.left(UI.label("Northstar Medical", Font.BOLD, 13, UI.TEXT)));
        names2.add(UI.left(UI.label("EMERGENCY OPERATIONS", Font.PLAIN, 9, UI.MUTED)));

        JPanel west = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        west.setOpaque(false);
        west.add(logo);
        west.add(names2);
        bar.add(west, BorderLayout.WEST);

        JPanel avatar = new UI.RoundedPanel(new Color(0xEEF0F4), null, 40);
        avatar.setLayout(new GridBagLayout());
        avatar.setPreferredSize(new Dimension(30, 30));
        avatar.add(UI.label("JD", Font.BOLD, 10, UI.TEXT));

        JPanel east = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        east.setOpaque(false);
        east.add(new UI.Dot(new Color(0x2FA84F)));
        east.add(UI.label("System live", Font.PLAIN, 11, UI.TEXT));
        east.add(Box.createHorizontalStrut(6));
        east.add(avatar);
        bar.add(east, BorderLayout.EAST);
        return bar;
    }

    private JComponent buildTabBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        bar.setBackground(Color.WHITE);
        bar.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, UI.BORDER), new EmptyBorder(0, 18, 0, 0)));
        for (String n : names) {
            UI.UnderlineTab t = new UI.UnderlineTab(n, n.equals("Waiting Room") ? "8" : null);
            t.addActionListener(e -> select(n));
            tabs.add(t);
            bar.add(t);
        }
        return bar;
    }

    private JComponent buildStatusBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setBackground(Color.WHITE);
        bar.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, UI.BORDER), new EmptyBorder(8, 20, 8, 20)));
        bar.add(statusDot);
        bar.add(statusText);
        return bar;
    }

    public void select(String name) {
        cards.show(body, name);
        if (names[3].equals(name)) {
            navigation.refresh();
        }
        for (int i = 0; i < names.length; i++) tabs.get(i).setActive(names[i].equals(name));
    }

    @Override public void success(String message) { setStatus(message, UI.GREEN); }
    @Override public void error(String message)   { setStatus(message, UI.RED); }

    private void setStatus(String m, Color c) {
        statusText.setText(m);
        statusText.setForeground(c);
        statusDot.setColor(c);
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
