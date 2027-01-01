package clinicqueuesystem.ui;

import clinicqueuesystem.ds.QueueEntry;
import clinicqueuesystem.service.ClinicSystem;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;

/** Home screen: live figures, the patient in consultation, the next patient and the waiting queue. */
class DashboardPanel extends JPanel implements ClinicApp.Screen {

    private final ClinicSystem system;
    private final JLabel date = UiKit.text("", UiKit.LABEL.deriveFont(java.awt.Font.PLAIN), UiKit.TEXT2);
    private final JLabel patients = stat(UiKit.TEXT), appts = stat(UiKit.TEXT), waiting = stat(UiKit.TEXT), urgent = stat(UiKit.URGENT);
    private final Widgets.PatientCard current = new Widgets.PatientCard("Current patient", UiKit.CONSULT);
    private final Widgets.PatientCard next = new Widgets.PatientCard("Next patient", UiKit.URGENT);
    private final DefaultTableModel model = UiKit.model("Service Order", "Patient ID", "Name", "Priority", "Arrival Order", "Status");
    private final UiKit.StyledTable table = new UiKit.StyledTable(model);
    private final JPanel empty = UiKit.emptyState(Icons.Name.INBOX, "No patients are waiting", "Patients appear here as soon as they join the queue.");
    private final java.util.List<Color> tints = new java.util.ArrayList<>();

