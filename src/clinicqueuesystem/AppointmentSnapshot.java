package clinicqueuesystem;

import java.time.LocalDate;
import java.time.LocalTime;

/** Immutable copy of an appointment at one moment in time. */
public final class AppointmentSnapshot {

    private final int appointmentId;
    private final int patientId;
    private final LocalDate date;              // LocalDate and LocalTime are immutable
    private final LocalTime time;
    private final AppointmentStatus status;

    public AppointmentSnapshot(int appointmentId, int patientId, LocalDate date,
                               LocalTime time, AppointmentStatus status) {
        if (appointmentId <= 0 || patientId <= 0)
            throw new IllegalArgumentException("Appointment ID and patient ID must be positive");
        if (date == null || time == null || status == null)
            throw new IllegalArgumentException("Date, time and status are required");
        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.date = date;
        this.time = time;
        this.status = status;
    }

    /** Returns a NEW snapshot with another date/time; this object never changes. */
    public AppointmentSnapshot withSchedule(LocalDate newDate, LocalTime newTime) {
        return new AppointmentSnapshot(appointmentId, patientId, newDate, newTime, status);
    }

    /** Same appointment with another status (used for no-show and completed visits). */
    public AppointmentSnapshot withStatus(AppointmentStatus newStatus) {
        return new AppointmentSnapshot(appointmentId, patientId, date, time, newStatus);
    }

    public int getAppointmentId()        { return appointmentId; }
    public int getPatientId()            { return patientId; }
    public LocalDate getDate()           { return date; }
    public LocalTime getTime()           { return time; }
    public AppointmentStatus getStatus() { return status; }

    @Override
    public String toString() {
        return Ids.appt(appointmentId) + " P" + patientId + " " + date + " " + time + " " + status;
    }
}
