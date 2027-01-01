package clinicqueuesystem.ui;

import clinicqueuesystem.AppointmentAction;
import clinicqueuesystem.AppointmentSnapshot;
import clinicqueuesystem.AppointmentStatus;
import clinicqueuesystem.service.ClinicSystem;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/** Book, reschedule and cancel appointments (the Activity 2 service with its undo stack). */
class AppointmentPanel extends JPanel implements ClinicApp.Screen {

    private static final DateTimeFormatter SHOW_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private final ClinicApp app;
    private final ClinicSystem system;
    private final UiKit.InputBox apptBox = new UiKit.InputBox("A", null, 130);
    private final UiKit.InputBox patientBox = new UiKit.InputBox("P", null, 130);
    private final UiKit.InputBox dateBox = Widgets.dateField(170);
    private final UiKit.InputBox timeBox = Widgets.timeField(120);
    private final JLabel apptMsg = Widgets.message(), patientMsg = Widgets.message(),
            dateMsg = Widgets.message(), timeMsg = Widgets.message();
    private final UiKit.InputBox search = UiKit.search("Search by ID or patient", 220);
    private final DefaultTableModel model = UiKit.model("No.", "Appointment", "Patient", "Date", "Time", "Status", "Last change", "Actions");
    private final UiKit.Segmented when = new UiKit.Segmented(i -> refresh(), "Upcoming", "Past", "All");
    private final JComboBox<String> statusFilter = UiKit.combo(new String[]{"All statuses", "Booked", "Completed", "Cancelled", "No-show"}, 160);
    private final UiKit.StyledTable table = new UiKit.StyledTable(model);
    private final JLabel title = UiKit.cardTitle("Upcoming appointments", "0");
    private final JPanel empty = UiKit.emptyState(Icons.Name.CALENDAR, "No appointments found", "Book an appointment above, or change the search.");
    private final List<Integer> rowIds = new ArrayList<>();