    DashboardPanel(ClinicApp app, ClinicSystem system) {
        this.system = system;
        setLayout(new BorderLayout());

        UiKit.Btn register = UiKit.primary("Register Patient", Icons.Name.USER_PLUS);
        UiKit.Btn book = UiKit.secondary("Book Appointment", Icons.Name.CAL_PLUS);
        UiKit.Btn add = UiKit.secondary("Add to Queue", Icons.Name.LIST_PLUS);
        register.addActionListener(e -> app.open(ClinicApp.PATIENTS));
        book.addActionListener(e -> app.open(ClinicApp.APPOINTMENTS));
        add.addActionListener(e -> app.open(ClinicApp.QUEUE));

        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        stats.add(statCard("Registered patients", patients, Icons.Name.USERS, UiKit.PRIMARY, UiKit.ICON_BG));
        stats.add(statCard("Today's appointments", appts, Icons.Name.CALENDAR, UiKit.REGULAR, UiKit.REGULAR_BG));
        stats.add(statCard("Patients waiting", waiting, Icons.Name.CLOCK, UiKit.WARNING, UiKit.WARNING_BG));
        stats.add(statCard("Urgent waiting", urgent, Icons.Name.ALERT, UiKit.URGENT, UiKit.URGENT_BG));

        JPanel people = new JPanel(new GridLayout(1, 2, 16, 0));
        people.setOpaque(false);
        people.add(current);
        people.add(next);

        table.rowTint = r -> r < tints.size() ? tints.get(r) : null;
        JLabel open = UiKit.text("Open queue \u2192", UiKit.LABEL, UiKit.PRIMARY);
        open.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        open.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { app.show(ClinicApp.QUEUE); }
        });
        UiKit.Card queueCard = UiKit.tableCard(UiKit.cardTitle("Waiting queue", null), open, table, empty);

        JPanel content = UiKit.stack(18, stats, people, queueCard);
        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setBackground(UiKit.BG);
        page.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(UiKit.text("Dashboard", UiKit.H1, UiKit.TEXT));
        titles.add(Box.createVerticalStrut(2));
        date.setIcon(Icons.of(Icons.Name.CLOCK, 14, UiKit.TEXT2));
        date.setIconTextGap(6);
        titles.add(date);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(titles, BorderLayout.WEST);
        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.add(UiKit.flow(10, register, book, add), BorderLayout.SOUTH);
        head.add(right, BorderLayout.EAST);
        page.add(head, BorderLayout.NORTH);
        page.add(content, BorderLayout.CENTER);
        add(page);

    }

    private static JLabel stat(Color c) { return UiKit.text("0", UiKit.STAT, c); }

    private static JComponent statCard(String label, JLabel value, Icons.Name icon, Color color, Color tint) {
        UiKit.Card c = new UiKit.Card(new BorderLayout(14, 0));
        c.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel ic = new JLabel(Icons.of(icon, 22, color)) {
            @Override protected void paintComponent(java.awt.Graphics g0) {
                java.awt.Graphics2D g = (java.awt.Graphics2D) g0.create();
                UiKit.smooth(g);
                g.setColor(tint);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
                g.dispose();
                super.paintComponent(g0);
            }
        };
        ic.setHorizontalAlignment(JLabel.CENTER);
        ic.setPreferredSize(new Dimension(44, 44));
        JPanel txt = new JPanel();
        txt.setOpaque(false);
        txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS));
        txt.add(UiKit.text(label, UiKit.LABEL.deriveFont(java.awt.Font.PLAIN), UiKit.TEXT2));
        txt.add(value);
        c.add(ic, BorderLayout.WEST);
        c.add(txt, BorderLayout.CENTER);
        return c;
    }

    private void updateClock() {
        String day;
        if (system.isHoliday() && system.waitingCount() == 0 && system.currentPatient() == null) day = "Friday \u00b7 weekly holiday, clinic closed";
        else if (system.isDayEnded()) day = "Work day ended";
        else if (system.isAfterHours()) day = "After 15:00 \u00b7 finishing the remaining patients";
        else if (system.receptionClosedReason() != null) day = "Reception closed \u00b7 patients are received 08:00\u201315:00";
        else day = "Clinic hours 08:00\u201315:00";
        date.setText(system.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy \u00b7 HH:mm", Locale.ENGLISH)) + "  \u00b7  " + day);
    }

    @Override
    public void refresh() {
        updateClock();
        patients.setText(String.valueOf(system.patientCount()));
        appts.setText(String.valueOf(system.todaysAppointmentCount()));
        appts.setToolTipText(system.todaysBookedCount() + " still booked today; " + system.upcomingAppointments() + " upcoming in total");
        waiting.setText(String.valueOf(system.waitingCount()));
        urgent.setText(String.valueOf(system.urgentWaiting()));

        QueueEntry c = system.currentPatient();
        long minutes = system.currentCalledAt() == null ? 0 : java.time.Duration.between(system.currentCalledAt(), system.now()).toMinutes();
        if (c == null) current.showEmpty("No patient in consultation", "Call the next patient from the Consultation screen.");
        else current.show(c.getPatient().getName(), "P" + c.getPatientId() + " \u00b7 " + (c.isUrgent() ? "Urgent" : "Regular") + " \u00b7 Arrival order " + c.getArrivalOrder(),
                UiKit.CONSULT, UiKit.CONSULT_BG, new UiKit.Pill("In consultation \u00b7 " + minutes + " min", UiKit.CONSULT, UiKit.CONSULT_BG));
        QueueEntry n = null;
        try { n = system.nextPatient(); } catch (RuntimeException ignored) { }
        if (n == null) next.showEmpty("No one is waiting", "The next patient appears here.");
        else next.show(n.getPatient().getName(), "P" + n.getPatientId() + " \u00b7 Arrival order " + n.getArrivalOrder(),
                n.isUrgent() ? UiKit.URGENT : UiKit.REGULAR, n.isUrgent() ? UiKit.URGENT_BG : UiKit.REGULAR_BG, UiKit.priority(n.isUrgent()));
        next.setAccent(n != null && n.isUrgent() ? UiKit.URGENT : UiKit.REGULAR);

        model.setRowCount(0);
        tints.clear();
        int order = 1;
        List<QueueEntry> list = system.queueForDisplay();   // patient in consultation pinned first
        for (QueueEntry q : list) {
            boolean inRoom = c != null && c.getPatientId() == q.getPatientId();
            model.addRow(new Object[]{inRoom ? new UiKit.Pill("In room", UiKit.CONSULT, UiKit.CONSULT_BG) : new UiKit.Strong(String.valueOf(order++)),
                    "P" + q.getPatientId(), new UiKit.Strong(q.getPatient().getName()), UiKit.priority(q.isUrgent()), q.getArrivalOrder(),
                    UiKit.visitPill(inRoom ? clinicqueuesystem.service.VisitStatus.IN_CONSULTATION : clinicqueuesystem.service.VisitStatus.WAITING)});
            tints.add(inRoom ? UiKit.CONSULT_ROW : q.isUrgent() ? UiKit.URGENT_ROW : null);
        }
        if (list.isEmpty()) UiKit.setEmptyText(empty, "The queue is empty", "Patients appear here as soon as they join the queue.");
        UiKit.showEmpty(empty, list.isEmpty());
    }
}
