package clinicqueuesystem.ui;

import clinicqueuesystem.ds.QueueEntry;
import clinicqueuesystem.errors.DuplicateEntryException;
import clinicqueuesystem.service.ClinicSystem;
import clinicqueuesystem.service.Visit;
import clinicqueuesystem.service.VisitStatus;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;

/** Add patients to the waiting queue, find a patient, let a patient leave, and see today's visits. */
class QueuePanel extends JPanel implements ClinicApp.Screen {

    static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    private final ClinicApp app;
    private final ClinicSystem system;
    private final UiKit.InputBox idBox = new UiKit.InputBox("P", null, 150);
    private final JLabel idMsg = Widgets.message();
    private final JComboBox<String> priority = UiKit.combo(new String[]{"Regular", "Urgent"}, 160);
    private final UiKit.InputBox findBox = new UiKit.InputBox("P", null, 150);
    private final JLabel findMsg = Widgets.message();

    private final DefaultTableModel model = UiKit.model("Service Order", "Patient ID", "Name", "Priority", "Arrival Order", "Waiting", "Status", "Actions");
    private final UiKit.StyledTable table = new UiKit.StyledTable(model);
    private final JLabel title = UiKit.cardTitle("Waiting queue", "0");
    private final JLabel urgentChip = UiKit.chip(UiKit.URGENT, UiKit.URGENT_BG, null);
    private final JPanel empty = UiKit.emptyState(Icons.Name.INBOX, "The queue is empty", "Add a registered patient above to start the queue.");
    private final List<Integer> rowIds = new ArrayList<>();
    private final List<Color> tints = new ArrayList<>();
    private int highlight = -1;
    private Integer searchedId;          // patient shown in the Find result, kept up to date on every refresh
    private boolean searchByUser;

    private final UiKit.Btn endDay = new UiKit.Btn("End Work Day", Icons.Name.CHECK, UiKit.Style.SECONDARY, true);

    private final DefaultTableModel visitModel = UiKit.model("Visit ID", "Patient ID", "Name", "Priority", "Arrival Order", "Joined", "Ended", "Status");
    private final UiKit.StyledTable visitTable = new UiKit.StyledTable(visitModel);
    private final JLabel visitTitle = UiKit.cardTitle("Today's visits", "0");
    private final JPanel visitEmpty = UiKit.emptyState(Icons.Name.CLOCK, "No visits today", "Each time a patient joins the queue, a visit is recorded here.");
    private final List<Color> visitTints = new ArrayList<>();

