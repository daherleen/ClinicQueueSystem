package clinicqueuesystem.testing;

import clinicqueuesystem.ds.PatientPriorityQueue;
import clinicqueuesystem.ds.QueueEntry;
import clinicqueuesystem.model.Patient;
import clinicqueuesystem.service.ClinicSystem;
import clinicqueuesystem.service.Validator;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

/** Automated tests TC01-TC32 for Activity 3 (TC33 is a GUI functional test of the seven screens). */
public class QueueTests {

    static int passed = 0, total = 0;
    static final LocalDate DAY = LocalDate.of(2027, 1, 10);
    /** Fixed "now" (the morning before DAY), so the booking-time rules give the same result on any date. */
    static final java.time.Clock CLOCK = java.time.Clock.fixed(
            DAY.minusDays(1).atTime(9, 0).atZone(java.time.ZoneId.systemDefault()).toInstant(), java.time.ZoneId.systemDefault());

    static void check(String id, String type, String test, String expected, String actual) {
        total++;
        boolean ok = expected.equals(actual);
        if (ok) passed++;
        System.out.printf("%-5s %-12s %-34s expected = %s%n", id, type, test, expected);
        System.out.printf("%-53s actual   = %-44s %s%n", "", actual, ok ? "PASS" : "FAIL");
    }

    /** Runs an action and names the exception it throws, or "no error". */
    static String error(Runnable r) {
        try { r.run(); return "no error"; }
        catch (RuntimeException e) { return e.getClass().getSimpleName(); }
    }

    static String ids(List<QueueEntry> list) {
        return list.stream().map(e -> String.valueOf(e.getPatientId())).collect(Collectors.joining(","));
    }

    /** A clinic with patients 101-106 registered. */
    static ClinicSystem clinic() {
        ClinicSystem c = new ClinicSystem(CLOCK);
        String[] names = {"Ahmad", "Sara", "Omar", "Lina", "Yousef", "Rania"};
        for (int i = 0; i < 6; i++) c.registerPatient(101 + i, names[i]);
        return c;
    }

