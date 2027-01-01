package clinicqueuesystem.ui;

import clinicqueuesystem.ActionType;
import clinicqueuesystem.AppointmentAction;
import clinicqueuesystem.AppointmentSnapshot;
import clinicqueuesystem.service.ClinicSystem;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;

/** Appointment changes newest first, with Undo for the latest one. */
class HistoryPanel extends JPanel implements ClinicApp.Screen {

    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter AT = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm:ss", Locale.ENGLISH);

    private final ClinicSystem system;
    private final JLabel lastTitle = UiKit.text(" ", UiKit.semibold(16), UiKit.TEXT);
    private final JLabel lastDetail = UiKit.text(" ", UiKit.BASE, UiKit.TEXT2);
    private final JLabel used = UiKit.text(" ", UiKit.semibold(14), UiKit.TEXT);
    private final Meter meter = new Meter();
    private final UiKit.Btn undo = UiKit.primary("Undo Last Action", Icons.Name.UNDO);
    private final DefaultTableModel model = UiKit.model("Stack", "Action", "Appointment", "Patient", "Previous State", "New State", "Recorded At");
    private final UiKit.StyledTable table = new UiKit.StyledTable(model);
    private final JLabel title = UiKit.cardTitle("Action history", "newest first");
    private final JPanel empty = UiKit.emptyState(Icons.Name.UNDO, "No actions recorded", "Booking, rescheduling and cancelling appointments appear here.");

    HistoryPanel(ClinicApp app, ClinicSystem system) {
        this.system = system;
        setLayout(new BorderLayout());

        undo.addActionListener(e -> {
            List<AppointmentAction> list = system.historyNewestFirst();
            if (list.isEmpty()) return;
            AppointmentAction a = list.get(0);
            String expired = system.topExpiredReason();
            if (expired != null) {                              // the top can't be reversed any more
                if (Feedback.confirm(this, Icons.Name.ALERT, "This change can no longer be undone",
                        verb(a.getType()) + " of " + clinicqueuesystem.Ids.appt(a.getAppointmentId()) + " can't be reversed because " + expired
                                + ". Remove it from the top of the history so older changes can be undone? "
                                + "Nothing in the appointments changes.", "Keep it", "Remove from history")) {
                    app.perform(() -> system.discardExpiredTop()
                            ? "Expired " + verb(a.getType()).toLowerCase() + " of " + clinicqueuesystem.Ids.appt(a.getAppointmentId()) + " removed from the history"
                            : "FAILURE: " + AppointmentPanel.cap(system.lastAppointmentMessage().replaceFirst("^FAILURE: ", "")));
                }
                return;
            }
            app.perform(() -> {
                boolean ok = system.undoLastAction();
                String m = system.lastAppointmentMessage();
                return ok ? verb(a.getType()) + " of " + clinicqueuesystem.Ids.appt(a.getAppointmentId()) + " undone"
                          : "FAILURE: " + AppointmentPanel.cap(m.replaceFirst("^FAILURE: ", ""));
            });
        });

        UiKit.Card undoCard = new UiKit.Card(new BorderLayout(24, 0));
        undoCard.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(UiKit.caption("Last action \u00b7 top of the stack (LIFO)"));
        left.add(Box.createVerticalStrut(6));
        left.add(lastTitle);
        left.add(Box.createVerticalStrut(2));
        left.add(lastDetail);
        JPanel cap = new JPanel();
        cap.setOpaque(false);
        cap.setLayout(new BoxLayout(cap, BoxLayout.Y_AXIS));
        cap.add(UiKit.caption("Undo stack"));
        cap.add(Box.createVerticalStrut(6));
        cap.add(used);
        cap.add(Box.createVerticalStrut(6));
        cap.add(meter);
        for (javax.swing.JComponent c : new javax.swing.JComponent[]{(javax.swing.JComponent) cap.getComponent(0), used, meter}) c.setAlignmentX(0);
        JPanel right = new JPanel(new BorderLayout(28, 0));
        right.setOpaque(false);
        right.add(cap, BorderLayout.CENTER);
        JPanel bw = new JPanel(new BorderLayout());
        bw.setOpaque(false);
        bw.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        bw.add(undo);
        right.add(bw, BorderLayout.EAST);
        undoCard.add(left, BorderLayout.CENTER);
        undoCard.add(right, BorderLayout.EAST);

        int[] widths = {160, 120, 118, 165, 175, 175, 195};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.getColumnModel().getColumn(6).setMinWidth(200);
        table.getColumnModel().getColumn(0).setMinWidth(160);
        table.rowTint = r -> r == 0 && model.getRowCount() > 0 ? UiKit.SUBTLE : null;

        add(UiKit.page(ClinicApp.HISTORY, null, UiKit.stack(18, undoCard, UiKit.tableCard(title, null, table, empty))));
    }

    /** Thin bar showing how full the undo history is. */
    private static class Meter extends javax.swing.JComponent {
        int value, max = 1;
        Meter() { Dimension d = new Dimension(180, 6); setPreferredSize(d); setMaximumSize(d); }
        @Override protected void paintComponent(java.awt.Graphics g0) {
            java.awt.Graphics2D g = (java.awt.Graphics2D) g0.create();
            UiKit.smooth(g);
            g.setColor(UiKit.ICON_BG);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
            g.setColor(value >= max ? UiKit.WARNING : UiKit.PRIMARY);
            g.fillRoundRect(0, 0, getWidth() * value / max, getHeight(), 6, 6);
            g.dispose();
        }
    }

