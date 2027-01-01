package clinicqueuesystem.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.AbstractBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

/** The sage-green design system: colours, fonts and the shared components every screen is built from. */
final class UiKit {

    // ------------------------------------------------------------------ colours (agreed palette)
    static final Color SIDEBAR = new Color(0x243D36);
    static final Color SIDEBAR_HOVER = new Color(0x2F4D44);
    static final Color PRIMARY = new Color(0x477567);
    static final Color PRIMARY_HOVER = new Color(0x3B6356);
    static final Color ACTIVE = new Color(0x527F71);
    static final Color BG = new Color(0xF3F6F4);
    static final Color CARD = Color.WHITE;
    static final Color BORDER = new Color(0xDDE5E1);
    static final Color TEXT = new Color(0x1B302A);
    static final Color TEXT2 = new Color(0x62736C);
    static final Color ICON_BG = new Color(0xE4EFE9);
    static final Color SUBTLE = new Color(0xF7FAF8);
    static final Color SUCCESS = new Color(0x15803D);
    static final Color SUCCESS_BG = new Color(0xDCFCE7);
    static final Color URGENT = new Color(0xB91C1C);
    static final Color URGENT_BG = new Color(0xFEE2E2);
    static final Color URGENT_ROW = new Color(0xFEF6F6);
    static final Color REGULAR = new Color(0x1D4ED8);
    static final Color REGULAR_BG = new Color(0xDBEAFE);
    static final Color CONSULT = new Color(0x0F766E);
    static final Color CONSULT_BG = new Color(0xD7EFEA);
    static final Color CONSULT_ROW = new Color(0xF0F8F6);
    static final Color WARNING = new Color(0xB45309);
    static final Color WARNING_BG = new Color(0xFEF3C7);
    static final Color DISABLED_BG = new Color(0xEEF2F0);
    static final Color SIDEBAR_TEXT = new Color(0xD3DED9);
    static final Color SIDEBAR_MUTED = new Color(0xA9BDB5);

    // ------------------------------------------------------------------ fonts
    static final String FAMILY = "Segoe UI";
    static final Font BASE = new Font(FAMILY, Font.PLAIN, 14);
    static final Font SMALL = new Font(FAMILY, Font.PLAIN, 12);
    static final Font MEDIUM = new Font(FAMILY, Font.BOLD, 14);      // Segoe UI Semibold is used where installed
    static final Font LABEL = semibold(13);
    static final Font CAPTION = semibold(11);
    static final Font H1 = semibold(24);
    static final Font H2 = semibold(16);
    static final Font STAT = semibold(24);
    static final Font NAME = semibold(18);
    static final Font MONO = new Font("Consolas", Font.PLAIN, 13);

    private UiKit() { }

    static Font semibold(float size) {
        Font f = new Font("Segoe UI Semibold", Font.PLAIN, Math.round(size));
        return f.getFamily().equals("Segoe UI Semibold") ? f : new Font(FAMILY, Font.BOLD, Math.round(size));
    }

    static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    // ------------------------------------------------------------------ labels
    static JLabel text(String s, Font f, Color c) {
        JLabel l = new JLabel(s);
        l.setFont(f);
        l.setForeground(c);
        return l;
    }

    static JLabel caption(String s) { return text(s.toUpperCase(), CAPTION, TEXT2); }

    // ------------------------------------------------------------------ rounded card
    static class Card extends JPanel {
        private final Color fill, line;
        private Color accent;
        private final int radius;
        Card(LayoutManager lm) { this(lm, CARD, BORDER, null, 14); }
        Card(LayoutManager lm, Color fill, Color line, Color accent, int radius) {
            super(lm);
            this.fill = fill; this.line = line; this.accent = accent; this.radius = radius;
            setOpaque(false);
        }
        void setAccent(Color c) { accent = c; repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            int w = getWidth() - 1, h = getHeight() - 1;
            g.setColor(new Color(27, 48, 42, 10));
            g.fillRoundRect(0, 1, w, h, radius * 2, radius * 2);       // soft shadow
            g.setColor(fill);
            g.fillRoundRect(0, 0, w, h - 1, radius * 2, radius * 2);
            if (accent != null) {                                     // coloured top edge
                g.setClip(0, 0, w + 1, 3);
                g.setColor(accent);
                g.fillRoundRect(0, 0, w, h - 1, radius * 2, radius * 2);
                g.setClip(null);
            }
            if (line != null) {
                g.setColor(line);
                g.drawRoundRect(0, 0, w, h - 1, radius * 2, radius * 2);
            }
            g.dispose();
        }
    }

