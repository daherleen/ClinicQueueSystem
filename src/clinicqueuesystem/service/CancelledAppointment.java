package clinicqueuesystem.service;

import clinicqueuesystem.AppointmentSnapshot;
import java.time.LocalDateTime;

/** A cancelled appointment kept for display. The A2 book still removes it, so Undo works as before. */
public final class CancelledAppointment {
    private final AppointmentSnapshot appointment;
    private final LocalDateTime cancelledAt;
    public CancelledAppointment(AppointmentSnapshot appointment, LocalDateTime cancelledAt) {
        this.appointment = appointment; this.cancelledAt = cancelledAt;
    }
    public AppointmentSnapshot getAppointment() { return appointment; }
    public LocalDateTime getCancelledAt()       { return cancelledAt; }
}
