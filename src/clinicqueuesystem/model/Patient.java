package clinicqueuesystem.model;

/** A registered patient record. The ID never changes; the name can be corrected. */
public class Patient {

    private final int patientId;
    private String name;

    public Patient(int patientId, String name) {
        if (patientId <= 0) throw new IllegalArgumentException("Patient ID must be a positive number");
        this.patientId = patientId;
        setName(name);
    }

    public int getPatientId() { return patientId; }
    public String getName()   { return name; }

    public final void setName(String name) {
        if (name == null || name.trim().isEmpty())
            throw new IllegalArgumentException("Patient name cannot be empty");
        this.name = name.trim();
    }

    @Override
    public String toString() { return "P" + patientId + " " + name; }
}
