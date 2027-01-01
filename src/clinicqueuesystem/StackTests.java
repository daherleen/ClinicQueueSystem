package clinicqueuesystem;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.function.IntFunction;

/** Checks that both stack implementations and the undo service follow the specification. */
public class StackTests {

    static int passed = 0, total = 0;
    static final LocalDate DAY = LocalDate.of(2027, 1, 10);

    static AppointmentAction action(int id) {
        AppointmentSnapshot s = new AppointmentSnapshot(id, id, DAY, LocalTime.of(9, 0), AppointmentStatus.BOOKED);
        return new AppointmentAction(ActionType.BOOK, null, s, LocalDateTime.now());
    }

    static void check(String id, String test, String expected, String actual) {
        total++;
        boolean ok = expected.equals(actual);
        if (ok) passed++;
        System.out.printf("%-5s %-28s expected = %s%n", id, test, expected);
        System.out.printf("%-34s actual   = %-62s %s%n", "", actual, ok ? "PASS" : "FAIL");
    }

    /** Names the expected exception; any other exception is reported as unexpected. */
    static String error(Runnable r) {
        try { r.run(); return "no error"; }
        catch (IllegalArgumentException e) { return "IllegalArgumentException"; }
        catch (IllegalStateException e) {
            String m = String.valueOf(e.getMessage());
            if (m.startsWith("Stack overflow"))  return "IllegalStateException (Overflow)";
            if (m.startsWith("Stack underflow")) return "IllegalStateException (Underflow)";
            return "unexpected IllegalStateException: " + m;
        }
        catch (RuntimeException e) { return "unexpected " + e.getClass().getSimpleName(); }
    }

    /** Returns the stored action objects from bottom to top, then restores the stack unchanged. */
    static java.util.List<AppointmentAction> items(ActionStack s) {
        java.util.ArrayDeque<AppointmentAction> tmp = new java.util.ArrayDeque<>();
        while (!s.isEmpty()) tmp.push(s.pop());
        java.util.List<AppointmentAction> list = new java.util.ArrayList<>();
        while (!tmp.isEmpty()) { AppointmentAction a = tmp.pop(); list.add(a); s.push(a); }
        return list;
    }

    static String contents(ActionStack s) {
        StringBuilder sb = new StringBuilder();
        for (AppointmentAction a : items(s)) sb.append(sb.length() == 0 ? "" : ",").append("A").append(a.getAppointmentId());
        return sb.length() == 0 ? "empty" : sb.toString();
    }

