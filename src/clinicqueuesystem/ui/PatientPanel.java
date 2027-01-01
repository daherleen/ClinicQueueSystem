package clinicqueuesystem.ui;

import clinicqueuesystem.errors.DuplicateEntryException;
import clinicqueuesystem.model.Patient;
import clinicqueuesystem.service.ClinicSystem;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/** Register patients, edit a name, delete a record, and search the patient list. */
class PatientPanel extends JPanel implements ClinicApp.Screen {

    private final ClinicApp app;
    private final ClinicSystem system;
    private final UiKit.InputBox idBox = new UiKit.InputBox("P", null, 160);
    private final UiKit.InputBox nameBox = new UiKit.InputBox(null, null, 300);
    private final JLabel idMsg = Widgets.message(), nameMsg = Widgets.message();
    private final UiKit.InputBox search = UiKit.search("Search by ID or name", 260);
    private final DefaultTableModel model = UiKit.model("Patient ID", "Name", "Booked appointments", "Visits", "Visit status", "Actions");
    private final UiKit.StyledTable table = new UiKit.StyledTable(model);
    private final JLabel title = UiKit.cardTitle("Registered patients", "0");
    private final JPanel empty = UiKit.emptyState(Icons.Name.USERS, "No patients found", "Register a patient above, or change the search.");
    private final List<Integer> rowIds = new ArrayList<>();

    PatientPanel(ClinicApp app, ClinicSystem system) {
        this.app = app;
        this.system = system;
        setLayout(new BorderLayout());

        Widgets.clearOnType(idBox, idMsg);
        Widgets.clearOnType(nameBox, nameMsg);
        UiKit.Btn register = UiKit.primary("Register Patient", Icons.Name.USER_PLUS);
        register.addActionListener(e -> register());
        nameBox.field.addActionListener(e -> register());

        UiKit.Card form = Widgets.formCard("Register a patient",
                UiKit.fieldGroup("Patient ID", idBox, idMsg),
                UiKit.fieldGroup("Full name", nameBox, nameMsg),
                register);

        search.field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refresh(); }
            @Override public void removeUpdate(DocumentEvent e) { refresh(); }
            @Override public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        table.getColumnModel().getColumn(5).setPreferredWidth(220);
        table.getColumnModel().getColumn(3).setPreferredWidth(70);
        table.onAction = (row, key) -> {
            int id = rowIds.get(row);
            if ("edit".equals(key)) editName(id);
            else if ("delete".equals(key)) delete(id);
        };

        add(UiKit.page(ClinicApp.PATIENTS, null,
                UiKit.stack(18, form, UiKit.tableCard(title, search, table, empty))));
    }

    @Override public void focusFirst() { idBox.field.requestFocusInWindow(); }

    private void register() {
        Integer id = Widgets.readId(idBox, idMsg, "Patient ID");
        if (id == null) return;
        if (nameBox.value().trim().isEmpty()) { Widgets.error(nameBox, nameMsg, "Patient name cannot be empty"); return; }
        app.perform(() -> {
            Patient p = system.registerPatient(id, nameBox.value());
            idBox.setValue("");
            nameBox.setValue("");
            idBox.field.requestFocusInWindow();
            return "Patient P" + p.getPatientId() + " \u00b7 " + p.getName() + " registered";
        }, ex -> {
            if (ex instanceof DuplicateEntryException) Widgets.error(idBox, idMsg, ex.getMessage());
            else Widgets.error(nameBox, nameMsg, ex.getMessage());
            return true;
        });
    }

    private void editName(int id) {
        Patient p = system.findPatient(id);
        UiKit.InputBox box = new UiKit.InputBox(null, null, 400);
        box.setValue(p.getName());
        JLabel msg = Widgets.message();
        Widgets.clearOnType(box, msg);
        Feedback.form(this, "Edit patient name", "P" + id + " \u00b7 the ID stays the same",
                UiKit.fieldGroup("Full name", box, msg), "Save changes", () -> {
                    if (box.value().trim().isEmpty()) { Widgets.error(box, msg, "Patient name cannot be empty"); return "error"; }
                    String[] result = {null};
                    app.perform(() -> {
                        system.updatePatient(id, box.value());
                        return "Name of P" + id + " updated";
                    }, ex -> { Widgets.error(box, msg, ex.getMessage()); result[0] = "error"; return true; });
                    return result[0];
                }, msg);
    }

    private void delete(int id) {
        Patient p = system.findPatient(id);
        if (Feedback.confirm(this, Icons.Name.TRASH, "Delete patient record?",
                "P" + id + " \u00b7 " + p.getName() + " will be removed from the patient records. This cannot be undone.",
                "Keep record", "Delete patient")) {
            app.perform(() -> { system.deletePatient(id); return "Patient P" + id + " deleted"; });
        }
    }

    private Object visitCountCell(int id) {
        int n = system.visitCount(id);
        return n == 0 ? new UiKit.Muted("0") : new UiKit.Strong(String.valueOf(n));
    }

    @Override
    public void refresh() {
        String q = search.value().trim().toLowerCase();
        model.setRowCount(0);
        rowIds.clear();
        int total = 0;
        for (Patient p : system.allPatients()) {
            total++;
            String pid = "p" + p.getPatientId();
            if (!q.isEmpty() && !pid.contains(q) && !String.valueOf(p.getPatientId()).contains(q)
                    && !p.getName().toLowerCase().contains(q)) continue;
            int appts = system.appointmentCountFor(p.getPatientId());
            Object status;
            clinicqueuesystem.ds.QueueEntry cur = system.currentPatient();
            if (cur != null && cur.getPatientId() == p.getPatientId())
                status = UiKit.visitPill(clinicqueuesystem.service.VisitStatus.IN_CONSULTATION);
            else if (system.isInQueue(p.getPatientId()))
                status = UiKit.visitPill(clinicqueuesystem.service.VisitStatus.WAITING);
            else {
                clinicqueuesystem.service.Visit last = system.latestVisitToday(p.getPatientId());
                status = UiKit.visitPill(last == null ? null : last.getStatus());   // Completed / Left today, else Not in queue
            }
            String blocked = system.deleteBlockedReason(p.getPatientId());
            UiKit.Actions actions = new UiKit.Actions()
                    .add(new UiKit.ActionBtn("edit", "Edit", Icons.Name.EDIT, UiKit.Style.SECONDARY, true, "Edit the patient's name"))
                    .add(new UiKit.ActionBtn("delete", "Delete", Icons.Name.TRASH, UiKit.Style.DANGER, blocked == null,
                            blocked == null ? "Delete this patient record" : "Can't delete: " + blocked));
            model.addRow(new Object[]{new UiKit.Strong("P" + p.getPatientId()), p.getName(),
                    appts == 0 ? new UiKit.Muted("None") : String.valueOf(appts), visitCountCell(p.getPatientId()), status, actions});
            rowIds.add(p.getPatientId());
        }
        title.setText(UiKit.cardTitle("Registered patients", String.valueOf(total)).getText());
        if (total == 0) UiKit.setEmptyText(empty, "No patients registered yet", "Register the first patient using the form above.");
        else UiKit.setEmptyText(empty, "No patients match \u201c" + search.value().trim() + "\u201d", "Try another ID or name.");
        UiKit.showEmpty(empty, rowIds.isEmpty());
    }
}