    static String verb(ActionType t) {
        return t == ActionType.BOOK ? "Booking" : t == ActionType.RESCHEDULE ? "Rescheduling"
                : t == ActionType.CANCEL ? "Cancellation" : "No-show";
    }

    private static UiKit.Pill pill(ActionType t) {
        if (t == ActionType.BOOK) return new UiKit.Pill("Booked", UiKit.SUCCESS, UiKit.SUCCESS_BG);
        if (t == ActionType.RESCHEDULE) return new UiKit.Pill("Rescheduled", UiKit.REGULAR, UiKit.REGULAR_BG);
        if (t == ActionType.CANCEL) return new UiKit.Pill("Cancelled", UiKit.URGENT, UiKit.URGENT_BG);
        return new UiKit.Pill("No-show", UiKit.ORANGE, UiKit.ORANGE_BG);
    }

    private static Object state(AppointmentSnapshot s) {
        if (s == null) return new UiKit.Muted("\u2014");
        String when = s.getDate().atTime(s.getTime()).format(SHORT);
        return s.getStatus() == clinicqueuesystem.AppointmentStatus.BOOKED ? when : when + " \u00b7 " + AppointmentPanel.statusLabel(s.getStatus());
    }

    @Override
    public void refresh() {
        List<AppointmentAction> list = system.historyNewestFirst();
        model.setRowCount(0);
        String locked = system.topLockedReason();             // temporary: the appointment's visit is in progress
        String expiredTop = locked == null ? system.topExpiredReason() : null;   // permanent: can never be reversed
        int i = list.size();
        for (AppointmentAction a : list) {
            String name;
            try { name = system.findPatient(a.getPatientId()).getName(); } catch (RuntimeException ex) { name = "\u2014"; }
            boolean top = i == list.size();
            Object pos = !top ? (Object) ("#" + i)
                    : locked != null ? new UiKit.Pill("Top \u00b7 locked for now", UiKit.WARNING, UiKit.WARNING_BG)
                    : expiredTop == null ? new UiKit.Pill("Top \u00b7 next to undo", UiKit.PRIMARY, UiKit.ICON_BG)
                    : new UiKit.Pill("Top \u00b7 can't be undone", UiKit.ORANGE, UiKit.ORANGE_BG);
            i--;
            model.addRow(new Object[]{pos, pill(a.getType()), new UiKit.Strong(clinicqueuesystem.Ids.appt(a.getAppointmentId())),
                    "P" + a.getPatientId() + " \u00b7 " + name, state(a.getPreState()), state(a.getPostState()),
                    a.getTimestamp().format(AT)});
        }
        if (list.isEmpty()) {
            lastTitle.setText("Nothing to undo");
            undo.setText("Undo Last Action");
            lastDetail.setText("New appointment changes can be undone here.");
        } else {
            AppointmentAction a = list.get(0);
            lastTitle.setText(verb(a.getType()) + " of " + clinicqueuesystem.Ids.appt(a.getAppointmentId())
                    + (locked != null ? "  \u00b7  locked for now" : expiredTop != null ? "  \u00b7  can't be undone" : ""));
            undo.setText(expiredTop == null ? "Undo Last Action" : "Remove Expired Action");
            AppointmentSnapshot appt = a.getPostState() != null ? a.getPostState() : a.getPreState();
            String apptText = "Appointment " + appt.getDate().atTime(appt.getTime()).format(SHORT)
                    + (a.getType() == ActionType.RESCHEDULE ? " (was " + a.getPreState().getDate().atTime(a.getPreState().getTime()).format(SHORT) + ")" : "");
            String name;
            try { name = system.findPatient(a.getPatientId()).getName(); } catch (RuntimeException ex) { name = "\u2014"; }
            String state = locked != null ? "<br><font color='#B45309'>Undo is available again when " + locked.replaceFirst(" for A\\d+$", "")
                            .replace(" is in consultation", "'s consultation ends").replace(" is waiting in the queue", " is seen or leaves the queue") + ".</font>"
                    : expiredTop != null ? "<br><font color='#C2410C'>Can't be undone: " + expiredTop + ".</font>" : "";
            lastDetail.setText("<html>P" + a.getPatientId() + " \u00b7 " + name + " \u00b7 " + apptText
                    + "<br>Recorded " + a.getTimestamp().format(AT) + state + "</html>");
        }
        used.setText("Stored actions \u00b7 " + list.size() + " of " + ClinicSystem.HISTORY_CAPACITY);
        meter.value = list.size();
        meter.max = ClinicSystem.HISTORY_CAPACITY;
        meter.repaint();
        undo.setEnabled(!list.isEmpty() && locked == null);
        undo.setToolTipText(locked != null ? "Locked for now: " + locked
                : expiredTop != null ? "This change can't be undone; remove it from the top of the history" : null);
        UiKit.showEmpty(empty, list.isEmpty());
    }
}