    static Card card(LayoutManager lm, int pad) {
        Card c = new Card(lm);
        c.setBorder(BorderFactory.createEmptyBorder(pad, pad + 4, pad, pad + 4));
        return c;
    }

    static Card accentCard(LayoutManager lm, Color accent) {
        Card c = new Card(lm, CARD, BORDER, accent, 14);
        c.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        return c;
    }

    // ------------------------------------------------------------------ buttons
    enum Style { PRIMARY, SECONDARY, DANGER, DANGER_SOLID }

    static class Btn extends JButton {
        private final Style style;
        private boolean hover;
        private final boolean small;
        Btn(String text, Icons.Name icon, Style style, boolean small) {
            super(text);
            this.style = style;
            this.small = small;
            setFont(small ? semibold(13) : semibold(14));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setIconTextGap(8);
            if (icon != null) setIcon(Icons.of(icon, small ? 15 : 18));
            setBorder(BorderFactory.createEmptyBorder(0, small ? 10 : 16, 0, small ? 10 : 16));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            });
            updateColors();
        }
        private void updateColors() {
            if (!isEnabled()) { setForeground(TEXT2); return; }
            setForeground(style == Style.PRIMARY || style == Style.DANGER_SOLID ? Color.WHITE : style == Style.DANGER ? URGENT : TEXT);
        }
        @Override public void setEnabled(boolean b) {
            super.setEnabled(b);
            setCursor(Cursor.getPredefinedCursor(b ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            updateColors();
        }
        @Override public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width, small ? 32 : 40);
        }
        @Override public Dimension getMaximumSize() { return getPreferredSize(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            int r = small ? 16 : 20, w = getWidth() - 1, h = getHeight() - 1;
            Color fill, line = null;
            if (!isEnabled()) fill = DISABLED_BG;
            else if (style == Style.PRIMARY) fill = hover ? PRIMARY_HOVER : PRIMARY;
            else if (style == Style.DANGER_SOLID) fill = hover ? new Color(0x991B1B) : URGENT;
            else if (style == Style.DANGER) { fill = hover ? new Color(0xFEF2F2) : Color.WHITE; line = new Color(0xF5C2C2); }
            else { fill = hover ? BG : Color.WHITE; line = BORDER; }
            g.setColor(fill);
            g.fillRoundRect(0, 0, w, h, r, r);
            if (line != null) { g.setColor(line); g.drawRoundRect(0, 0, w, h, r, r); }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    static Btn primary(String t, Icons.Name i)   { return new Btn(t, i, Style.PRIMARY, false); }
    static Btn secondary(String t, Icons.Name i) { return new Btn(t, i, Style.SECONDARY, false); }
    static Btn danger(String t, Icons.Name i)    { return new Btn(t, i, Style.DANGER, false); }

    // ------------------------------------------------------------------ input fields
    /** Rounded border for inputs; turns red when the field holds an error. */
    static class FieldBorder extends AbstractBorder {
        boolean error;
        @Override public void paintBorder(Component c, Graphics g0, int x, int y, int w, int h) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            g.setColor(error ? URGENT : c.hasFocus() || hasFocusedChild(c) ? ACTIVE : BORDER);
            g.setStroke(new BasicStroke(error || c.hasFocus() || hasFocusedChild(c) ? 1.6f : 1f));
            g.drawRoundRect(x, y, w - 1, h - 1, 20, 20);
            g.dispose();
        }
        private boolean hasFocusedChild(Component c) {
            if (!(c instanceof java.awt.Container)) return false;
            for (Component k : ((java.awt.Container) c).getComponents()) if (k.hasFocus()) return true;
            return false;
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(1, 1, 1, 1); }
    }

    /** A text field with an optional fixed prefix (P, A) and an optional trailing icon. */
    static class InputBox extends JPanel {
        final JTextField field = new JTextField();
        final FieldBorder border = new FieldBorder();
        final JLabel trailing = new JLabel();
        InputBox(String prefix, Icons.Name icon, int width) {
            super(new BorderLayout(4, 0));
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(border, BorderFactory.createEmptyBorder(0, 11, 0, 10)));
            field.setFont(BASE);
            field.setForeground(TEXT);
            field.setBorder(BorderFactory.createEmptyBorder());
            field.setOpaque(false);
            if (prefix != null) add(text(prefix, semibold(14), TEXT2), BorderLayout.WEST);
            add(field, BorderLayout.CENTER);
            if (icon != null) { trailing.setIcon(Icons.of(icon, 18, PRIMARY)); add(trailing, BorderLayout.EAST); }
            field.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override public void focusGained(java.awt.event.FocusEvent e) { repaint(); }
                @Override public void focusLost(java.awt.event.FocusEvent e) { repaint(); }
            });
            Dimension d = new Dimension(width, 40);
            setPreferredSize(d); setMaximumSize(d); setMinimumSize(d);
        }
        String value()          { return field.getText(); }
        void setValue(String v) { field.setText(v); }
        void setError(boolean e) { border.error = e; repaint(); }
    }

    static <T> JComboBox<T> combo(T[] items, int width) {
        JComboBox<T> c = new JComboBox<>(items);
        c.setFont(BASE);
        c.setForeground(TEXT);
        c.setBackground(Color.WHITE);
        c.setOpaque(false);
        c.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton b = new JButton(Icons.of(Icons.Name.ARROW, 16, TEXT2)) {
                    @Override protected void paintComponent(Graphics g0) {
                        Graphics2D g = (Graphics2D) g0.create();
                        g.rotate(Math.PI / 2, getWidth() / 2.0, getHeight() / 2.0);   // arrow pointing down
                        getIcon().paintIcon(this, g, (getWidth() - 16) / 2, (getHeight() - 16) / 2);
                        g.dispose();
                    }
                };
                b.setBorder(BorderFactory.createEmptyBorder());
                b.setContentAreaFilled(false);
                b.setFocusPainted(false);
                b.setOpaque(false);
                b.setPreferredSize(new Dimension(28, 28));
                return b;
            }
            @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) { }
        });
        c.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(javax.swing.JList<?> l, Object v, int i, boolean s, boolean f) {
                JLabel x = (JLabel) super.getListCellRendererComponent(l, v, i, s, false);
                x.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
                x.setFont(BASE);
                x.setBackground(s && i >= 0 ? ICON_BG : Color.WHITE);
                x.setForeground(TEXT);
                if (i < 0) x.setOpaque(false);
                return x;
            }
        });
        c.setBorder(BorderFactory.createCompoundBorder(new FieldBorder(), BorderFactory.createEmptyBorder(0, 6, 0, 4)));
        Dimension d = new Dimension(width, 40);
        c.setPreferredSize(d); c.setMaximumSize(d);
        return c;
    }

    /** Label above a control, with an optional message line under it (hint or error). */
    static JPanel fieldGroup(String label, JComponent control, JLabel message) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = text(label, LABEL, TEXT);
        l.setLabelFor(control instanceof InputBox ? ((InputBox) control).field : control);
        l.setAlignmentX(0);
        control.setAlignmentX(0);
        p.add(l);
        p.add(Box.createVerticalStrut(6));
        p.add(control);
        p.add(Box.createVerticalStrut(5));
        JLabel m = message != null ? message : new JLabel(" ");
        m.setFont(SMALL);
        m.setAlignmentX(0);
        m.putClientProperty("wrapFor", control);        // long messages wrap within the field's width
        p.add(m);
        return p;
    }

    /**
     * Shows a message under a field (red for an error, green for a hint). The whole text is shown: it wraps onto
     * more lines within the field's width, and the form grows to make room, so it never covers other fields or buttons.
     */
    static void hint(JLabel l, String s, boolean ok) {
        l.setForeground(ok ? SUCCESS : URGENT);
        l.setIcon(s == null ? null : Icons.of(ok ? Icons.Name.CHECK : Icons.Name.ALERT_CIRCLE, 14, ok ? SUCCESS : URGENT, ok ? 2.4f : 2f));
        l.setVerticalAlignment(SwingConstants.TOP);
        l.setVerticalTextPosition(SwingConstants.TOP);
        l.setToolTipText(null);
        l.setPreferredSize(null);
        if (s == null) l.setText(" ");
        else {
            int w = wrapWidth(l);
            l.setText("<html>" + escape(s) + "</html>");
            Object view = l.getClientProperty(javax.swing.plaf.basic.BasicHTML.propertyKey);
            if (view instanceof javax.swing.text.View) {            // lay the text out at the field's width
                javax.swing.text.View v = (javax.swing.text.View) view;
                v.setSize(w, 0);
                int textW = (int) Math.ceil(Math.min(w, v.getPreferredSpan(javax.swing.text.View.X_AXIS)));
                v.setSize(textW, 0);
                int textH = (int) Math.ceil(v.getPreferredSpan(javax.swing.text.View.Y_AXIS));
                int iconW = l.getIcon() == null ? 0 : l.getIcon().getIconWidth() + l.getIconTextGap();
                l.setPreferredSize(new Dimension(textW + iconW + 2, Math.max(16, textH + 2)));
            }
        }
        l.revalidate();
        Container top = l.getTopLevelAncestor();
        if (top instanceof java.awt.Dialog) ((java.awt.Dialog) top).pack();   // a dialog grows with its message
        else if (top != null) top.repaint();
    }

    /** Width for a wrapped message: the field's width (or the parent's), less the icon. */
    private static int wrapWidth(JLabel l) {
        Object c = l.getClientProperty("wrapFor");
        int w;
        if (c instanceof JComponent) {
            JComponent ctl = (JComponent) c;
            w = Math.max(ctl.getWidth(), ctl.getPreferredSize().width);
        } else {
            w = l.getParent() != null && l.getParent().getWidth() > 0 ? l.getParent().getWidth() : 320;
        }
        return Math.max(110, w - 22);
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // ------------------------------------------------------------------ pills, avatars
    static final class Pill {
        final String text; final Color fg, bg;
        Pill(String text, Color fg, Color bg) { this.text = text; this.fg = fg; this.bg = bg; }
        @Override public String toString() { return text; }
    }

    static Pill priority(boolean urgent) {
        return urgent ? new Pill("Urgent", URGENT, URGENT_BG) : new Pill("Regular", REGULAR, REGULAR_BG);
    }

    static class PillLabel extends JLabel {
        Color bg;
        PillLabel() { setFont(semibold(12)); setHorizontalAlignment(CENTER); setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10)); }
        PillLabel(Pill p) { this(); set(p); }
        void set(Pill p) {
            boolean tick = p.text.startsWith("\u2713 ");      // draw the tick as an icon: some fonts lack the character
            setText(tick ? p.text.substring(2) : p.text);
            setIcon(tick ? Icons.of(Icons.Name.CHECK, 12, p.fg, 2.6f) : null);
            setIconTextGap(4);
            setForeground(p.fg);
            bg = p.bg;
            repaint();
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            g.setColor(bg);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g.dispose();
            super.paintComponent(g0);
        }
        @Override public Dimension getMaximumSize() { return getPreferredSize(); }
    }

    /** Circle with the patient's initials, coloured by state. */
    static class Avatar extends JComponent {
        String initials = ""; Color fg = REGULAR, bg = REGULAR_BG;
        final int size;
        Avatar(int size) { this.size = size; setPreferredSize(new Dimension(size, size)); setMinimumSize(getPreferredSize()); setMaximumSize(getPreferredSize()); }
        void set(String name, Color fg, Color bg) {
            StringBuilder s = new StringBuilder();
            for (String part : name.trim().split("\\s+")) if (!part.isEmpty() && s.length() < 2) s.append(Character.toUpperCase(part.charAt(0)));
            initials = s.toString(); this.fg = fg; this.bg = bg; repaint();
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            g.setColor(bg);
            g.fillOval(0, 0, size, size);
            g.setColor(fg);
            g.setFont(semibold(size * 0.33f));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(initials, (size - fm.stringWidth(initials)) / 2, (size - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    /** Small grey tile with a caption and a value (used on the patient cards). */
    static Card infoTile(String caption, JComponent value) {
        Card c = new Card(null, BG, null, null, 10);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel cap = text(caption, SMALL, TEXT2);      // height follows the fonts, so values are never cut
        cap.setAlignmentX(0);
        value.setAlignmentX(0);
        c.add(cap);
        c.add(Box.createVerticalStrut(4));
        c.add(value);
        return c;
    }

    // ------------------------------------------------------------------ page layout
    /** Page frame: title row at the top, content below on the light background. */
    static JPanel page(String title, JComponent right, JComponent content) {
        JPanel p = new JPanel(new BorderLayout(0, 18));
        p.setBackground(BG);
        p.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        head.add(text(title, H1, TEXT), BorderLayout.WEST);
        if (right != null) head.add(right, BorderLayout.EAST);
        p.add(head, BorderLayout.NORTH);
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    static JPanel flow(int gap, Component... items) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, gap, 0));
        p.setOpaque(false);
        for (Component c : items) p.add(c);
        return p;
    }

    static JPanel leftFlow(int gap, Component... items) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, gap, 0));
        p.setOpaque(false);
        for (Component c : items) p.add(c);
        return p;
    }

    /** Vertical stack of full-width sections; the last one can grow. */
    /**
     * Fixed parts (forms, cards) always get their full height; the last part (usually a table) takes what is left
     * and scrolls. Without this, a long table makes GridBagLayout shrink everything to its minimum size.
     */
    private static JComponent fitted(Component item, boolean fills) {
        JPanel w = new JPanel(new BorderLayout()) {
            @Override public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return fills ? new Dimension(d.width, Math.min(d.height, 160)) : d;
            }
            @Override public Dimension getMinimumSize() {
                return fills ? new Dimension(0, 120) : getPreferredSize();
            }
        };
        w.setOpaque(false);
        w.add(item);
        return w;
    }

    static JPanel stack(int gap, Component... items) {
        JPanel p = new JPanel(new java.awt.GridBagLayout());
        p.setOpaque(false);
        java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
        c.gridx = 0; c.fill = java.awt.GridBagConstraints.BOTH; c.weightx = 1;
        for (int i = 0; i < items.length; i++) {
            c.gridy = i;
            c.weighty = i == items.length - 1 ? 1 : 0;
            c.insets = new Insets(i == 0 ? 0 : gap, 0, 0, 0);
            p.add(fitted(items[i], i == items.length - 1), c);
        }
        return p;
    }

    /** Small rounded chip with a bold number, e.g. "4 waiting". */
    static JLabel chip(Color fg, Color bg, Color line) {
        JLabel l = new JLabel() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                smooth(g);
                g.setColor(bg);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 26, 26);
                if (line != null) { g.setColor(line); g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 26, 26); }
                g.dispose();
                super.paintComponent(g0);
            }
        };
        l.setFont(BASE);
        l.setForeground(fg);
        l.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        return l;
    }

    // ------------------------------------------------------------------ empty state
    static JPanel emptyState(Icons.Name icon, String title, String sub) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(32, 20, 32, 20));
        JLabel circle = new JLabel(Icons.of(icon, 24, PRIMARY)) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                smooth(g);
                g.setColor(ICON_BG);
                g.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g.dispose();
                super.paintComponent(g0);
            }
        };
        circle.setHorizontalAlignment(CENTER_X);
        Dimension d = new Dimension(52, 52);
        circle.setPreferredSize(d); circle.setMaximumSize(d);
        JLabel t = text(title, semibold(15), TEXT);
        JLabel s = text(sub, LABEL.deriveFont(Font.PLAIN), TEXT2);
        for (JComponent c : new JComponent[]{circle, t, s}) c.setAlignmentX(0.5f);
        p.add(circle); p.add(Box.createVerticalStrut(10)); p.add(t); p.add(Box.createVerticalStrut(4)); p.add(s);
        p.putClientProperty("title", t);
        p.putClientProperty("sub", s);
        return p;
    }
    private static final int CENTER_X = SwingConstants.CENTER;

    // ------------------------------------------------------------------ tables
    static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    /** One button drawn inside a table cell. key identifies the action for the click handler. */
    static final class ActionBtn {
        final String key, label, tooltip; final Icons.Name icon; final Style style; final boolean enabled;
        ActionBtn(String key, String label, Icons.Name icon, Style style, boolean enabled, String tooltip) {
            this.key = key; this.label = label; this.icon = icon; this.style = style; this.enabled = enabled; this.tooltip = tooltip;
        }
    }

    static final class Actions {
        final List<ActionBtn> buttons = new ArrayList<>();
        Actions add(ActionBtn b) { buttons.add(b); return this; }
        @Override public String toString() { return ""; }
    }

    /** Bold text in a table cell. */
    static final class Strong {
        final String text;
        Strong(String t) { text = t; }
        @Override public String toString() { return text; }
    }

    /** Secondary (grey) text in a table cell. */
    static final class Muted {
        final String text; final Color color;
        Muted(String t) { this(t, TEXT2); }
        Muted(String t, Color c) { text = t; color = c; }
        @Override public String toString() { return text; }
    }

    /** Table with the agreed look: tall rows, light dividers, caps header, coloured rows and in-cell buttons. */
    static class StyledTable extends JTable {
        IntFunction<Color> rowTint = r -> null;
        BiConsumer<Integer, String> onAction = (r, k) -> { };
        private final Renderer renderer = new Renderer();

        StyledTable(DefaultTableModel m) {
            super(m);
            setFont(BASE);
            setForeground(TEXT);
            setRowHeight(46);
            setShowVerticalLines(false);
            setShowHorizontalLines(false);
            setIntercellSpacing(new Dimension(0, 0));
            setFillsViewportHeight(true);
            setBackground(Color.WHITE);
            setSelectionBackground(new Color(0xE9F2ED));
            setSelectionForeground(TEXT);
            setFocusable(false);
            setDefaultRenderer(Object.class, renderer);
            for (Class<?> k : new Class<?>[]{Integer.class, Long.class, String.class}) setDefaultRenderer(k, renderer);
            JTableHeader h = getTableHeader();
            h.setReorderingAllowed(false);
            h.setDefaultRenderer(new HeaderRenderer());
            h.setPreferredSize(new Dimension(0, 38));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    ActionBtn b = buttonAt(e.getPoint());
                    if (b != null && b.enabled) onAction.accept(convertRowIndexToModel(rowAtPoint(e.getPoint())), b.key);
                }
            });
            addMouseMotionListener(new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    ActionBtn b = buttonAt(e.getPoint());
                    setCursor(Cursor.getPredefinedCursor(b != null && b.enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                }
            });
            setToolTipText("");
        }

        /** Finds the in-cell button under the mouse by laying out the cell's renderer at the cell's bounds. */
        private ActionBtn buttonAt(Point p) {
            int row = rowAtPoint(p), col = columnAtPoint(p);
            if (row < 0 || col < 0) return null;
            Object v = getValueAt(row, col);
            if (!(v instanceof Actions)) return null;
            Rectangle cell = getCellRect(row, col, false);
            Component c = prepareRenderer(getCellRenderer(row, col), row, col);
            c.setBounds(cell);
            c.doLayout();
            if (c instanceof java.awt.Container) {
                for (Component k : ((java.awt.Container) c).getComponents()) {
                    if (k.getBounds().contains(p.x - cell.x, p.y - cell.y) && k instanceof JComponent) {
                        Object b = ((JComponent) k).getClientProperty("action");
                        if (b instanceof ActionBtn) return (ActionBtn) b;
                    }
                }
            }
            return null;
        }

        @Override public String getToolTipText(MouseEvent e) {
            ActionBtn b = buttonAt(e.getPoint());
            return b == null ? null : b.tooltip;
        }

        Color background(int viewRow, boolean selected) {
            if (selected) return getSelectionBackground();
            Color c = rowTint.apply(convertRowIndexToModel(viewRow));
            return c != null ? c : Color.WHITE;
        }

        private class Renderer implements TableCellRenderer {
            private final DefaultTableCellRenderer plain = new DefaultTableCellRenderer();
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int row, int col) {
                Color bg = background(row, sel);
                boolean first = col == 0, last = col == t.getColumnCount() - 1;
                javax.swing.border.Border pad = BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                        BorderFactory.createEmptyBorder(0, first ? 20 : 12, 0, last ? 20 : 12));
                if (v instanceof Pill || v instanceof Actions) {
                    JPanel p = new JPanel(new FlowLayout(v instanceof Actions ? FlowLayout.RIGHT : FlowLayout.LEFT, 8, v instanceof Actions ? 6 : 11));
                    p.setBackground(bg);
                    p.setBorder(pad);
                    if (v instanceof Pill) p.add(new PillLabel((Pill) v));
                    else for (ActionBtn b : ((Actions) v).buttons) {
                        Btn btn = new Btn(b.label, b.enabled ? b.icon : Icons.Name.LOCK, b.style, true);
                        btn.setEnabled(b.enabled);
                        btn.putClientProperty("action", b);
                        p.add(btn);
                    }
                    return p;
                }
                JLabel l = (JLabel) plain.getTableCellRendererComponent(t, v, false, false, row, col);
                l.setBackground(bg);
                l.setOpaque(true);
                l.setBorder(pad);
                l.setHorizontalAlignment(SwingConstants.LEFT);
                l.setIcon(null);
                if (v instanceof Strong) { l.setFont(semibold(14)); l.setForeground(TEXT); }
                else if (v instanceof Muted) { l.setFont(BASE); l.setForeground(((Muted) v).color); }
                else { l.setFont(BASE); l.setForeground(TEXT); }
                return l;
            }
        }

        private static class HeaderRenderer extends DefaultTableCellRenderer {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, String.valueOf(v).toUpperCase(), false, false, r, c);
                l.setFont(CAPTION);
                l.setForeground(TEXT2);
                l.setBackground(SUBTLE);
                l.setOpaque(true);
                boolean last = c == t.getColumnCount() - 1;
                l.setHorizontalAlignment("Actions".equals(v) ? RIGHT : LEFT);
                l.setBorder(BorderFactory.createEmptyBorder(0, c == 0 ? 20 : 12, 0, last ? 20 : 12));
                return l;
            }
        }
    }

    /** Card holding a table: title row with optional tools on the right, then the table, then an optional empty state. */
    static Card tableCard(JComponent title, JComponent tools, StyledTable table, JComponent empty) {
        Card c = new Card(new BorderLayout());
        c.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        head.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        head.add(title, BorderLayout.WEST);
        if (tools != null) head.add(tools, BorderLayout.EAST);
        head.setPreferredSize(new Dimension(0, 64));
        c.add(head, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(table);
        styleScroll(sp);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Color.WHITE);
        sp.setOpaque(false);
        sp.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) { syncHeader(sp, table); }
        });
        if (empty != null) {
            FillPanel fill = new FillPanel();
            fill.add(empty);
            empty.putClientProperty("sp", sp);
            empty.putClientProperty("table", table);
            empty.putClientProperty("fill", fill);
        }
        c.add(sp, BorderLayout.CENTER);
        return c;
    }

    /** White panel that fills the visible table area and centres its content (empty states). */
    static final class FillPanel extends JPanel implements javax.swing.Scrollable {
        FillPanel() { super(new java.awt.GridBagLayout()); setBackground(Color.WHITE); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 64; }
        @Override public boolean getScrollableTracksViewportWidth()  { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return true; }
    }

    /** While the empty state shows, the table is not in the viewport: size its columns to the viewport so the header fits. */
    static void syncHeader(JScrollPane sp, StyledTable t) {
        if (sp.getViewport().getView() == t) return;
        int w = sp.getViewport().getWidth();
        if (w <= 0) return;
        t.setSize(w, t.getHeight());
        t.doLayout();
        t.getTableHeader().setPreferredSize(new Dimension(w, t.getTableHeader().getPreferredSize().height));
        t.getTableHeader().revalidate();
        t.getTableHeader().repaint();
    }

    /** Shows the empty state inside the table area (the column header stays), or the table again. */
    static void showEmpty(JComponent empty, boolean show) {
        JScrollPane sp = (JScrollPane) empty.getClientProperty("sp");
        StyledTable t = (StyledTable) empty.getClientProperty("table");
        if (sp == null) { empty.setVisible(show); return; }
        java.awt.Component want = show ? (java.awt.Component) empty.getClientProperty("fill") : t;
        if (sp.getViewport().getView() != want) {
            sp.setViewportView(want);
            if (!show) t.getTableHeader().setPreferredSize(null);
            sp.setColumnHeaderView(t.getTableHeader());
            sp.revalidate();
            sp.repaint();
            if (show) javax.swing.SwingUtilities.invokeLater(() -> syncHeader(sp, t));
        }
    }

    /** Changes the text of an empty state to match the situation. */
    static void setEmptyText(JComponent empty, String title, String sub) {
        ((JLabel) empty.getClientProperty("title")).setText(title);
        ((JLabel) empty.getClientProperty("sub")).setText(sub);
    }

    // ------------------------------------------------------------------ status pills
    static final Color ORANGE = new Color(0xC2410C);
    static final Color ORANGE_BG = new Color(0xFFEDD5);
    static final Color COMPLETED_ROW = new Color(0xF0FDF4);
    static final Color LEFT_ROW = new Color(0xFFF7ED);

    static Pill visitPill(clinicqueuesystem.service.VisitStatus s) {
        if (s == null) return new Pill("Not in queue", TEXT2, DISABLED_BG);
        switch (s) {
            case WAITING:         return new Pill("Waiting", WARNING, WARNING_BG);
            case IN_CONSULTATION: return new Pill("In consultation", CONSULT, CONSULT_BG);
            case COMPLETED:       return new Pill("\u2713 Completed", SUCCESS, SUCCESS_BG);
            default:              return new Pill("Left", ORANGE, ORANGE_BG);
        }
    }

    static Pill appointmentPill(clinicqueuesystem.AppointmentStatus s) {
        switch (s) {
            case BOOKED:    return new Pill("Booked", REGULAR, REGULAR_BG);
            case COMPLETED: return new Pill("\u2713 Completed", SUCCESS, SUCCESS_BG);
            case CANCELLED: return new Pill("Cancelled", URGENT, URGENT_BG);
            default:        return new Pill("No-show", ORANGE, ORANGE_BG);
        }
    }

    /** Row of toggle buttons where one is selected (e.g. Upcoming / Past / All). */
    static final class Segmented extends JPanel {
        private final List<JButton> buttons = new ArrayList<>();
        private int selected;
        private final java.util.function.IntConsumer onChange;
        Segmented(java.util.function.IntConsumer onChange, String... labels) {
            super(new FlowLayout(FlowLayout.LEFT, 2, 2));
            this.onChange = onChange;
            setOpaque(false);
            for (int i = 0; i < labels.length; i++) {
                final int k = i;
                JButton b = new JButton(labels[i]) {
                    @Override protected void paintComponent(Graphics g0) {
                        if (k == selected) {
                            Graphics2D g = (Graphics2D) g0.create();
                            smooth(g);
                            g.setColor(Color.WHITE);
                            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                            g.setColor(BORDER);
                            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                            g.dispose();
                        }
                        super.paintComponent(g0);
                    }
                };
                b.setFont(semibold(13));
                b.setContentAreaFilled(false);
                b.setBorderPainted(false);
                b.setFocusPainted(false);
                b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                b.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
                b.addActionListener(e -> select(k));
                buttons.add(b);
                add(b);
            }
            select(0);
        }
        void select(int i) {
            boolean changed = i != selected;
            selected = i;
            for (int k = 0; k < buttons.size(); k++) buttons.get(k).setForeground(k == i ? TEXT : TEXT2);
            repaint();
            if (changed) onChange.accept(i);
        }
        int selected() { return selected; }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            g.setColor(new Color(0xE9EFEC));
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g.dispose();
        }
    }

    static JLabel cardTitle(String title, String count) {
        JLabel l = new JLabel("<html><span style='font-size:12px'>" + "</span>" + title
                + (count == null ? "" : " <span style='color:#62736C;font-weight:normal'>\u00b7 " + count + "</span>") + "</html>");
        l.setFont(H2);
        l.setForeground(TEXT);
        return l;
    }

    /** Search box with a magnifier icon. */
    static InputBox search(String placeholder, int width) {
        InputBox b = new InputBox(null, null, width);
        JLabel icon = new JLabel(Icons.of(Icons.Name.SEARCH, 18, TEXT2));
        b.add(icon, BorderLayout.WEST);
        b.field.putClientProperty("JTextField.placeholderText", placeholder);
        b.field.getAccessibleContext().setAccessibleName(placeholder);
        Placeholder.install(b.field, placeholder);
        return b;
    }

    /** Grey placeholder text drawn in an empty field. */
    static final class Placeholder {
        static void install(JTextField f, String text) {
            f.setUI(new javax.swing.plaf.basic.BasicTextFieldUI() {
                @Override protected void paintSafely(Graphics g0) {
                    super.paintSafely(g0);
                    if (f.getText().isEmpty() && !f.hasFocus()) {
                        Graphics2D g = (Graphics2D) g0.create();
                        smooth(g);
                        g.setColor(new Color(0x8A9A93));
                        g.setFont(f.getFont());
                        FontMetrics fm = g.getFontMetrics();
                        g.drawString(text, f.getInsets().left, (f.getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                        g.dispose();
                    }
                }
            });
            f.setBorder(BorderFactory.createEmptyBorder());
            f.setOpaque(false);
        }
    }

    static Icon icon(Icons.Name n, int size, Color c) { return Icons.of(n, size, c); }

    /** Thin rounded scroll bars in the theme colours. */
    static void styleScroll(JScrollPane sp) {
        for (javax.swing.JScrollBar bar : new javax.swing.JScrollBar[]{sp.getVerticalScrollBar(), sp.getHorizontalScrollBar()}) {
            bar.setOpaque(false);
            bar.setUnitIncrement(16);
            bar.setPreferredSize(bar.getOrientation() == javax.swing.JScrollBar.VERTICAL ? new Dimension(10, 0) : new Dimension(0, 10));
            bar.setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
                @Override protected JButton createDecreaseButton(int o) { return zero(); }
                @Override protected JButton createIncreaseButton(int o) { return zero(); }
                private JButton zero() { JButton b = new JButton(); b.setPreferredSize(new Dimension(0, 0)); return b; }
                @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }
                @Override protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
                    if (r.isEmpty()) return;
                    Graphics2D g = (Graphics2D) g0.create();
                    smooth(g);
                    g.setColor(new Color(0xC5D3CC));
                    g.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 6, 6);
                    g.dispose();
                }
            });
        }
    }
}
