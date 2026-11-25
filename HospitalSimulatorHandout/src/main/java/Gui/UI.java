package Gui;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.*;
import java.awt.geom.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Shared look-and-feel helpers so every wireframe screen matches the PDF. */
public final class UI {
    private UI() {}

    public static final Color BG          = new Color(0xF4F5F8);
    public static final Color BORDER      = new Color(0xE3E6EC);
    public static final Color ROW_LINE    = new Color(0xEEF0F4);
    public static final Color HEADER_BG   = new Color(0xF8F9FB);
    public static final Color TEXT        = new Color(0x151A2D);
    public static final Color MUTED       = new Color(0x7A8296);
    public static final Color ACCENT      = new Color(0x3358E4);
    public static final Color ACCENT_SOFT = new Color(0xEAF0FF);
    public static final Color GREEN       = new Color(0x1B6B35);
    public static final Color RED         = new Color(0xA12727);

    /** Implemented by MainFrame. Success = dark green, error = dark red. */
    public interface StatusSink {
        void success(String message);
        void error(String message);
    }

    public static Font font(int style, int size) { return new Font("Segoe UI", style, size); }

    private static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    public static String nowStamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM/dd/yyyy, hh:mm a", Locale.US));
    }

    public static JLabel label(String text, int style, int size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font(style, size));
        l.setForeground(color);
        return l;
    }

    public static <T extends JComponent> T left(T c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    // ---------- panels ----------
    public static class RoundedPanel extends JPanel {
        private final Color fill, line;
        private final int arc;
        public RoundedPanel(Color fill, Color line, int arc) {
            this.fill = fill; this.line = line; this.arc = arc;
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            if (line != null) {
                g2.setColor(line);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** White card with a thin border; pad is the inner padding. */
    public static RoundedPanel card(int pad) {
        RoundedPanel p = new RoundedPanel(Color.WHITE, BORDER, 14);
        p.setBorder(new EmptyBorder(pad + 1, pad + 1, pad + 1, pad + 1));
        return p;
    }

    public static JComponent hr() {
        JPanel p = new JPanel();
        p.setBackground(BORDER);
        p.setPreferredSize(new Dimension(1, 1));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return p;
    }

    /** Standard screen header: blue eyebrow, big title, grey subtitle. */
    public static JPanel pageHeader(String eyebrow, String title, String subtitle) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.add(left(label(eyebrow, Font.BOLD, 10, ACCENT)));
        p.add(Box.createVerticalStrut(4));
        p.add(left(label(title, Font.BOLD, 22, TEXT)));
        p.add(Box.createVerticalStrut(2));
        p.add(left(label(subtitle, Font.PLAIN, 12, MUTED)));
        return p;
    }

    /** Puts content at the top of a screen with the standard page padding. */
    public static void asPage(JPanel page, JComponent content) {
        page.setLayout(new BorderLayout());
        page.setBackground(BG);
        page.setBorder(new EmptyBorder(24, 36, 24, 36));
        page.add(content, BorderLayout.NORTH);
    }

    /** Keeps a card at a fixed width, anchored top-left. */
    public static JPanel pinTopLeft(JComponent c, int width) {
        c.setPreferredSize(new Dimension(width, c.getPreferredSize().height));
        JPanel w = new JPanel(new GridBagLayout());
        w.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.NORTHWEST;
        g.weightx = 1; g.weighty = 1;
        w.add(c, g);
        return w;
    }

    // ---------- buttons ----------
    public static class RoundedButton extends JButton {
        private final boolean primary;
        public RoundedButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setFont(font(Font.BOLD, 12));
            setBorder(new EmptyBorder(9, 18, 9, 18));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            boolean en = isEnabled();
            Color fill, line = null, fg;
            if (primary) {
                fill = en ? ACCENT : new Color(0xA8B7F0);
                fg = Color.WHITE;
            } else {
                fill = Color.WHITE;
                line = BORDER;
                fg = en ? TEXT : new Color(0xE0A3A3);
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            if (line != null) {
                g2.setColor(line);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            }
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(fg);
            g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                    (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    public static RoundedButton primaryButton(String t)   { return new RoundedButton(t, true); }
    public static RoundedButton secondaryButton(String t) { return new RoundedButton(t, false); }

    public static JButton linkButton(String html) {
        JButton b = new JButton(html);
        b.setBorder(null);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setFont(font(Font.PLAIN, 11));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Tab with an underline when active; used for the main tabs and the Intake sub-tabs. */
    public static class UnderlineTab extends JButton {
        private boolean active;
        private final String badge;
        public UnderlineTab(String text, String badge) {
            super(text);
            this.badge = badge;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        public void setActive(boolean a) { active = a; repaint(); }
        @Override public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(font(Font.BOLD, 12));
            return new Dimension(fm.stringWidth(getText()) + 36 + (badge != null ? 26 : 0), 42);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            g2.setFont(font(active ? Font.BOLD : Font.PLAIN, 12));
            FontMetrics fm = g2.getFontMetrics();
            int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
            g2.setColor(active ? ACCENT : new Color(0x4A5163));
            g2.drawString(getText(), 18, y);
            if (badge != null) {
                int bx = 18 + fm.stringWidth(getText()) + 8;
                g2.setColor(new Color(0xE6E9F0));
                g2.fillRoundRect(bx, getHeight() / 2 - 8, 18, 16, 8, 8);
                g2.setFont(font(Font.BOLD, 10));
                FontMetrics bf = g2.getFontMetrics();
                g2.setColor(new Color(0x4A5163));
                g2.drawString(badge, bx + (18 - bf.stringWidth(badge)) / 2,
                        getHeight() / 2 + (bf.getAscent() - bf.getDescent()) / 2);
            }
            if (active) {
                g2.setColor(ACCENT);
                g2.fillRect(8, getHeight() - 2, getWidth() - 16, 2);
            }
            g2.dispose();
        }
    }

    // ---------- inputs ----------
    public static class RoundedBorder extends AbstractBorder {
        private final Color color; private final int arc;
        public RoundedBorder(Color c, int arc) { this.color = c; this.arc = arc; }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            g2.setColor(color);
            g2.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
            g2.dispose();
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(1, 1, 1, 1); }
    }

    private static Border inputBorder() {
        return new CompoundBorder(new RoundedBorder(BORDER, 8), new EmptyBorder(9, 10, 9, 10));
    }

    public static class HintField extends JTextField {
        private final String hint;
        public HintField(String text, String hint) { super(text); this.hint = hint; }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && hint != null) {
                Graphics2D g2 = (Graphics2D) g.create();
                aa(g2);
                g2.setColor(new Color(0xA3A9B8));
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(hint, getInsets().left, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        }
    }

    public static HintField field(String text, String hint) {
        HintField f = new HintField(text, hint);
        f.setFont(font(Font.PLAIN, 12));
        f.setForeground(TEXT);
        f.setBorder(inputBorder());
        return f;
    }

    public static <T> JComboBox<T> combo(T[] items) {
        JComboBox<T> c = new JComboBox<>(items);
        c.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton b = new JButton("\u25BE");
                b.setBorder(new EmptyBorder(0, 6, 0, 6));
                b.setContentAreaFilled(false);
                b.setFocusPainted(false);
                b.setForeground(MUTED);
                return b;
            }
        });
        c.setFont(font(Font.PLAIN, 12));
        c.setBackground(Color.WHITE);
        c.setForeground(TEXT);
        c.setBorder(new CompoundBorder(new RoundedBorder(BORDER, 8), new EmptyBorder(6, 6, 6, 2)));
        return c;
    }

    public static class CalendarIcon extends JComponent {
        public CalendarIcon() { setPreferredSize(new Dimension(16, 16)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            g2.setColor(TEXT);
            g2.setStroke(new BasicStroke(1.3f));
            int y = (getHeight() - 12) / 2;
            g2.drawRoundRect(1, y, 12, 12, 3, 3);
            g2.drawLine(1, y + 4, 13, y + 4);
            g2.dispose();
        }
    }

    public static class DateField extends JPanel {
        private final JTextField tf = new JTextField();
        public DateField(String text) {
            super(new BorderLayout());
            setBackground(Color.WHITE);
            setBorder(inputBorder());
            tf.setText(text);
            tf.setBorder(null);
            tf.setOpaque(false);
            tf.setFont(font(Font.PLAIN, 12));
            tf.setForeground(TEXT);
            add(tf, BorderLayout.CENTER);
            add(new CalendarIcon(), BorderLayout.EAST);
        }
        public String getText() { return tf.getText(); }
        public void setText(String t) { tf.setText(t); }
    }

    /** Small bold label above an input. */
    public static JPanel labeled(String text, JComponent input) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        p.add(label(text, Font.BOLD, 11, TEXT), BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }

    // ---------- small widgets ----------
    public static JComponent pill(String text, Color bg, Color fg, int size, int arc) {
        RoundedPanel p = new RoundedPanel(bg, null, arc);
        p.setLayout(new BorderLayout());
        JLabel l = label(text, Font.BOLD, size, fg);
        l.setBorder(new EmptyBorder(3, 9, 3, 9));
        p.add(l);
        return p;
    }

    public static JComponent badge(String text) { return pill(text, ACCENT_SOFT, ACCENT, 11, 8); }

    public static class Dot extends JComponent {
        private Color color;
        public Dot(Color c) { color = c; setPreferredSize(new Dimension(10, 10)); }
        public void setColor(Color c) { color = c; repaint(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            g2.setColor(color);
            g2.fillOval((getWidth() - 7) / 2, (getHeight() - 7) / 2, 7, 7);
            g2.dispose();
        }
    }

    private static class Bar extends JComponent {
        private final double frac;
        Bar(double f) { frac = f; setPreferredSize(new Dimension(72, 16)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            int y = getHeight() / 2 - 3;
            g2.setColor(new Color(0xE6E9F0));
            g2.fillRoundRect(0, y, 72, 6, 6, 6);
            if (frac > 0) {
                g2.setColor(ACCENT);
                g2.fillRoundRect(0, y, (int) Math.max(8, 72 * frac), 6, 6, 6);
            }
            g2.dispose();
        }
    }

    public static JComponent workload(int v) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        p.add(new Bar(Math.min(1.0, v / 3.0)));
        p.add(label(String.valueOf(v), Font.BOLD, 12, TEXT));
        return p;
    }

    public static class IconBox extends JComponent {
        public static final int PERSON = 0, CLIPBOARD = 1, ROUTE = 2;
        private final int kind, size;
        private final Color bg, fg;
        public IconBox(int kind, int size, Color bg, Color fg) {
            this.kind = kind; this.size = size; this.bg = bg; this.fg = fg;
            Dimension d = new Dimension(size, size);
            setPreferredSize(d); setMinimumSize(d); setMaximumSize(d);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            if (bg != null) {
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, size - 1, size - 1, size / 3, size / 3);
            }
            g2.translate(size / 2.0, size / 2.0);
            double k = size * 0.5 / 24.0;
            g2.scale(k, k);
            g2.setColor(fg);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (kind) {
                case PERSON:
                    g2.draw(new Ellipse2D.Double(-4, -10, 8, 8));
                    g2.draw(new Arc2D.Double(-8, 1, 16, 16, 0, 180, Arc2D.OPEN));
                    break;
                case CLIPBOARD:
                    g2.draw(new RoundRectangle2D.Double(-7, -8, 14, 18, 3, 3));
                    g2.draw(new RoundRectangle2D.Double(-3, -10, 6, 4, 2, 2));
                    g2.draw(new Line2D.Double(-3, -1, 3, -1));
                    g2.draw(new Line2D.Double(-3, 3, 3, 3));
                    break;
                default:
                    g2.draw(new Ellipse2D.Double(-10, 4, 5, 5));
                    g2.draw(new Ellipse2D.Double(5, -9, 5, 5));
                    g2.draw(new CubicCurve2D.Double(-7.5, 4, -7.5, -3, 7.5, 3, 7.5, -4));
            }
            g2.dispose();
        }
    }

    // ---------- table-like grid ----------
    /** Header row plus data rows. A cell can be a String or any Component. */
    public static JPanel grid(String[] headers, double[] weights, Object[][] rows) {
        JPanel g = new JPanel(new GridBagLayout());
        g.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        for (int i = 0; i < headers.length; i++) {
            c.gridx = i; c.gridy = 0; c.weightx = weights[i];
            g.add(cell(label(headers[i], Font.BOLD, 10, MUTED), true), c);
        }
        for (int r = 0; r < rows.length; r++) {
            for (int i = 0; i < headers.length; i++) {
                Object o = rows[r][i];
                Component comp = (o instanceof Component) ? (Component) o
                        : label(String.valueOf(o), Font.PLAIN, 12, TEXT);
                c.gridx = i; c.gridy = r + 1; c.weightx = weights[i];
                g.add(cell(comp, false), c);
            }
        }
        return g;
    }

    private static JPanel cell(Component inner, boolean header) {
        JPanel w = new JPanel(new GridBagLayout());
        w.setBackground(header ? HEADER_BG : Color.WHITE);
        int v = header ? 7 : 9;
        w.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, header ? BORDER : ROW_LINE),
                new EmptyBorder(v, 12, v, 6)));
        GridBagConstraints gc = new GridBagConstraints();
        gc.anchor = GridBagConstraints.WEST;
        gc.weightx = 1;
        w.add(inner, gc);
        return w;
    }
}
