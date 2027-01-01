package clinicqueuesystem.ui;

import clinicqueuesystem.model.Patient;
import clinicqueuesystem.service.ClinicSystem;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Shared widgets: patient summary card, date and time pickers, live name lookup. */
final class Widgets {

    private Widgets() { }

    // ------------------------------------------------------------------ patient card
    /** Card with a caption, an avatar, the patient's name, a detail line and a status pill. */
    static class PatientCard extends UiKit.Card {
        private final UiKit.Avatar avatar = new UiKit.Avatar(52);
        private final JLabel name = UiKit.text(" ", UiKit.NAME, UiKit.TEXT);
        private final JLabel sub = UiKit.text(" ", UiKit.LABEL.deriveFont(java.awt.Font.PLAIN), UiKit.TEXT2);
        private final UiKit.PillLabel pill = new UiKit.PillLabel();
        private final JPanel body = new JPanel(new BorderLayout(14, 0));
        private final JPanel extra = new JPanel(new BorderLayout());

        PatientCard(String caption, Color accent) {
            super(new BorderLayout(0, 12), UiKit.CARD, UiKit.BORDER, accent, 14);
            setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
            add(UiKit.caption(caption), BorderLayout.NORTH);
            body.setOpaque(false);
            JPanel txt = new JPanel();
            txt.setOpaque(false);
            txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS));
            txt.add(name);
            txt.add(Box.createVerticalStrut(2));
            txt.add(sub);
            JPanel pillWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 12));
            pillWrap.setOpaque(false);
            pillWrap.add(pill);
            body.add(avatar, BorderLayout.WEST);
            body.add(txt, BorderLayout.CENTER);
            body.add(pillWrap, BorderLayout.EAST);
            JPanel center = new JPanel(new BorderLayout(0, 14));
            center.setOpaque(false);
            center.add(body, BorderLayout.NORTH);
            extra.setOpaque(false);
            center.add(extra, BorderLayout.CENTER);
            add(center, BorderLayout.CENTER);
        }

        /** Content shown under the patient row (tiles, buttons); stays visible in the empty state too. */
        void setExtra(JComponent c) { extra.removeAll(); if (c != null) extra.add(c); revalidate(); }

        void show(String patientName, String detail, Color fg, Color bg, UiKit.Pill status) {
            avatar.setVisible(true);
            avatar.set(patientName, fg, bg);
            name.setText(patientName);
            name.setFont(UiKit.NAME);
            name.setForeground(UiKit.TEXT);
            sub.setText(detail);
            pill.setVisible(status != null);
            if (status != null) pill.set(status);
        }

        void showEmpty(String title, String detail) {
            avatar.set("", UiKit.TEXT2, UiKit.BG);
            avatar.setVisible(false);
            name.setText(title);
            name.setFont(UiKit.semibold(15));
            name.setForeground(UiKit.TEXT2);
            sub.setText(detail);
            pill.setVisible(false);
        }
    }

    // ------------------------------------------------------------------ live patient lookup
    /** Shows the registered name under a P-ID field as it is typed, or a hint if the ID is not registered. */
    static void lookup(UiKit.InputBox box, JLabel message, ClinicSystem system) {
        box.field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { update(); }
            @Override public void removeUpdate(DocumentEvent e) { update(); }
            @Override public void changedUpdate(DocumentEvent e) { update(); }
            void update() {
                box.setError(false);
                String t = box.value().trim();
                if (t.isEmpty()) { UiKit.hint(message, null, true); return; }
                try {
                    Patient p = system.findPatient(Integer.parseInt(t));
                    UiKit.hint(message, p.getName(), true);
                } catch (NumberFormatException ex) {
                    UiKit.hint(message, "Enter numbers only", false);
                } catch (RuntimeException ex) {
                    message.setText("Not registered yet");
                    message.setIcon(null);
                    message.setForeground(UiKit.TEXT2);
                }
            }
        });
    }

    /** Clears a field's error state as soon as the person types in it. */
    static void clearOnType(UiKit.InputBox box, JLabel message) {
        box.field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { clear(); }
            @Override public void removeUpdate(DocumentEvent e) { clear(); }
            @Override public void changedUpdate(DocumentEvent e) { clear(); }
            void clear() { if (box.border.error) { box.setError(false); UiKit.hint(message, null, true); } }
        });
    }

    static void error(UiKit.InputBox box, JLabel message, String text) {
        box.setError(true);
        UiKit.hint(message, text, false);
        box.field.requestFocusInWindow();
    }

    // ------------------------------------------------------------------ date picker
    static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    /** Clinic date and time used by the screens (the real clock, or a simulated one when testing the GUI). */
    static java.util.function.Supplier<java.time.LocalDateTime> now = java.time.LocalDateTime::now;
    static LocalDate today() { return now.get().toLocalDate(); }

    /** Date field (yyyy-mm-dd) with a calendar button that opens a month view. */
    static UiKit.InputBox dateField(int width) {
        UiKit.InputBox box = new UiKit.InputBox(null, Icons.Name.CALENDAR, width);
        box.setValue(today().format(DATE));
        box.trailing.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        box.trailing.setToolTipText("Choose a date");
        box.trailing.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { openCalendar(box); }
        });
        return box;
    }

    private static void openCalendar(UiKit.InputBox box) {
        LocalDate chosen;
        try { chosen = LocalDate.parse(box.value().trim()); } catch (RuntimeException ex) { chosen = today(); }
        JPopupMenu popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createLineBorder(UiKit.BORDER));
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(java.awt.Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        YearMonth[] month = {YearMonth.from(chosen)};
        LocalDate selected = chosen;
        Runnable[] build = new Runnable[1];
        build[0] = () -> {
            panel.removeAll();
            JLabel title = UiKit.text(month[0].getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + month[0].getYear(), UiKit.semibold(14), UiKit.TEXT);
            JLabel prev = navLabel("\u2039"), next = navLabel("\u203a");
            prev.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { month[0] = month[0].minusMonths(1); build[0].run(); } });
            next.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { month[0] = month[0].plusMonths(1); build[0].run(); } });
            JPanel head = new JPanel(new BorderLayout());
            head.setOpaque(false);
            head.add(prev, BorderLayout.WEST);
            title.setHorizontalAlignment(JLabel.CENTER);
            head.add(title, BorderLayout.CENTER);
            head.add(next, BorderLayout.EAST);
            JPanel grid = new JPanel(new GridLayout(0, 7, 2, 2));
            grid.setOpaque(false);
            for (DayOfWeek d : new DayOfWeek[]{DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
                    DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY}) {
                JLabel l = UiKit.text(d.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).substring(0, 2), UiKit.CAPTION, UiKit.TEXT2);
                l.setHorizontalAlignment(JLabel.CENTER);
                grid.add(l);
            }
            LocalDate first = month[0].atDay(1);
            int offset = (first.getDayOfWeek().getValue() + 1) % 7;     // week starts on Saturday
            for (int i = 0; i < offset; i++) grid.add(new JLabel());
            for (int day = 1; day <= month[0].lengthOfMonth(); day++) {
                LocalDate date = month[0].atDay(day);
                boolean sel = date.equals(selected), today = date.equals(today());
                JLabel l = new JLabel(String.valueOf(day), JLabel.CENTER) {
                    @Override protected void paintComponent(java.awt.Graphics g0) {
                        if (sel || today) {
                            java.awt.Graphics2D g = (java.awt.Graphics2D) g0.create();
                            UiKit.smooth(g);
                            g.setColor(sel ? UiKit.PRIMARY : UiKit.ICON_BG);
                            g.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 14, 14);
                            g.dispose();
                        }
                        super.paintComponent(g0);
                    }
                };
                l.setFont(sel ? UiKit.semibold(13) : UiKit.BASE.deriveFont(13f));
                l.setForeground(sel ? java.awt.Color.WHITE : UiKit.TEXT);
                l.setPreferredSize(new Dimension(34, 30));
                l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                l.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) { box.setValue(date.format(DATE)); popup.setVisible(false); }
                });
                grid.add(l);
            }
            JLabel todayLink = UiKit.text("Today", UiKit.LABEL, UiKit.PRIMARY);
            todayLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            todayLink.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { box.setValue(today().format(DATE)); popup.setVisible(false); }
            });
            panel.add(head, BorderLayout.NORTH);
            panel.add(grid, BorderLayout.CENTER);
            panel.add(todayLink, BorderLayout.SOUTH);
            panel.revalidate();
            panel.repaint();
            popup.pack();
        };
        build[0].run();
        popup.add(panel);
        popup.show(box, 0, box.getHeight() + 4);
    }

    private static JLabel navLabel(String s) {
        JLabel l = UiKit.text(s, UiKit.semibold(18), UiKit.PRIMARY);
        l.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return l;
    }

    // ------------------------------------------------------------------ time picker
    /** Time field (hh:mm) with a clock button listing the bookable slots: every 15 minutes, 08:00\u201314:30. */
    static UiKit.InputBox timeField(int width) {
        UiKit.InputBox box = new UiKit.InputBox(null, Icons.Name.CLOCK, width);
        box.setValue("09:00");
        box.trailing.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        box.trailing.setToolTipText("Choose a time");
        box.trailing.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                JPopupMenu popup = new JPopupMenu();
                popup.setBorder(BorderFactory.createLineBorder(UiKit.BORDER));
                JPanel grid = new JPanel(new GridLayout(0, 4, 4, 4));
                grid.setBackground(java.awt.Color.WHITE);
                grid.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
                for (LocalTime t = clinicqueuesystem.service.ClinicHours.OPENING; !t.isAfter(clinicqueuesystem.service.ClinicHours.LAST_BOOKING);
                     t = t.plusMinutes(clinicqueuesystem.service.ClinicHours.SLOT_MINUTES)) {
                    String s = t.toString();
                    boolean sel = s.equals(box.value().trim());
                    UiKit.Btn b = new UiKit.Btn(s, null, sel ? UiKit.Style.PRIMARY : UiKit.Style.SECONDARY, true);
                    b.setPreferredSize(new Dimension(66, 30));
                    b.addActionListener(ev -> { box.setValue(s); popup.setVisible(false); });
                    grid.add(b);
                }
                popup.add(grid);
                popup.show(box, 0, box.getHeight() + 4);
            }
        });
        return box;
    }
    // ------------------------------------------------------------------ form card
    /** Card with a title and one row of field groups; trailing buttons line up with the inputs. */
    static UiKit.Card formCard(String title, JComponent... items) {
        UiKit.Card c = new UiKit.Card(new BorderLayout(0, 14));
        c.setBorder(BorderFactory.createEmptyBorder(18, 22, 12, 22));
        c.add(UiKit.cardTitle(title, null), BorderLayout.NORTH);
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        int labelH = UiKit.text("X", UiKit.LABEL, UiKit.TEXT).getPreferredSize().height + 6;
        for (int i = 0; i < items.length; i++) {
            JComponent item = items[i];
            boolean button = item instanceof UiKit.Btn;
            // sizes are read when laid out (not now), so text measured on screen always fits
            JPanel wrap = new JPanel(new BorderLayout()) {
                @Override public Dimension getPreferredSize() {
                    Dimension p = getComponent(0).getPreferredSize();
                    return button ? new Dimension(p.width, labelH + 40) : p;
                }
                @Override public Dimension getMinimumSize() { return getPreferredSize(); }
                @Override public Dimension getMaximumSize() { return getPreferredSize(); }
            };
            wrap.setOpaque(false);
            if (button) wrap.setBorder(BorderFactory.createEmptyBorder(labelH, 0, 0, 0));
            wrap.add(item, BorderLayout.CENTER);
            if (i > 0) row.add(Box.createHorizontalStrut(button ? 6 : 10));
            wrap.setAlignmentY(0f);
            row.add(wrap);
        }
        row.add(Box.createHorizontalGlue());
        c.add(row, BorderLayout.CENTER);
        return c;
    }

    static JLabel message() { JLabel l = new JLabel(" "); l.setFont(UiKit.SMALL); return l; }

    /** Parses a whole positive number from a field, showing the error under it if it is not one. */
    static Integer readId(UiKit.InputBox box, JLabel message, String field) {
        String t = box.value().trim();
        if (t.isEmpty()) { error(box, message, field + " is required"); return null; }
        try {
            int v = Integer.parseInt(t);
            if (v <= 0) { error(box, message, field + " must be a positive number"); return null; }
            return v;
        } catch (NumberFormatException ex) {
            error(box, message, field + " must be a whole number");
            return null;
        }
    }
}
