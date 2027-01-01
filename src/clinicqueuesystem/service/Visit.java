package clinicqueuesystem.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * One visit: a patient joins the queue, is called and completed, or leaves.
 * When the visit ends, the patient's name is copied (snapshot), so renaming the patient later
 * does not change past visits.
 */
public final class Visit {

    private final int visitNo;
    private final int patientId;
    private final int priority;
    private final long arrivalOrder;
    private final LocalDateTime joinedAt;
    private final Integer appointmentId;     // booked appointment linked to this visit, or null
    private final LocalDate appointmentDate; // date and time the appointment had when the patient arrived,
    private final LocalTime appointmentTime; // so a later reschedule is a new occurrence of the same ID
    private final LocalDate workDate;        // the work day the visit belongs to
    private String nameSnapshot;             // set when the visit ends
    private LocalDateTime calledAt, endedAt;
    private VisitStatus status;

    Visit(int visitNo, int patientId, int priority, long arrivalOrder, LocalDateTime joinedAt, LocalDate workDate,
          Integer appointmentId, LocalDate appointmentDate, LocalTime appointmentTime) {
        this.visitNo = visitNo; this.patientId = patientId; this.priority = priority; this.arrivalOrder = arrivalOrder;
        this.joinedAt = joinedAt; this.workDate = workDate;
        this.appointmentId = appointmentId; this.appointmentDate = appointmentDate; this.appointmentTime = appointmentTime;
        this.status = VisitStatus.WAITING;
    }

    void called(LocalDateTime t)                    { calledAt = t; status = VisitStatus.IN_CONSULTATION; }
    void end(VisitStatus s, String name, LocalDateTime t) { status = s; nameSnapshot = name; endedAt = t; }

    public int getVisitNo()               { return visitNo; }
    public String getVisitId()            { return clinicqueuesystem.Ids.visit(visitNo); }
    public int getPatientId()             { return patientId; }
    public int getPriority()              { return priority; }
    public boolean isUrgent()             { return priority == 1; }
    public long getArrivalOrder()         { return arrivalOrder; }
    public LocalDateTime getJoinedAt()    { return joinedAt; }
    public Integer getAppointmentId()     { return appointmentId; }
    public LocalDate getAppointmentDate() { return appointmentDate; }
    public LocalTime getAppointmentTime() { return appointmentTime; }
    public LocalDate getWorkDate()        { return workDate; }
    public String getNameSnapshot()       { return nameSnapshot; }
    public LocalDateTime getCalledAt()    { return calledAt; }
    public LocalDateTime getEndedAt()     { return endedAt; }
    public VisitStatus getStatus()        { return status; }
    public boolean isActive()             { return status == VisitStatus.WAITING || status == VisitStatus.IN_CONSULTATION; }
}
