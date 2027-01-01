package clinicqueuesystem.ui;

import clinicqueuesystem.ds.QueueEntry;
import clinicqueuesystem.service.ClinicSystem;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;

/** Call the next patient, complete the consultation, and see today's completed visits. */
class ConsultationPanel extends JPanel implements ClinicApp.Screen {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    private final ClinicSystem system;
    private final Widgets.PatientCard current = new Widgets.PatientCard("In consultation", UiKit.CONSULT);
    private final Widgets.PatientCard next = new Widgets.PatientCard("Next patient", UiKit.REGULAR);
    private final JLabel cPriority = value(), cWaited = value(), cCalled = value(), cDuration = value();
    private final JLabel nPriority = value(), nArrival = value(), nWaiting = value(), nQueue = value();
    private final UiKit.Btn complete = UiKit.primary("Complete Consultation", Icons.Name.CHECK);
    private final UiKit.Btn call = UiKit.primary("Call Next Patient", Icons.Name.ARROW);
    private final JLabel callHint = UiKit.text(" ", UiKit.SMALL, UiKit.TEXT2);
    private final DefaultTableModel model = UiKit.model("Patient ID", "Name", "Priority", "Arrival Order", "Called", "Completed", "Waited", "Duration", "Status");
    private final UiKit.StyledTable table = new UiKit.StyledTable(model);
    private final JLabel title = UiKit.cardTitle("Completed visits today", "0");
    private final JPanel empty = UiKit.emptyState(Icons.Name.STETH, "No completed visits yet", "Finished consultations are listed here.");

    ConsultationPanel(ClinicApp app, ClinicSystem system) {
        this.system = system;
        setLayout(new BorderLayout());

        call.addActionListener(e -> app.perform(() -> {
            QueueEntry q = system.callNextPatient();
            return "P" + q.getPatientId() + " \u00b7 " + q.getPatient().getName() + " called to the doctor";
        }));
        complete.addActionListener(e -> app.perform(() -> {
            QueueEntry q = system.completeConsultation();
            return "Consultation completed for P" + q.getPatientId() + " \u00b7 " + q.getPatient().getName();
        }));

        table.rowTint = r -> UiKit.COMPLETED_ROW;
        current.setExtra(tilesWithButton(new JLabel[]{cPriority, cCalled, cWaited, cDuration},
                new String[]{"Priority", "Called at", "Waited", "Duration"}, complete, null));
        next.setExtra(tilesWithButton(new JLabel[]{nPriority, nArrival, nWaiting, nQueue},
                new String[]{"Priority", "Arrival order", "Waiting", "In queue"}, call, callHint));

        JPanel cards = new JPanel(new GridLayout(1, 2, 16, 0));
        cards.setOpaque(false);
        cards.add(current);
        cards.add(next);

        add(UiKit.page(ClinicApp.CONSULTATION, null,
                UiKit.stack(18, cards, UiKit.tableCard(title, null, table, empty))));

    }

    private static JLabel value() { return UiKit.text("\u2014", UiKit.semibold(14), UiKit.TEXT); }

    private static JPanel tilesWithButton(JLabel[] values, String[] captions, UiKit.Btn button, JLabel hint) {
        JPanel tiles = new JPanel(new GridLayout(1, values.length, 10, 0));
        tiles.setOpaque(false);
        for (int i = 0; i < values.length; i++) tiles.add(UiKit.infoTile(captions[i], values[i]));
        JPanel foot = new JPanel(new BorderLayout(12, 0));
        foot.setOpaque(false);
        if (hint != null) foot.add(hint, BorderLayout.CENTER);
        foot.add(button, BorderLayout.EAST);
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setOpaque(false);
        p.add(tiles, BorderLayout.CENTER);
        p.add(foot, BorderLayout.SOUTH);
        return p;
    }


