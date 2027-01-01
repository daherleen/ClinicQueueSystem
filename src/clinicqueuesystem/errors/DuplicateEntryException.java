package clinicqueuesystem.errors;

/** A patient ID that is already registered, or a patient that is already waiting. */
public class DuplicateEntryException extends ClinicException {
    public DuplicateEntryException(String message) { super(message); }
}
