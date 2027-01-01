package clinicqueuesystem.errors;

/** An operation that is not allowed in the current state, e.g. calling a patient from an empty queue. */
public class InvalidOperationException extends ClinicException {
    public InvalidOperationException(String message) { super(message); }
}
