package clinicqueuesystem;

/**
 * Counts urgent patients in the waiting list using recursion,
 * printing every PUSH and POP of a stack frame.
 */
public class RecursiveUrgentCount {

    static String[] ids    = {"P101", "P102", "P103"};
    static boolean[] urgent = {true,  false,  true};

    static int countUrgent(int index, int depth) {
        String pad = "  ".repeat(depth);
        System.out.println(pad + "PUSH countUrgent(" + index + ")");

        if (index == ids.length) {                       // base case
            System.out.println(pad + "POP  countUrgent(" + index + ") returns 0");
            return 0;
        }
        int current = urgent[index] ? 1 : 0;
        int result = current + countUrgent(index + 1, depth + 1);   // recursive call

        System.out.println(pad + "POP  countUrgent(" + index + ") returns " + result);
        return result;
    }

    public static void main(String[] args) {
        int total = countUrgent(0, 0);
        System.out.println("Urgent patients waiting: " + total);
    }
}
