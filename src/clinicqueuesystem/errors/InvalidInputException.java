package clinicqueuesystem.errors;

/** Input that is missing, has the wrong type or is outside the allowed range. */
public class InvalidInputException extends ClinicException {
    public InvalidInputException(String message) { super(message); }
}
