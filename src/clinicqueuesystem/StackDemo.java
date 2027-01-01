package clinicqueuesystem;

import java.time.LocalDate;
import java.time.LocalTime;

/** Runs the clinic undo scenario through the ActionStack interface. */
public class StackDemo {

    static final LocalDate DAY = LocalDate.of(2027, 1, 10);

    static void show(String step, String op, String result, AppointmentBook book, AppointmentService desk) {
        System.out.printf("%-3s %-25s %-38s A101=%-17s size=%d top=%s%n",
                step, op, result, book.describe(101), desk.historySize(), desk.historyTop());
    }

    // Works with ANY ActionStack implementation (polymorphism)
    static void runScenario(String name, ActionStack history) {
        System.out.println("=== " + name + " (capacity 3) ===");
        AppointmentBook book = new AppointmentBook();
        AppointmentService desk = new AppointmentService(book, history);
        show("0", "create history", "SUCCESS: empty stack", book, desk);
        desk.book(101, 101, DAY, LocalTime.of(9, 0));
        show("1", "book A101 09:00", desk.getLastMessage(), book, desk);
        desk.reschedule(101, DAY, LocalTime.of(10, 0));
        show("2", "reschedule A101 -> 10:00", desk.getLastMessage(), book, desk);
        desk.cancel(101);
        show("3", "cancel A101", desk.getLastMessage(), book, desk);
        for (int s = 4; s <= 6; s++) {
            desk.undoLastAction();
            show(String.valueOf(s), "undoLastAction()", desk.getLastMessage(), book, desk);
        }
    }

    static void failureScenarios() {
        System.out.println("=== Failure cases ===");
        // (a) full history: the change is rejected and the appointment stays as it was
        AppointmentBook book = new AppointmentBook();
        AppointmentService desk = new AppointmentService(book, new ArrayActionStack(3));
        desk.book(101, 101, DAY, LocalTime.of(9, 0));
        desk.book(102, 102, DAY, LocalTime.of(9, 30));
        desk.book(103, 103, DAY, LocalTime.of(10, 0));
        desk.reschedule(101, DAY, LocalTime.of(11, 0));
        show("a", "reschedule A101 (full)", desk.getLastMessage(), book, desk);

        // (b) undo fails: another desk booked the freed slot, so the action is kept
        AppointmentBook shared = new AppointmentBook();
        AppointmentService desk1 = new AppointmentService(shared, new ArrayActionStack(3));
        AppointmentService desk2 = new AppointmentService(shared, new LinkedActionStack(3));
        desk1.book(101, 101, DAY, LocalTime.of(11, 0));
        desk1.cancel(101);
        desk2.book(105, 105, DAY, LocalTime.of(11, 0));
        desk1.undoLastAction();
        show("b", "desk1 undo cancel A101", desk1.getLastMessage(), shared, desk1);
        System.out.println("    A105 (desk2) = " + shared.describe(105));

        // (c) undo with an empty history
        AppointmentService empty = new AppointmentService(new AppointmentBook(), new LinkedActionStack(3));
        empty.undoLastAction();
        System.out.println("c   undo on empty history     " + empty.getLastMessage());
    }

    public static void main(String[] args) {
        ActionStack history;
        history = new ArrayActionStack(3);
        runScenario("ArrayActionStack", history);
        history = new LinkedActionStack(3);
        runScenario("LinkedActionStack", history);
        failureScenarios();
    }
}
