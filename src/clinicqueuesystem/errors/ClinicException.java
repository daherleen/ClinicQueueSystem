package clinicqueuesystem.errors;

/** Base class for all expected errors in the clinic system; the GUI shows its message to the user. */
public class ClinicException extends RuntimeException {
    public ClinicException(String message) { super(message); }
}