    QueuePanel(ClinicApp app, ClinicSystem system) {
        this.app = app;
        this.system = system;
        setLayout(new BorderLayout());

        Widgets.lookup(idBox, idMsg, system);
        Widgets.clearOnType(findBox, findMsg);
        findBox.field.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {   // a new ID ends the old search
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { endSearch(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { endSearch(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { }
            void endSearch() { if (searchedId != null) { searchedId = null; highlight = -1; UiKit.hint(findMsg, null, true); table.repaint(); } }
        });
        priority.getAccessibleContext().setAccessibleName("Priority");
        UiKit.Btn add = UiKit.primary("Add to Queue", Icons.Name.LIST_PLUS);
        add.addActionListener(e -> addToQueue());
        idBox.field.addActionListener(e -> addToQueue());
        UiKit.Btn find = UiKit.secondary("Find", Icons.Name.SEARCH);
        find.addActionListener(e -> find());
        findBox.field.addActionListener(e -> find());

        UiKit.Card addCard = Widgets.formCard("Add a patient to the queue",
                UiKit.fieldGroup("Patient ID", idBox, idMsg),
                UiKit.fieldGroup("Priority", priority, null),
                add);
        UiKit.Card findCard = Widgets.formCard("Find in queue",
                UiKit.fieldGroup("Patient ID", findBox, findMsg),
                find);

        JPanel top = new JPanel(new GridBagLayout());
        top.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weightx = 0.6;
        top.add(addCard, c);
        c.weightx = 0.4;
        c.insets = new Insets(0, 16, 0, 0);
        top.add(findCard, c);

        int[] w = {120, 100, 190, 110, 120, 100, 150, 170};
        for (int i = 0; i < w.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        table.rowTint = r -> r == highlight ? new Color(0xFFF7E0) : r < tints.size() ? tints.get(r) : null;
        table.onAction = (row, key) -> { if ("leave".equals(key)) leave(rowIds.get(row)); };
        visitTable.rowTint = r -> r < visitTints.size() ? visitTints.get(r) : null;

        CardLayout views = new CardLayout();
        JPanel viewPanel = new JPanel(views);
        viewPanel.setOpaque(false);
        endDay.addActionListener(e -> endWorkDay());
        viewPanel.add(UiKit.tableCard(title, UiKit.flow(10, urgentChip, endDay), table, empty), "queue");
        viewPanel.add(UiKit.tableCard(visitTitle, null, visitTable, visitEmpty), "visits");
        UiKit.Segmented switcher = new UiKit.Segmented(i -> views.show(viewPanel, i == 0 ? "queue" : "visits"),
                "Waiting queue", "Today's visits");

        add(UiKit.page(ClinicApp.QUEUE, switcher, UiKit.stack(18, top, viewPanel)));
    }

    @Override public void focusFirst() { idBox.field.requestFocusInWindow(); }

    private void addToQueue() {
        Integer id = Widgets.readId(idBox, idMsg, "Patient ID");
        if (id == null) return;
        int p = "Urgent".equals(priority.getSelectedItem()) ? QueueEntry.URGENT : QueueEntry.REGULAR;
        app.perform(() -> {
            QueueEntry e = system.addToQueue(id, p);
            idBox.setValue("");
            priority.setSelectedIndex(0);
            highlight = -1;
            Visit v = system.activeVisitOf(id);
            String appt = v != null && v.getAppointmentId() != null ? " \u00b7 linked to " + clinicqueuesystem.Ids.appt(v.getAppointmentId()) : "";
            return "P" + id + " \u00b7 " + e.getPatient().getName() + " added as " + (e.isUrgent() ? "urgent" : "regular") + appt;
        }, ex -> {
            String m = ex.getMessage().contains("consultation") ? "P" + id + " is in consultation now"
                    : ex instanceof DuplicateEntryException ? "P" + id + " is already in the queue" : ex.getMessage();
            Widgets.error(idBox, idMsg, m);
            return true;
        });
    }

    private void find() {
        Integer id = Widgets.readId(findBox, findMsg, "Patient ID");
        searchedId = null;
        if (id == null) return;
        searchedId = id;
        searchByUser = true;
        try { refresh(); } finally { searchByUser = false; }   // refresh() shows the search result
    }

    /** Shows where the searched patient is now. Called on every refresh, so the result never goes stale. */
    private void showSearch() {
        int id = searchedId;
        int row = rowIds.indexOf(id);
        if (row < 0) {
            highlight = -1;
            if (!searchByUser) {                       // the patient left or was completed after the search: clear it
                searchedId = null;
                findBox.setError(false);
                UiKit.hint(findMsg, null, true);
                return;
            }
            Visit v = system.latestVisitToday(id);
            String m = v == null ? "P" + id + " is not in the queue"
                    : "P" + id + " is not in the queue (" + (v.getStatus() == VisitStatus.COMPLETED ? "completed" : "left") + " today)";
            searchedId = null;
            Widgets.error(findBox, findMsg, m);
            return;
        }
        highlight = row;
        QueueEntry cur = system.currentPatient();
        boolean inRoom = cur != null && cur.getPatientId() == id;
        int ahead = 0;
        for (int i = 0; i < row; i++) if (cur == null || rowIds.get(i) != cur.getPatientId()) ahead++;
        UiKit.hint(findMsg, system.searchInQueue(id).getPatient().getName()
                + (inRoom ? " \u00b7 in consultation" : " \u00b7 " + (ahead == 0 ? "next to be called" : ahead + " ahead")), true);
        if (searchByUser) table.scrollRectToVisible(table.getCellRect(row, 0, true));
        table.repaint();
    }

    private void leave(int id) {
        if (!system.isInQueue(id)) return;
        QueueEntry e = system.searchInQueue(id);
        if (Feedback.confirm(this, Icons.Name.X, "Patient leaves the queue?",
                "P" + id + " \u00b7 " + e.getPatient().getName() + " will be removed from the waiting queue and the visit marked as Left. "
                        + "The patient record is kept, and the patient can join the queue again later.",
                "Keep waiting", "Leave Queue")) {
            app.perform(() -> { system.leaveQueue(id); highlight = -1; return "P" + id + " \u00b7 " + e.getPatient().getName() + " left the queue"; });
        }
    }

    /** Ends the work day once nobody is waiting or in consultation. Booked patients who did not come do not block it. */
    private void endWorkDay() {
        String blocked = system.endDayBlockedReason();
        if (blocked != null) { app.toast("Can't end the work day: " + blocked, false); return; }
        if (Feedback.confirm(this, Icons.Name.CHECK, "End today's work day?",
                "The queue is empty and no consultation is running. After ending the day, patients can join the queue again "
                        + "on the next work day, when arrival order starts from 1. Today's records stay available until the program closes.",
                "Keep the day open", "End Work Day")) {
            app.perform(system::endWorkDay);
        }
    }

    static String waited(LocalDateTime since) { return between(since, Widgets.now.get()); }

    static String between(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null) return "\u2014";
        long m = Duration.between(from, to).toMinutes();
        if (m < 1) return "< 1 min";
        return m < 60 ? m + " min" : (m / 60) + " h " + (m % 60) + " min";
    }

    /** Name cell: completed visits get a green tick and a line through the name (today's log only). */
    static String visitNameCell(String name, VisitStatus s) {
        String safe = name.replace("&", "&amp;").replace("<", "&lt;");
        if (s == VisitStatus.COMPLETED) return "<html><s>" + safe + "</s></html>";   // the Status column shows the tick
        return "<html><b>" + safe + "</b></html>";
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        rowIds.clear();
        tints.clear();
        QueueEntry cur = system.currentPatient();
        int order = 1;
        for (QueueEntry q : system.queueForDisplay()) {   // patient in consultation pinned first; heap unchanged
            boolean inRoom = cur != null && cur.getPatientId() == q.getPatientId();
            UiKit.Actions actions = new UiKit.Actions().add(new UiKit.ActionBtn("leave", "Leave Queue", Icons.Name.X,
                    UiKit.Style.DANGER, !inRoom, inRoom ? "Can't leave: the patient is in consultation" : "The patient leaves before being called"));
            model.addRow(new Object[]{
                    inRoom ? new UiKit.Pill("In room", UiKit.CONSULT, UiKit.CONSULT_BG) : new UiKit.Strong(String.valueOf(order++)),
                    "P" + q.getPatientId(), new UiKit.Strong(q.getPatient().getName()), UiKit.priority(q.isUrgent()),
                    q.getArrivalOrder(), inRoom ? new UiKit.Muted("\u2014") : waited(system.joinedAt(q.getPatientId())),
                    UiKit.visitPill(inRoom ? VisitStatus.IN_CONSULTATION : VisitStatus.WAITING), actions});
            rowIds.add(q.getPatientId());
            tints.add(inRoom ? UiKit.CONSULT_ROW : q.isUrgent() ? UiKit.URGENT_ROW : null);
        }
        if (searchedId != null) showSearch(); else highlight = -1;
        String closed = system.isDayEnded() ? "work day ended" : system.receptionClosedReason();
        title.setText(UiKit.cardTitle("Waiting queue", system.waitingCount() + " waiting"
                + (cur != null ? " \u00b7 1 in consultation" : "")
                + (closed == null ? "" : " \u00b7 reception closed (" + closed + ")")).getText());
        long u = system.urgentWaiting();
        urgentChip.setText("<html><b>" + u + "</b> urgent waiting</html>");
        urgentChip.setVisible(u > 0);
        boolean visitsToday = !system.todaysVisits().isEmpty();
        UiKit.setEmptyText(empty, "The queue is empty",
                visitsToday ? "Everyone has been seen or has left. See Today's visits for the log." : "Add a registered patient above to start the queue.");
        String endBlocked = system.endDayBlockedReason();
        endDay.setEnabled(endBlocked == null);
        endDay.setText(system.isDayEnded() ? "Work day ended" : "End Work Day");
        endDay.setToolTipText(endBlocked == null ? "Close the work day: the queue is empty and no consultation is running"
                : "Not available: " + endBlocked);
        if (system.isDayEnded())
            UiKit.setEmptyText(empty, "Today's work day has ended", "Patients can join the queue on the next work day.");
        UiKit.showEmpty(empty, rowIds.isEmpty());

        visitModel.setRowCount(0);
        visitTints.clear();
        List<Visit> today = system.todaysVisits();
        for (Visit v : today) {
            visitModel.addRow(new Object[]{v.getVisitId(), "P" + v.getPatientId(), visitNameCell(system.visitName(v), v.getStatus()),
                    UiKit.priority(v.isUrgent()), v.getArrivalOrder(), v.getJoinedAt().format(HM),
                    v.getEndedAt() == null ? new UiKit.Muted("\u2014") : v.getEndedAt().format(HM), UiKit.visitPill(v.getStatus())});
            visitTints.add(v.getStatus() == VisitStatus.COMPLETED ? UiKit.COMPLETED_ROW : v.getStatus() == VisitStatus.LEFT ? UiKit.LEFT_ROW : null);
        }
        long done = today.stream().filter(v -> v.getStatus() == VisitStatus.COMPLETED).count();
        long left = today.stream().filter(v -> v.getStatus() == VisitStatus.LEFT).count();
        visitTitle.setText(UiKit.cardTitle("Today's visits \u00b7 " + system.workDate().format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH)), today.size() + " \u00b7 " + done + " completed \u00b7 " + left + " left").getText());
        UiKit.showEmpty(visitEmpty, today.isEmpty());
    }
}
