package clinicqueuesystem;

import java.time.LocalDateTime;

/** One action in the undo history: what was done and the state before and after it. */
public final class AppointmentAction {

    private final ActionType type;
    private final int appointmentId;
    private final int patientId;
    private final AppointmentSnapshot preState;   // null for BOOK
    private final AppointmentSnapshot postState;  // null for CANCEL (appointment removed)
    private final LocalDateTime timestamp;        // when the action was performed

    public AppointmentAction(ActionType type, AppointmentSnapshot preState,
                             AppointmentSnapshot postState, LocalDateTime timestamp) {
        if (type == null || timestamp == null)
            throw new IllegalArgumentException("Type and timestamp are required");
        boolean valid = (type == ActionType.BOOK       && preState == null && postState != null)
                     || (type == ActionType.RESCHEDULE && preState != null && postState != null)
                     || (type == ActionType.CANCEL     && preState != null && postState == null)
                     || (type == ActionType.NO_SHOW    && preState != null && postState != null
                         && preState.getStatus() == AppointmentStatus.BOOKED
                         && postState.getStatus() == AppointmentStatus.NO_SHOW);
        if (!valid) throw new IllegalArgumentException("States do not match action type " + type);
        if (preState != null && postState != null
                && (preState.getAppointmentId() != postState.getAppointmentId()
                    || preState.getPatientId() != postState.getPatientId()))
            throw new IllegalArgumentException("Before and after states must describe the same appointment");
        AppointmentSnapshot ref = (preState != null) ? preState : postState;
        this.type = type;
        this.appointmentId = ref.getAppointmentId();
        this.patientId = ref.getPatientId();
        this.preState = preState;
        this.postState = postState;
        this.timestamp = timestamp;
    }

    public ActionType getType()               { return type; }
    public int getAppointmentId()             { return appointmentId; }
    public int getPatientId()                 { return patientId; }
    public AppointmentSnapshot getPreState()  { return preState; }
    public AppointmentSnapshot getPostState() { return postState; }
    public LocalDateTime getTimestamp()       { return timestamp; }

    @Override
    public String toString() { return type + " " + Ids.appt(appointmentId); }
}