    AppointmentPanel(ClinicApp app, ClinicSystem system) {
        this.app = app;
        this.system = system;
        setLayout(new BorderLayout());

        apptBox.field.setEditable(false);                 // internal ID, given by the system
        apptBox.field.setFocusable(false);
        apptBox.field.setForeground(UiKit.TEXT2);
        apptBox.setToolTipText("Given automatically; it stays the same when the appointment is rescheduled");
        UiKit.hint(timeMsg, null, true);
        Widgets.lookup(patientBox, patientMsg, system);
        Widgets.clearOnType(dateBox, dateMsg);
        Widgets.clearOnType(timeBox, timeMsg);
        UiKit.Btn book = UiKit.primary("Book Appointment", Icons.Name.CAL_PLUS);
        book.addActionListener(e -> book());

        UiKit.Card form = Widgets.formCard("Book an appointment",
                UiKit.fieldGroup("Appointment ID", apptBox, apptMsg),
                UiKit.fieldGroup("Patient ID", patientBox, patientMsg),
                UiKit.fieldGroup("Date", dateBox, dateMsg),
                UiKit.fieldGroup("Time", timeBox, timeMsg),
                book);

        search.field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refresh(); }
            @Override public void removeUpdate(DocumentEvent e) { refresh(); }
            @Override public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        statusFilter.addActionListener(e -> refresh());
        statusFilter.getAccessibleContext().setAccessibleName("Status filter");
        int[] widths = {62, 100, 140, 106, 70, 100, 150, 392};
        int[] mins   = {62, 114, 104, 106, 70, 100, 136, 392};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            table.getColumnModel().getColumn(i).setMinWidth(mins[i]);
        }
        table.getColumnModel().getColumn(0).setHeaderValue("No.");
        table.onAction = (row, key) -> {
            int id = rowIds.get(row);
            if ("reschedule".equals(key)) reschedule(id);
            else if ("cancel".equals(key)) cancel(id);
            else if ("noshow".equals(key)) noShow(id);
        };

        add(UiKit.page(ClinicApp.APPOINTMENTS, null,
                UiKit.stack(18, form, UiKit.tableCard(title, UiKit.flow(10, when, statusFilter, search), table, empty))));
        suggestSlot();
    }

    @Override public void focusFirst() { patientBox.field.requestFocusInWindow(); }

    /** Puts the next free bookable slot (08:00\u201314:30, after now) in the date and time fields. */
    private void suggestSlot() {
        java.time.LocalDateTime now = system.now();
        LocalDate d = now.toLocalDate();
        LocalTime t = clinicqueuesystem.service.ClinicHours.OPENING;
        for (int i = 0; i < 400; i++) {
            boolean taken = false;
            for (AppointmentSnapshot s : system.allAppointments())
                if (s.getStatus() == AppointmentStatus.BOOKED && s.getDate().equals(d) && s.getTime().equals(t)) taken = true;
            if (!taken && java.time.LocalDateTime.of(d, t).isAfter(now)) break;
            t = t.plusMinutes(clinicqueuesystem.service.ClinicHours.SLOT_MINUTES);
            if (t.isAfter(clinicqueuesystem.service.ClinicHours.LAST_BOOKING)) { d = d.plusDays(1); t = clinicqueuesystem.service.ClinicHours.OPENING; }
        }
        dateBox.setValue(d.toString());
        timeBox.setValue(t.toString());
    }

    private LocalDate readDate(UiKit.InputBox box, JLabel msg) {
        try { return LocalDate.parse(box.value().trim()); }
        catch (RuntimeException ex) { Widgets.error(box, msg, "Use the form yyyy-mm-dd"); return null; }
    }

    private LocalTime readTime(UiKit.InputBox box, JLabel msg) {
        try { return LocalTime.parse(box.value().trim()); }
        catch (RuntimeException ex) { Widgets.error(box, msg, "Use the form hh:mm"); return null; }
    }

    private void book() {
        Integer p = Widgets.readId(patientBox, patientMsg, "Patient ID");
        if (p == null) return;
        LocalDate d = readDate(dateBox, dateMsg);
        if (d == null) return;
        LocalTime t = readTime(timeBox, timeMsg);
        if (t == null) return;
        app.perform(() -> {
            int a = system.nextAppointmentId();
            boolean ok = system.bookAppointment(p, d, t);
            String msg = system.lastAppointmentMessage();
            if (!ok) { fieldFor(msg); return null; }
            patientBox.setValue("");
            suggestSlot();
            return "Appointment " + clinicqueuesystem.Ids.appt(a) + " booked for P" + p + " \u00b7 " + d.format(SHOW_DATE) + " at " + t
                    + " (No. " + system.dailyNumber(a) + " of the day)";
        }, ex -> { slotError(ex.getMessage(), dateBox, dateMsg, timeBox, timeMsg, patientBox, patientMsg); return true; });
    }

    /** Shows a booking-rule error under the field it is about: time (hours, 15-minute slots), date (past), else patient. */
    private static void slotError(String m, UiKit.InputBox date, JLabel dateMsg, UiKit.InputBox time, JLabel timeMsg,
                                  UiKit.InputBox other, JLabel otherMsg) {
        String low = m.toLowerCase();
        if (low.contains("booking hours") || low.contains("minute slot")) Widgets.error(time, timeMsg, m);
        else if (low.contains("already passed") || low.contains("fridays")) Widgets.error(date, dateMsg, m);
        else Widgets.error(other, otherMsg, m);
    }

    /** Puts a booking failure under the field it is about. */
    private void fieldFor(String message) {
        String m = cap(message.replaceFirst("^FAILURE: ", ""));
        String low = m.toLowerCase();
        if (low.contains("already exists") || low.contains("already used")) app.toast(m, false);
        else if (low.contains("slot")) Widgets.error(timeBox, timeMsg, m);
        else app.toast(m, false);
    }

    static String cap(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    private AppointmentSnapshot find(int id) {
        for (AppointmentSnapshot s : system.allAppointments()) if (s.getAppointmentId() == id) return s;
        return null;
    }

    private void reschedule(int id) {
        AppointmentSnapshot s = find(id);
        if (s == null) return;
        UiKit.InputBox d = Widgets.dateField(190), t = Widgets.timeField(130);
        d.setValue(s.getDate().toString());
        t.setValue(s.getTime().toString());
        JLabel dm = Widgets.message(), tm = Widgets.message(), err = Widgets.message();
        Widgets.clearOnType(d, dm);
        Widgets.clearOnType(t, tm);
        JPanel body = UiKit.leftFlow(14, UiKit.fieldGroup("New date", d, dm), UiKit.fieldGroup("New time", t, tm));
        Feedback.form(this, "Reschedule " + clinicqueuesystem.Ids.appt(id), "Currently " + s.getDate().format(SHOW_DATE) + " at " + s.getTime()
                + " \u00b7 No. " + system.dailyNumber(id) + " of the day. The ID stays " + clinicqueuesystem.Ids.appt(id) + "; booking hours 08:00\u201314:30.",
                body, "Reschedule", () -> {
                    LocalDate nd = readDate(d, dm);
                    if (nd == null) return "error";
                    LocalTime nt = readTime(t, tm);
                    if (nt == null) return "error";
                    if (nd.equals(s.getDate()) && nt.equals(s.getTime())) { Widgets.error(d, dm, "Choose a different date or time"); return "error"; }
                    String[] result = {null};
                    app.perform(() -> {
                        if (!system.rescheduleAppointment(id, nd, nt)) {
                            String m = cap(system.lastAppointmentMessage().replaceFirst("^FAILURE: ", ""));
                            if (m.toLowerCase().contains("slot")) Widgets.error(t, tm, m); else app.toast(m, false);
                            result[0] = "error";
                            return null;
                        }
                        return clinicqueuesystem.Ids.appt(id) + " moved to " + nd.format(SHOW_DATE) + " at " + nt;
                    }, ex -> { slotError(ex.getMessage(), d, dm, t, tm, d, dm); result[0] = "error"; return true; });
                    return result[0];
                }, err);
    }

    private void cancel(int id) {
        AppointmentSnapshot s = find(id);
        if (s == null) return;
        if (Feedback.confirm(this, Icons.Name.CAL_X, "Cancel appointment " + clinicqueuesystem.Ids.appt(id) + "?",
                "The appointment for P" + s.getPatientId() + " on " + s.getDate().format(SHOW_DATE) + " at " + s.getTime()
                        + " will be cancelled. You can restore it from Action History with Undo.",
                "Keep appointment", "Cancel appointment")) {
            app.perform(() -> {
                system.cancelAppointment(id);
                String m = system.lastAppointmentMessage();
                return m.startsWith("FAILURE") ? "FAILURE: " + cap(m.substring(9)) : "Appointment " + clinicqueuesystem.Ids.appt(id) + " cancelled";
            });
        }
    }

    private void noShow(int id) {
        AppointmentSnapshot s = find(id);
        if (s == null) return;
        if (Feedback.confirm(this, Icons.Name.CAL_X, "Mark " + clinicqueuesystem.Ids.appt(id) + " as no-show?",
                "P" + s.getPatientId() + " \u00b7 " + nameOf(s.getPatientId()) + " did not attend on " + s.getDate().format(SHOW_DATE)
                        + " at " + s.getTime() + ". The patient is not added to the queue. You can undo this from Action History.",
                "Keep as booked", "Mark as No-show")) {
            app.perform(() -> {
                if (!system.markNoShow(id))                     // e.g. the undo history is full
                    return "FAILURE: " + cap(system.lastAppointmentMessage().replaceFirst("^FAILURE: ", ""));
                return clinicqueuesystem.Ids.appt(id) + " marked as no-show";
            });
        }
    }

    private String nameOf(int patientId) {
        try { return system.findPatient(patientId).getName(); } catch (RuntimeException ex) { return "\u2014"; }
    }

    @Override
    public void refresh() {
        String q = search.value().trim().toLowerCase();
        int whenSel = when.selected();
        String st = String.valueOf(statusFilter.getSelectedItem());
        LocalDate today = system.today();
        apptBox.setValue(clinicqueuesystem.Ids.appt(system.nextAppointmentId()).substring(1));   // the box already shows the "A"
        model.setRowCount(0);
        rowIds.clear();

        List<Object[]> rows = new ArrayList<>();
        List<AppointmentSnapshot> all = new ArrayList<>(system.allAppointments());
        for (clinicqueuesystem.service.CancelledAppointment c : system.cancelledAppointments())
            all.add(c.getAppointment().withStatus(AppointmentStatus.CANCELLED));
        all.sort((x, y) -> x.getDate().equals(y.getDate()) ? x.getTime().compareTo(y.getTime()) : x.getDate().compareTo(y.getDate()));
        if (whenSel == 1) java.util.Collections.reverse(all);          // past: newest first
        for (AppointmentSnapshot s : all) {
            boolean past = s.getDate().isBefore(today);
            if (whenSel == 0 && past || whenSel == 1 && !past) continue;
            if (!"All statuses".equals(st) && !statusLabel(s.getStatus()).equals(st)) continue;
            String name = nameOf(s.getPatientId());
            if (!q.isEmpty() && !clinicqueuesystem.Ids.appt(s.getAppointmentId()).toLowerCase().contains(q)
                    && clinicqueuesystem.Ids.parseAppt(q) != s.getAppointmentId()
                    && !("p" + s.getPatientId()).contains(q) && !String.valueOf(s.getPatientId()).contains(q)
                    && !name.toLowerCase().contains(q)) continue;

            Object change = new UiKit.Muted("\u2014");
            AppointmentAction last = s.getStatus() == AppointmentStatus.CANCELLED ? null : system.lastChangeFor(s.getAppointmentId());
            if (system.isRescheduled(last)) {
                AppointmentSnapshot was = last.getPreState();
                String from = was.getDate().equals(s.getDate()) ? was.getTime().toString()
                        : was.getDate().format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)) + " " + was.getTime();
                change = new UiKit.Pill("Moved from " + from, UiKit.REGULAR, UiKit.REGULAR_BG);
            }
            clinicqueuesystem.service.Visit visit = system.visitForAppointment(s.getAppointmentId());
            if (s.getStatus() == AppointmentStatus.BOOKED && visit != null && visit.isActive())
                change = new UiKit.Muted("Arrived \u00b7 in queue", UiKit.CONSULT);

            Object actions;
            if (s.getStatus() == AppointmentStatus.BOOKED) {
                String noShow = system.noShowBlockedReason(s.getAppointmentId());
                boolean inProgress = system.activeVisitForAppointment(s.getAppointmentId()) != null;
                String locked = "Locked while the patient's visit for it is in progress";
                actions = new UiKit.Actions()
                        .add(new UiKit.ActionBtn("reschedule", "Reschedule", Icons.Name.EDIT, UiKit.Style.SECONDARY, !inProgress,
                                inProgress ? locked : "Change the date or time"))
                        .add(new UiKit.ActionBtn("noshow", "No-show", Icons.Name.CAL_X, UiKit.Style.SECONDARY, noShow == null,
                                noShow == null ? "The patient did not attend" : "Not available: " + noShow))
                        .add(new UiKit.ActionBtn("cancel", "Cancel", Icons.Name.X, UiKit.Style.DANGER, !inProgress,
                                inProgress ? locked : "Cancel this appointment"));
            } else {
                actions = new UiKit.Muted(s.getStatus() == AppointmentStatus.CANCELLED ? "Undo restores it" : "\u2014");
            }
            Object dayNo = s.getStatus() == AppointmentStatus.CANCELLED ? new UiKit.Muted("\u2014")
                    : new UiKit.Strong(String.valueOf(system.dailyNumber(s.getAppointmentId())));
            model.addRow(new Object[]{dayNo, clinicqueuesystem.Ids.appt(s.getAppointmentId()), "P" + s.getPatientId() + " \u00b7 " + name,
                    s.getDate().format(SHOW_DATE), s.getTime().toString(), UiKit.appointmentPill(s.getStatus()), change, actions});
            rowIds.add(s.getAppointmentId());
        }
        String[] views = {"Upcoming appointments", "Past appointments", "All appointments"};
        title.setText(UiKit.cardTitle(views[whenSel], String.valueOf(rowIds.size())).getText());
        if (all.isEmpty()) UiKit.setEmptyText(empty, "No appointments yet", "Book the first appointment using the form above.");
        else if (!q.isEmpty()) UiKit.setEmptyText(empty, "No appointments match \u201c" + search.value().trim() + "\u201d", "Try another ID or patient name.");
        else UiKit.setEmptyText(empty, "No " + (whenSel == 0 ? "upcoming" : whenSel == 1 ? "past" : "") + " appointments"
                + ("All statuses".equals(st) ? "" : " with status " + st), "Change the filters to see other appointments.");
        UiKit.showEmpty(empty, rowIds.isEmpty());
    }

    static String statusLabel(AppointmentStatus s) {
        switch (s) {
            case BOOKED: return "Booked";
            case COMPLETED: return "Completed";
            case CANCELLED: return "Cancelled";
            default: return "No-show";
        }
    }
}
