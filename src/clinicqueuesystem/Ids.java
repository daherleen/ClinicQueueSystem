package clinicqueuesystem;

/**
 * How identifiers are shown. They are stored as int; the leading zero is added for display only, and numbers
 * keep growing past 99 (A100, V100 ...) without any limit.
 */
public final class Ids {

    private Ids() { }

    /** Appointment ID: A01, A02 ... A10 ... A100. */
    public static String appt(int id)  { return String.format("A%02d", id); }

    /** Visit ID: V01, V02 ... V100. */
    public static String visit(int id) { return String.format("V%02d", id); }

    /** Patient ID, typed by the user at registration: P101. */
    public static String patient(int id) { return "P" + id; }

    /**
     * Reads an appointment ID typed in a search box: "A01", "a1", "01" or "1" all give 1; anything else gives -1.
     */
    public static int parseAppt(String text) {
        String t = text == null ? "" : text.trim();
        if (t.startsWith("A") || t.startsWith("a")) t = t.substring(1);
        if (t.isEmpty() || t.length() > 9 || !t.chars().allMatch(Character::isDigit)) return -1;
        return Integer.parseInt(t);
    }
}