    @Override
    public void refresh() {
        QueueEntry c = system.currentPatient();
        if (c == null) {
            current.showEmpty("No patient in consultation", "Call the next patient to start.");
            for (JLabel l : new JLabel[]{cPriority, cWaited, cCalled, cDuration}) { l.setText("\u2014"); l.setForeground(UiKit.TEXT2); }
        } else {
            current.show(c.getPatient().getName(), "P" + c.getPatientId() + " \u00b7 Arrival order " + c.getArrivalOrder(), UiKit.CONSULT, UiKit.CONSULT_BG,
                    new UiKit.Pill("In consultation", UiKit.CONSULT, UiKit.CONSULT_BG));
            cPriority.setText(c.isUrgent() ? "Urgent" : "Regular");
            cPriority.setForeground(c.isUrgent() ? UiKit.URGENT : UiKit.REGULAR);
            cCalled.setText(system.currentCalledAt() == null ? "\u2014" : system.currentCalledAt().format(HM));
            cWaited.setText(QueuePanel.between(system.joinedAt(c.getPatientId()), system.currentCalledAt()));
            cDuration.setText(QueuePanel.between(system.currentCalledAt(), system.now()));
            for (JLabel l : new JLabel[]{cWaited, cCalled, cDuration}) l.setForeground(UiKit.TEXT);
        }
        complete.setEnabled(c != null);

        QueueEntry n = null;
        try { n = system.nextPatient(); } catch (RuntimeException ignored) { }
        if (n == null) {
            next.showEmpty("No one is waiting", "Add patients from the Patient Queue screen.");
            next.setAccent(UiKit.REGULAR);
            for (JLabel l : new JLabel[]{nPriority, nArrival, nWaiting}) { l.setText("\u2014"); l.setForeground(UiKit.TEXT2); }
        } else {
            next.show(n.getPatient().getName(), "P" + n.getPatientId(), n.isUrgent() ? UiKit.URGENT : UiKit.REGULAR,
                    n.isUrgent() ? UiKit.URGENT_BG : UiKit.REGULAR_BG, UiKit.priority(n.isUrgent()));
            next.setAccent(n.isUrgent() ? UiKit.URGENT : UiKit.REGULAR);
            nPriority.setText(n.isUrgent() ? "Urgent" : "Regular");
            nPriority.setForeground(n.isUrgent() ? UiKit.URGENT : UiKit.REGULAR);
            nArrival.setText(String.valueOf(n.getArrivalOrder()));
            nWaiting.setText(QueuePanel.waited(system.joinedAt(n.getPatientId())));
            for (JLabel l : new JLabel[]{nArrival, nWaiting}) l.setForeground(UiKit.TEXT);
        }
        nQueue.setText(String.valueOf(system.waitingCount()));
        call.setEnabled(c == null && n != null);
        boolean afterHours = n != null && c == null && system.isAfterHours();
        callHint.setText(c != null && n != null ? "Complete the current consultation first"
                : afterHours ? "After 15:00: patients already waiting are still seen" : " ");
        callHint.setIcon(c != null && n != null ? Icons.of(Icons.Name.LOCK, 14, UiKit.TEXT2)
                : afterHours ? Icons.of(Icons.Name.CLOCK, 14, UiKit.TEXT2) : null);

        model.setRowCount(0);
        java.util.List<clinicqueuesystem.service.Visit> done = new java.util.ArrayList<>();   // this work day only
        for (clinicqueuesystem.service.Visit v : system.todaysVisits())
            if (v.getStatus() == clinicqueuesystem.service.VisitStatus.COMPLETED) done.add(v);
        for (clinicqueuesystem.service.Visit v : done) {
            model.addRow(new Object[]{"P" + v.getPatientId(), QueuePanel.visitNameCell(system.visitName(v), v.getStatus()),
                    UiKit.priority(v.isUrgent()), v.getArrivalOrder(),
                    v.getCalledAt() == null ? "\u2014" : v.getCalledAt().format(HM), v.getEndedAt().format(HM),
                    QueuePanel.between(v.getJoinedAt(), v.getCalledAt()), QueuePanel.between(v.getCalledAt(), v.getEndedAt()),
                    UiKit.visitPill(v.getStatus())});
        }
        title.setText(UiKit.cardTitle("Completed visits today", String.valueOf(done.size())).getText());
        UiKit.showEmpty(empty, done.isEmpty());
    }
}
