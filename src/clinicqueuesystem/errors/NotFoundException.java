package clinicqueuesystem.errors;

/** A patient record, queue entry or appointment that does not exist. */
public class NotFoundException extends ClinicException {
    public NotFoundException(String message) { super(message); }
}
