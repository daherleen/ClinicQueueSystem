package clinicqueuesystem;

/**
 * Test cases for the circular-array patient queue (normal and exceptional cases).
 */
public class ClinicQueueTest {

    static int passed = 0, total = 0;

    static void check(String id, String name, String expected, String actual) {
        total++;
        boolean ok = expected.equals(actual);
        if (ok) passed++;
        System.out.printf("%-3s %-28s expected: %-22s actual: %-22s %s%n",
                id, name, expected, actual, ok ? "PASS" : "FAIL");
    }

    // read "front=x rear=y" from the state() text
    static String indexes(ClinicCircularQueue q) {
        String s = q.state();
        return s.substring(s.indexOf("front="), s.indexOf(" size="));
    }

    public static void main(String[] args) {
        ClinicCircularQueue q = new ClinicCircularQueue(3);

        q.enqueue("P1");
        check("T1", "Add to empty queue", "size=1 front=P1", "size=" + q.size() + " front=" + q.front());

        q.enqueue("P2");
        q.enqueue("P3");
        check("T2", "Add several patients", "P1 -> P3", q.front() + " -> " + q.rear());

        String next = q.front();
        check("T3", "Peek next patient", "P1 size=3", next + " size=" + q.size());

        String removed = q.dequeue();
        check("T4", "Remove first patient", "P1 size=2", removed + " size=" + q.size());

        q.enqueue("P4");                                   // index 0 was freed
        check("T5", "Rear wrap-around", "front=1 rear=0", indexes(q));

        String before = q.state();
        String msg;
        try {
            q.enqueue("P5");
            msg = "added";
        } catch (IllegalStateException e) {
            msg = "rejected";
        }
        check("T6", "Add to full queue", "rejected, unchanged",
                msg + (before.equals(q.state()) ? ", unchanged" : ", changed"));

        q.dequeue();                                       // P2, front 1 -> 2
        q.dequeue();                                       // P3, front 2 -> 0
        check("T7", "Front wrap-around", "front=0 next=P4",
                indexes(q).split(" ")[0] + " next=" + q.front());

        q.enqueue("P5");                                   // reuses freed index 1
        check("T8", "Reuse freed slots", "front=0 rear=1", indexes(q));

        q.dequeue();
        q.dequeue();
        try {
            q.dequeue();                                   // queue is empty
            msg = "no error";
        } catch (IllegalStateException e) {
            msg = "handled";
        }
        check("T9", "Remove from empty queue", "handled, size=0", msg + ", size=" + q.size());

        System.out.println("Passed " + passed + " of " + total + " test cases");
    }
}