    /** True when the stack holds exactly these objects (same references) in this order. */
    static boolean sameObjects(java.util.List<AppointmentAction> a, java.util.List<AppointmentAction> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) if (a.get(i) != b.get(i)) return false;
        return true;
    }

    static void stackTests(String name, IntFunction<ActionStack> make) {
        System.out.println("--- " + name + " ---");
        ActionStack s = make.apply(3);
        check("ST01", "create(3)", "empty, size 0", (s.isEmpty() ? "empty" : "not empty") + ", size " + s.size());
        check("ST02", "create(0)", "IllegalArgumentException", error(() -> make.apply(0)));
        s.push(action(101));
        check("ST03", "push(valid action)", "size 1, top A101", "size " + s.size() + ", top A" + s.peek().getAppointmentId());
        check("ST04", "push(null)", "IllegalArgumentException, size 1, top A101",
              error(() -> s.push(null)) + ", size " + s.size() + ", top A" + s.peek().getAppointmentId());
        s.push(action(102)); s.push(action(103));
        java.util.List<AppointmentAction> before5 = items(s);
        String r5 = error(() -> s.push(action(104)));
        check("ST05", "push on full stack", "IllegalStateException (Overflow), A101,A102,A103, same objects",
              r5 + ", " + contents(s) + (sameObjects(before5, items(s)) ? ", same objects" : ", changed"));
        check("ST06", "isFull() on full stack", "true", String.valueOf(s.isFull()));
        check("ST07", "size() with 3 actions", "3", String.valueOf(s.size()));
        check("ST08", "peek() on non-empty stack", "A103, size 3", "A" + s.peek().getAppointmentId() + ", size " + s.size());
        check("ST09", "pop() on non-empty stack", "A103, size 2", "A" + s.pop().getAppointmentId() + ", size " + s.size());
        s.pop(); s.pop();
        check("ST10", "isEmpty() on empty stack", "true", String.valueOf(s.isEmpty()));
        check("ST11", "pop() on empty stack", "IllegalStateException (Underflow), empty", error(() -> s.pop()) + ", " + contents(s));
        check("ST12", "peek() on empty stack", "IllegalStateException (Underflow), empty", error(() -> s.peek()) + ", " + contents(s));
    }

    public static void main(String[] args) {
        stackTests("ArrayActionStack", ArrayActionStack::new);
        stackTests("LinkedActionStack", LinkedActionStack::new);

        System.out.println("--- AppointmentService (undo) ---");
        AppointmentBook book = new AppointmentBook();
        AppointmentService desk = new AppointmentService(book, new ArrayActionStack(3));
        desk.book(101, 101, DAY, LocalTime.of(9, 0));
        desk.cancel(101);
        desk.undoLastAction();
        check("ST13", "undo cancel A101", "A101 09:00, size 1", "A101 " + book.describe(101).substring(11) + ", size " + desk.historySize());

        AppointmentBook shared = new AppointmentBook();
        ActionStack h1 = new ArrayActionStack(3);
        AppointmentService d1 = new AppointmentService(shared, h1);
        AppointmentService d2 = new AppointmentService(shared, new ArrayActionStack(3));
        d1.book(201, 201, DAY, LocalTime.of(11, 0));
        d1.cancel(201);
        d2.book(202, 202, DAY, LocalTime.of(11, 0));
        java.util.List<AppointmentAction> hist14 = items(h1);
        java.util.List<AppointmentSnapshot> book14 = new java.util.ArrayList<>(shared.view());
        boolean undone = d1.undoLastAction();
        check("ST14", "undo with slot conflict", "false, top CANCEL A201, history same, book same",
              undone + ", top " + d1.historyTop()
              + (sameObjects(hist14, items(h1)) ? ", history same" : ", history changed")
              + (book14.equals(shared.view()) ? ", book same" : ", book changed"));

        AppointmentBook b3 = new AppointmentBook();
        ActionStack h3 = new ArrayActionStack(3);
        AppointmentService d3 = new AppointmentService(b3, h3);
        d3.book(301, 301, DAY, LocalTime.of(9, 0));
        d3.book(302, 302, DAY, LocalTime.of(9, 30));
        d3.book(303, 303, DAY, LocalTime.of(10, 0));
        java.util.List<AppointmentAction> hist15 = items(h3);
        java.util.List<AppointmentSnapshot> book15 = new java.util.ArrayList<>(b3.view());
        boolean changed = d3.reschedule(301, DAY, LocalTime.of(12, 0));
        check("ST15", "reschedule when history full", "false, A301 09:00, history same, book same",
              changed + ", A301 " + b3.describe(301).substring(11)
              + (sameObjects(hist15, items(h3)) ? ", history same" : ", history changed")
              + (book15.equals(b3.view()) ? ", book same" : ", book changed"));

        System.out.println("--- AppointmentAction (state check) ---");
        AppointmentSnapshot pre = new AppointmentSnapshot(401, 401, DAY, LocalTime.of(9, 0), AppointmentStatus.BOOKED);
        AppointmentSnapshot otherAppt = new AppointmentSnapshot(402, 401, DAY, LocalTime.of(10, 0), AppointmentStatus.BOOKED);
        AppointmentSnapshot otherPatient = new AppointmentSnapshot(401, 499, DAY, LocalTime.of(10, 0), AppointmentStatus.BOOKED);
        check("ST16", "RESCHEDULE, appointmentId", "IllegalArgumentException",
              error(() -> new AppointmentAction(ActionType.RESCHEDULE, pre, otherAppt, LocalDateTime.now())));
        check("ST17", "RESCHEDULE, patientId", "IllegalArgumentException",
              error(() -> new AppointmentAction(ActionType.RESCHEDULE, pre, otherPatient, LocalDateTime.now())));

        System.out.println("Passed " + passed + " of " + total + " test cases");
    }
}
