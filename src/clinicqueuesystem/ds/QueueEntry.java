package clinicqueuesystem.ds;

import clinicqueuesystem.model.Patient;

/** One visit in the waiting queue: the patient, the triage priority and the arrival order. */
public final class QueueEntry {

    public static final int URGENT = 1;
    public static final int REGULAR = 2;

    private final Patient patient;
    private final int priority;        // 1 = urgent, 2 = regular
    private final long arrivalOrder;   // increases with every patient added

    QueueEntry(Patient patient, int priority, long arrivalOrder) {
        this.patient = patient;
        this.priority = priority;
        this.arrivalOrder = arrivalOrder;
    }

    public Patient getPatient()   { return patient; }
    public int getPatientId()     { return patient.getPatientId(); }
    public int getPriority()      { return priority; }
    public long getArrivalOrder() { return arrivalOrder; }
    public boolean isUrgent()     { return priority == URGENT; }

    @Override
    public String toString() {
        return "P" + patient.getPatientId() + "(" + (isUrgent() ? "U" : "R") + "," + arrivalOrder + ")";
    }
}