    public static void main(String[] args) {
        System.out.println("--- Patient records ---");
        ClinicSystem c = new ClinicSystem(CLOCK);
        Patient p = c.registerPatient(101, "Ahmad Khalil");
        check("TC01", "Functional", "register valid patient", "101 Ahmad Khalil, records 1",
              p.getPatientId() + " " + p.getName() + ", records " + c.patientCount());
        check("TC02", "Negative", "register duplicate ID", "DuplicateEntryException, records 1",
              error(() -> c.registerPatient(101, "Other")) + ", records " + c.patientCount());
        check("TC03", "Boundary", "register ID 0 and -5", "InvalidInputException, InvalidInputException",
              error(() -> c.registerPatient(Validator.parseId("0", "Patient ID"), "X")) + ", "
              + error(() -> c.registerPatient(Validator.parseId("-5", "Patient ID"), "X")));
        check("TC04", "Negative", "register empty name", "InvalidInputException, records 1",
              error(() -> c.registerPatient(102, "   ")) + ", records " + c.patientCount());
        check("TC05", "Negative", "ID typed as text \"abc\"", "InvalidInputException",
              error(() -> Validator.parseId("abc", "Patient ID")));
        c.updatePatient(101, "Ahmad K. Khalil");
        check("TC06", "Functional", "update patient name", "Ahmad K. Khalil", c.findPatient(101).getName());
        check("TC07", "Functional", "search registered patient", "found 101", "found " + c.findPatient(101).getPatientId());
        check("TC08", "Negative", "search missing patient 999", "NotFoundException", error(() -> c.findPatient(999)));

        System.out.println("--- Waiting queue (indexed binary min-heap) ---");
        ClinicSystem q = clinic();
        QueueEntry e1 = q.addToQueue(101, 2);
        check("TC09", "Functional", "add regular patient", "101 regular, arrival 1, size 1",
              e1.getPatientId() + (e1.isUrgent() ? " urgent" : " regular") + ", arrival " + e1.getArrivalOrder()
              + ", size " + q.queueAdt().size());
        QueueEntry e2 = q.addToQueue(103, 1);
        check("TC10", "Functional", "add urgent patient", "103 urgent, arrival 2, size 2",
              e2.getPatientId() + (e2.isUrgent() ? " urgent" : " regular") + ", arrival " + e2.getArrivalOrder()
              + ", size " + q.queueAdt().size());
        check("TC11", "Boundary", "priority 3 and text \"high\"", "InvalidInputException, InvalidInputException",
              error(() -> q.addToQueue(102, 3)) + ", " + error(() -> Validator.parsePriority("high")));
        check("TC12", "Negative", "add unregistered patient 999", "NotFoundException, size 2",
              error(() -> q.addToQueue(999, 2)) + ", size " + q.queueAdt().size());
        check("TC13", "Negative", "add patient 101 twice", "DuplicateEntryException, size 2",
              error(() -> q.addToQueue(101, 1)) + ", size " + q.queueAdt().size());
        check("TC14", "Functional", "urgent served before regular", "next 103", "next " + q.nextPatient().getPatientId());
        q.addToQueue(102, 2);
        q.addToQueue(104, 2);
        check("TC15", "Functional", "FIFO when priority is equal", "103,101,102,104", ids(q.queueInServiceOrder()));
        int before16 = q.queueAdt().size();
        QueueEntry pk = q.nextPatient();
        check("TC16", "Unit", "peek does not remove", "103, size 4 -> 4",
              pk.getPatientId() + ", size " + before16 + " -> " + q.queueAdt().size());

        System.out.println("--- Consultation ---");
        ClinicSystem empty = clinic();
        check("TC17", "Negative", "call from empty queue", "InvalidOperationException", error(empty::callNextPatient));
        QueueEntry called = q.callNextPatient();
        check("TC18", "Functional", "call next patient", "current 103, still in heap",
              "current " + called.getPatientId() + (q.queueAdt().contains(103) ? ", still in heap" : ", removed"));
        check("TC19", "Negative", "call again during consultation", "InvalidOperationException, current 103",
              error(q::callNextPatient) + ", current " + q.currentPatient().getPatientId());

        ClinicSystem r = clinic();
        r.addToQueue(101, 2);
        r.addToQueue(102, 2);
        r.callNextPatient();                       // 101 (regular) is examined
        r.addToQueue(105, 1);                      // urgent patient arrives meanwhile
        check("TC20", "Functional", "urgent arrives during consultation", "current 101, next 105, heap top 105",
              "current " + r.currentPatient().getPatientId() + ", next " + r.nextPatient().getPatientId()
              + ", heap top " + r.heapArray().get(0).getPatientId());
        QueueEntry done = r.completeConsultation();
        check("TC21", "Functional", "complete removes the right patient", "removed 101, queue 105,102",
              "removed " + done.getPatientId() + ", queue " + ids(r.queueInServiceOrder()));
        check("TC22", "Negative", "complete with no current patient", "InvalidOperationException",
              error(r::completeConsultation));

        System.out.println("--- Heap and index ---");
        PatientPriorityQueue h = new PatientPriorityQueue();
        int[][] data = {{101, 2}, {102, 2}, {103, 1}, {104, 2}, {105, 1}, {106, 1}};
        for (int[] d : data) h.enqueue(new Patient(d[0], "P" + d[0]), d[1]);
        check("TC23", "Unit", "search patient 104 in heap", "104 regular, arrival 4, index 3",
              h.search(104).getPatientId() + (h.search(104).isUrgent() ? " urgent" : " regular") + ", arrival "
              + h.search(104).getArrivalOrder() + ", index " + h.positionOf(104));
        h.remove(105);                              // index 1: middle of the heap
        check("TC24", "Unit", "remove 105 from the middle", "order 103,106,101,102,104, consistent",
              "order " + ids(h.displayQueue()) + (h.isConsistent() ? ", consistent" : ", broken"));
        int lastId = h.heapArray().get(h.size() - 1).getPatientId();
        h.remove(lastId);
        check("TC25", "Boundary", "remove last array element", "removed 102, size 4, consistent",
              "removed " + lastId + ", size " + h.size() + (h.isConsistent() ? ", consistent" : ", broken"));
        List<QueueEntry> arrBefore = h.heapArray();
        h.displayQueue();
        List<QueueEntry> arrAfter = h.heapArray();
        boolean same = arrBefore.size() == arrAfter.size();
        for (int i = 0; same && i < arrBefore.size(); i++) same = arrBefore.get(i) == arrAfter.get(i);
        check("TC26", "Unit", "display does not change the heap", "heap unchanged", same ? "heap unchanged" : "heap changed");

        PatientPriorityQueue g = new PatientPriorityQueue();
        int cap0 = g.capacity();
        for (int i = 1; i <= 9; i++) g.enqueue(new Patient(i, "G" + i), 2);
        check("TC27", "Boundary", "dynamic array grows at 9 patients", "capacity 8 -> 16, size 9, consistent",
              "capacity " + cap0 + " -> " + g.capacity() + ", size " + g.size() + (g.isConsistent() ? ", consistent" : ", broken"));

        Random rnd = new Random(42);
        PatientPriorityQueue big = new PatientPriorityQueue();
        List<QueueEntry> reference = new ArrayList<>();
        boolean allOk = true;
        for (int step = 0; step < 2000; step++) {
            int id = 1 + rnd.nextInt(300);
            if (big.contains(id) && rnd.nextBoolean()) {
                big.remove(id);
                reference.removeIf(x -> x.getPatientId() == id);
            } else if (!big.contains(id)) {
                reference.add(big.enqueue(new Patient(id, "R" + id), 1 + rnd.nextInt(2)));
            }
            if (!big.isConsistent()) allOk = false;
        }
        reference.sort(Comparator.comparingInt(QueueEntry::getPriority).thenComparingLong(QueueEntry::getArrivalOrder));
        boolean orderOk = ids(reference).equals(ids(big.displayQueue()));
        check("TC28", "Unit", "index vs heap, 2000 random ops", "index consistent, order matches sort",
              (allOk ? "index consistent" : "index broken") + (orderOk ? ", order matches sort" : ", order differs"));

        List<QueueEntry> before29 = h.heapArray();
        String err29 = error(() -> h.enqueue(new Patient(103, "Again"), 1));
        List<QueueEntry> after29 = h.heapArray();
        boolean same29 = before29.size() == after29.size();
        for (int i = 0; same29 && i < before29.size(); i++) same29 = before29.get(i) == after29.get(i);
        check("TC29", "Negative", "data unchanged after failed add", "DuplicateEntryException, heap unchanged, consistent",
              err29 + (same29 ? ", heap unchanged" : ", heap changed") + (h.isConsistent() ? ", consistent" : ", broken"));

        System.out.println("--- Appointments and undo (Activity 2 integration) ---");
        ClinicSystem a = clinic();
        boolean b1 = a.bookAppointment(1, 101, DAY, LocalTime.of(9, 0));
        boolean b2 = a.rescheduleAppointment(1, DAY, LocalTime.of(10, 0));
        boolean b3 = a.cancelAppointment(1);
        check("TC30", "Integration", "book, reschedule, cancel", "true, true, true, appointments 0, history 3",
              b1 + ", " + b2 + ", " + b3 + ", appointments " + a.appointmentCount() + ", history " + a.historySize());
        a.bookAppointment(2, 102, DAY, LocalTime.of(11, 0));
        boolean clash = a.bookAppointment(3, 103, DAY, LocalTime.of(11, 0));
        check("TC31", "Negative", "book a taken time slot", "false, appointments 1, unregistered: NotFoundException",
              clash + ", appointments " + a.appointmentCount() + ", unregistered: "
              + error(() -> a.bookAppointment(4, 999, DAY, LocalTime.of(12, 0))));
        boolean undone = a.undoLastAction();         // undo booking of 2
        check("TC32", "Integration", "undo last appointment action", "true, appointments 0, history 3",
              undone + ", appointments " + a.appointmentCount() + ", history " + a.historySize());

        System.out.println("Passed " + passed + " of " + total + " automated test cases (TC33 is a GUI functional test)");
    }
}
