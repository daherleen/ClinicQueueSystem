package clinicqueuesystem.service;

import clinicqueuesystem.ActionStack;
import clinicqueuesystem.ActionType;
import clinicqueuesystem.AppointmentAction;
import clinicqueuesystem.AppointmentBook;
import clinicqueuesystem.AppointmentService;
import clinicqueuesystem.AppointmentSnapshot;
import clinicqueuesystem.AppointmentStatus;
import clinicqueuesystem.ArrayActionStack;
import clinicqueuesystem.Ids;
import clinicqueuesystem.ds.PatientPriorityQueue;
import clinicqueuesystem.ds.QueueEntry;
import clinicqueuesystem.errors.DuplicateEntryException;
import clinicqueuesystem.errors.InvalidInputException;
import clinicqueuesystem.errors.InvalidOperationException;
import clinicqueuesystem.errors.NotFoundException;
import clinicqueuesystem.model.Patient;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Business logic layer: checks the clinic rules and calls the data structures.
 * The GUI only talks to this class. All data is kept in memory while the program runs
 * (as the assignment brief requires); closing the program clears it.
 */
public class ClinicSystem {

    public static final int HISTORY_CAPACITY = 10;
    public static final int FIRST_APPOINTMENT_ID = 1;

    private final Clock clock;                                                   // system clock; tests pass a fixed one
    private final Map<Integer, Patient> patients = new HashMap<>();              // patient records
    private final PatientPriorityQueue queue = new PatientPriorityQueue();       // complex ADT
    private final AppointmentBook appointmentBook = new AppointmentBook();       // Activity 2
    private final ActionStack history = new ArrayActionStack(HISTORY_CAPACITY);  // Activity 2
    private final AppointmentService appointments;
    private final List<Visit> visits = new ArrayList<>();                        // every visit, oldest first
    private final Map<Integer, Visit> activeVisit = new HashMap<>();             // patientId -> waiting or in-room visit
    private final List<CancelledAppointment> cancelled = new ArrayList<>();      // shown under the Cancelled filter
    private int nextVisitNo = 1;                                                 // never reset while the program runs
    private int nextAppointmentId = FIRST_APPOINTMENT_ID;                        // internal ID, never reused
    private final java.util.Set<Integer> usedAppointmentIds = new java.util.HashSet<>();   // every ID booked so far
    private Integer currentPatientId = null;                                     // patient being examined
    private LocalDateTime currentCalledAt = null;
    private LocalDate workDate;                                                  // current (or last) work day
    private boolean dayEnded = false;

    public ClinicSystem() { this(Clock.systemDefaultZone()); }

    public ClinicSystem(Clock clock) {
        this.clock = clock;
        this.workDate = LocalDate.now(clock);
        this.appointments = new AppointmentService(appointmentBook, history, clock);
        queue.setClock(clock);
        queue.setTraceEnabled(true);   // the Algorithm Visualizer shows the real operations
    }

    static String pid(int id) { return "P" + id; }

    public LocalDateTime now() { return LocalDateTime.now(clock); }
    public LocalDate today()   { return LocalDate.now(clock); }

    // ---------------------------------------------------------------- patient records

    public Patient registerPatient(int id, String name) {
        if (id <= 0) throw new InvalidInputException("Patient ID must be a positive number");
        String clean = Validator.parseName(name);
        if (patients.containsKey(id)) throw new DuplicateEntryException(pid(id) + " is already registered");
        if (idUsedByEarlierPatient(id))
            throw new DuplicateEntryException(pid(id) + " belongs to an earlier patient's visit records; choose another ID");
        Patient p = new Patient(id, clean);
        patients.put(id, p);
        return p;
    }

    /** A Patient ID stays with one person: an ID that appears in past visits or cancellations is not given again. */
    private boolean idUsedByEarlierPatient(int id) {
        for (Visit v : visits) if (v.getPatientId() == id) return true;
        for (CancelledAppointment c : cancelled) if (c.getAppointment().getPatientId() == id) return true;
        return false;
    }

    public Patient updatePatient(int id, String newName) {
        Patient p = findPatient(id);
        p.setName(Validator.parseName(newName));
        return p;
    }

    public Patient findPatient(int id) {
        Patient p = patients.get(id);
        if (p == null) throw new NotFoundException(pid(id) + " is not registered");
        return p;
    }

    public boolean isRegistered(int id) { return patients.containsKey(id); }

    /** Deletes a patient record only when nothing else refers to it (queue, appointments, undo history). */
    public Patient deletePatient(int id) {
        Patient p = findPatient(id);
        String reason = deleteBlockedReason(id);
        if (reason != null) throw new InvalidOperationException(pid(id) + " cannot be deleted: " + reason);
        patients.remove(id);
        return p;
    }

    /** Why a patient cannot be deleted, or null if deleting is allowed. */
    public String deleteBlockedReason(int id) {
        if (currentPatientId != null && currentPatientId == id) return "the patient is in consultation";
        if (queue.contains(id)) return "the patient is waiting in the queue";
        int booked = 0, other = 0;
        for (AppointmentSnapshot a : appointmentBook.view())
            if (a.getPatientId() == id) { if (a.getStatus() == AppointmentStatus.BOOKED) booked++; else other++; }
        if (booked > 0) return "the patient has " + booked + (booked == 1 ? " booked appointment" : " booked appointments");
        if (other > 0) return "the patient has appointment records (completed or no-show)";
        for (AppointmentAction a : historyNewestFirst())
            if (a.getPatientId() == id) return "Undo history holds a change to " + Ids.appt(a.getAppointmentId()) + " that could restore it";
        return null;
    }

    public int appointmentCountFor(int patientId) {
        int n = 0;
        for (AppointmentSnapshot a : appointmentBook.view())
            if (a.getPatientId() == patientId && a.getStatus() == AppointmentStatus.BOOKED) n++;
        return n;
    }

    /** Number of visits recorded for a patient since the program started (completed, left or in progress). */
    public int visitCount(int patientId) {
        int n = 0;
        for (Visit v : visits) if (v.getPatientId() == patientId) n++;
        return n;
    }

    /** Records sorted by ID for display. */
    public Collection<Patient> allPatients() {
        return Collections.unmodifiableCollection(new TreeMap<>(patients).values());
    }

    // ---------------------------------------------------------------- work day

    /**
     * A new calendar day starts a new work day once the previous one has no patients left: the queue is empty,
     * so arrival order restarts at 1. Patients still present after midnight are never removed automatically.
     */
    private void startNewDayIfDue() {
        LocalDate t = today();
        if (workDate.isBefore(t) && queue.isEmpty() && currentPatientId == null) {
            workDate = t;
            dayEnded = false;
            queue.resetArrivalOrder();
        }
    }

    /** Date of the current work day (or the last one, if it has not finished). */
    public LocalDate workDate() { startNewDayIfDue(); return workDate; }

    /** True once today's work day has been ended with End Work Day. */
    public boolean isDayEnded() { startNewDayIfDue(); return dayEnded; }

    /** Why patients can't join the queue now (Friday, before 08:00, from 15:00), or null when reception is open. */
    public String receptionClosedReason() {
        LocalDateTime t = now();
        startNewDayIfDue();
        if (workDate.isBefore(t.toLocalDate())) return "patients of " + workDate + " are still being served";
        if (!ClinicHours.isWorkingDay(t.toLocalDate())) return "the clinic is closed on Fridays";
        if (t.toLocalTime().isBefore(ClinicHours.OPENING)) return "patients are received from 08:00";
        if (!t.toLocalTime().isBefore(ClinicHours.CLOSING)) return "patients are received until 15:00";
        return null;
    }

    /** True on Friday, the weekly holiday. */
    public boolean isHoliday() { return !ClinicHours.isWorkingDay(today()); }

    /** True after the official closing time (15:00) while the work day is still running. */
    public boolean isAfterHours() { return !isDayEnded() && !now().toLocalTime().isBefore(ClinicHours.CLOSING); }

    /** Why the work day cannot be ended yet, or null if it can. */
    public String endDayBlockedReason() {
        startNewDayIfDue();
        if (dayEnded) return "the work day of " + workDate + " has already ended";
        if (workDate.equals(today()) && !ClinicHours.isWorkingDay(today()))
            return "Friday is the weekly holiday, so there is no work day to end";
        if (workDate.equals(today()) && now().toLocalTime().isBefore(ClinicHours.CLOSING))
            return "the official work day ends at 15:00";
        if (currentPatientId != null) return pid(currentPatientId) + " is still in consultation";
        int waiting = waitingCount();
        if (waiting > 0) return waiting + (waiting == 1 ? " patient is" : " patients are") + " still waiting";
        return null;
    }

    /**
     * Ends the work day after the last consultation. Patients who did not come for their appointments are not in
     * the queue and do not stop the day from ending. Returns a short summary of the day.
     */
    public String endWorkDay() {
        String reason = endDayBlockedReason();
        if (reason != null) throw new InvalidOperationException("Can't end the work day: " + reason);
        dayEnded = true;
        DaySummary d = daySummary();
        return "Work day " + workDate + " ended: " + d.completed + " completed, " + d.left + " left, "
                + d.noShow + " no-show, " + d.unattended + " unattended appointment" + (d.unattended == 1 ? "" : "s");
    }

    /** Counts for one work day. Each case is counted once, in one group only. */
    public static final class DaySummary {
        public final int completed, left, noShow, unattended;
        DaySummary(int completed, int left, int noShow, int unattended) {
            this.completed = completed; this.left = left; this.noShow = noShow; this.unattended = unattended;
        }
    }

    /**
     * Completed: visits that finished the consultation. Left: visits where the patient came and left before being
     * called (even if the appointment is still Booked). No-show: appointments of the day recorded as No-show.
     * Unattended: appointments of the day still Booked whose patient did not come and that are not yet marked No-show.
     */
    public DaySummary daySummary() {
        LocalDate day = workDate();
        int completed = 0, left = 0, noShow = 0, unattended = 0;
        for (Visit v : visits) if (v.getWorkDate().equals(day)) {
            if (v.getStatus() == VisitStatus.COMPLETED) completed++;
            else if (v.getStatus() == VisitStatus.LEFT) left++;
        }
        for (AppointmentSnapshot a : appointmentBook.view()) {
            if (!a.getDate().equals(day)) continue;
            if (a.getStatus() == AppointmentStatus.NO_SHOW) noShow++;
            else if (a.getStatus() == AppointmentStatus.BOOKED && !patientArrivedFor(a.getAppointmentId())) unattended++;
        }
        return new DaySummary(completed, left, noShow, unattended);
    }

    // ---------------------------------------------------------------- waiting queue and visits

    public QueueEntry addToQueue(int id, int priority) {
        Patient p = findPatient(id);                      // must be registered first
        startNewDayIfDue();
        if (dayEnded)
            throw new InvalidOperationException(pid(id) + " can't join: today's work day has ended");
        String closed = receptionClosedReason();
        if (closed != null) throw new InvalidOperationException(pid(id) + " can't join the queue: " + closed);
        if (workDate.isBefore(today()))       // patients of an earlier day are still waiting or being examined
            throw new InvalidOperationException(pid(id) + " can't join yet: patients of " + workDate + " are still being served");
        if (currentPatientId != null && currentPatientId == id)
            throw new DuplicateEntryException(pid(id) + " is in consultation now");
        QueueEntry e = queue.enqueue(p, priority);        // duplicate and priority checks inside the ADT
        AppointmentSnapshot appt = todaysAppointmentFor(id);
        Visit v = new Visit(nextVisitNo++, id, priority, e.getArrivalOrder(), now(), workDate,
                appt == null ? null : appt.getAppointmentId(),
                appt == null ? null : appt.getDate(), appt == null ? null : appt.getTime());
        visits.add(v);
        activeVisit.put(id, v);
        return e;
    }

    /** Earliest booked appointment today for this patient that no visit is using yet (links attendance to it). */
    private AppointmentSnapshot todaysAppointmentFor(int patientId) {
        AppointmentSnapshot best = null;
        for (AppointmentSnapshot a : appointmentBook.view()) {
            if (a.getPatientId() != patientId || a.getStatus() != AppointmentStatus.BOOKED) continue;
            if (!a.getDate().equals(today()) || visitForAppointment(a.getAppointmentId()) != null) continue;   // Left visits don't count
            if (best == null || a.getTime().isBefore(best.getTime())) best = a;
        }
        return best;
    }

    /** True if a visit was made for the appointment at the date and time it has now (not for an earlier time). */
    private static boolean sameOccurrence(Visit v, AppointmentSnapshot a) {
        return v.getAppointmentId() != null && v.getAppointmentId() == a.getAppointmentId()
                && v.getPatientId() == a.getPatientId()
                && a.getDate().equals(v.getAppointmentDate()) && a.getTime().equals(v.getAppointmentTime());
    }

    /**
     * The visit that is using an appointment (waiting, in consultation or completed), or null.
     * A visit that ended as Left releases the appointment, so the patient's next visit can attend it.
     */
    public Visit visitForAppointment(int appointmentId) {
        AppointmentSnapshot a = appointmentBook.find(appointmentId);
        if (a == null) return null;
        for (Visit v : visitsNewestFirst())
            if (v.getStatus() != VisitStatus.LEFT && sameOccurrence(v, a)) return v;
        return null;
    }

    /**
     * True if the patient came for this appointment at its current date and time, even if the visit ended as Left.
     * After a reschedule the new time is a new occurrence: a Left visit at the old time does not count.
     */
    private boolean patientArrivedFor(int appointmentId) {
        AppointmentSnapshot a = appointmentBook.find(appointmentId);
        if (a == null) return false;
        for (Visit v : visits) if (sameOccurrence(v, a)) return true;
        return false;
    }

    /** The visit in progress (waiting or in consultation) that is linked to an appointment, or null. */
    public Visit activeVisitForAppointment(int appointmentId) {
        Visit v = visitForAppointment(appointmentId);
        return v != null && v.isActive() ? v : null;
    }

    /** Refuses changes to an appointment whose patient is waiting for it or being examined for it. */
    private void checkNotInProgress(int appointmentId, String change) {
        Visit v = activeVisitForAppointment(appointmentId);
        if (v != null)
            throw new InvalidOperationException("Can't " + change + " " + Ids.appt(appointmentId) + ": " + pid(v.getPatientId())
                    + (v.getStatus() == VisitStatus.IN_CONSULTATION ? " is in consultation for it" : " is waiting in the queue for it"));
    }

    public QueueEntry searchInQueue(int id) { return queue.search(id); }
    public boolean isInQueue(int id)        { return queue.contains(id); }
    public int heapPosition(int id)         { return queue.positionOf(id); }

    /** The patient who will be called next (not the one being examined). */
    public QueueEntry nextPatient() {
        if (queue.isEmpty()) throw new InvalidOperationException("The waiting queue is empty");
        QueueEntry next = currentPatientId == null ? queue.peek() : queue.peekExcluding(currentPatientId);
        if (next == null) throw new InvalidOperationException("No other patient is waiting");
        return next;
    }

    /** Calls the highest-priority patient; the patient stays in the heap until the examination ends. Works after 15:00 too. */
    public QueueEntry callNextPatient() {
        if (currentPatientId != null)
            throw new InvalidOperationException(pid(currentPatientId) + " is still in consultation; complete it first");
        QueueEntry next = queue.peek();                   // throws if the queue is empty
        currentPatientId = next.getPatientId();
        currentCalledAt = now();
        Visit v = activeVisit.get(currentPatientId);
        if (v != null) v.called(currentCalledAt);
        return next;
    }

    /** Ends the current examination and removes exactly that patient from the heap. */
    public QueueEntry completeConsultation() {
        if (currentPatientId == null) throw new InvalidOperationException("No patient is in consultation");
        int id = currentPatientId;
        QueueEntry done = queue.remove(id);               // by ID, so a new urgent arrival is not removed by mistake
        Visit v = activeVisit.remove(id);
        if (v != null) {
            v.end(VisitStatus.COMPLETED, done.getPatient().getName(), now());   // name snapshot
            AppointmentSnapshot linked = v.getAppointmentId() == null ? null : appointmentBook.find(v.getAppointmentId());
            if (linked != null && sameOccurrence(v, linked))                    // never another patient's or another time's
                appointments.markCompleted(linked.getAppointmentId());
        }
        currentPatientId = null;
        currentCalledAt = null;
        return done;
    }

    /** A waiting patient leaves before being called: removed from the queue, record and visit log kept. */
    public QueueEntry leaveQueue(int id) {
        if (currentPatientId != null && currentPatientId == id)
            throw new InvalidOperationException(pid(id) + " is in consultation; use Complete Consultation");
        QueueEntry left = queue.remove(id);               // NotFoundException if not waiting
        Visit v = activeVisit.remove(id);
        if (v != null) v.end(VisitStatus.LEFT, left.getPatient().getName(), now());
        return left;
    }

    /** Older name kept for the Activity 3 tests. */
    public QueueEntry removeFromQueue(int id) { return leaveQueue(id); }

    public LocalDateTime currentCalledAt()   { return currentCalledAt; }
    public LocalDateTime joinedAt(int id)    { Visit v = activeVisit.get(id); return v == null ? null : v.getJoinedAt(); }
    public Visit activeVisitOf(int id)       { return activeVisit.get(id); }

    /** All visits, newest first. */
    public List<Visit> visitsNewestFirst() {
        List<Visit> list = new ArrayList<>(visits);
        Collections.reverse(list);
        return list;
    }

    /** Visits of the current work day only, newest first (empty when a new day has started). */
    public List<Visit> todaysVisits() {
        LocalDate day = workDate();
        List<Visit> list = new ArrayList<>();
        for (Visit v : visitsNewestFirst()) if (v.getWorkDate().equals(day)) list.add(v);
        return list;
    }

    /** Completed visits, newest first. */
    public List<Visit> completedVisits() {
        List<Visit> list = new ArrayList<>();
        for (Visit v : visitsNewestFirst()) if (v.getStatus() == VisitStatus.COMPLETED) list.add(v);
        return list;
    }

    /** Latest visit of a patient in the current work day, or null. */
    public Visit latestVisitToday(int id) {
        for (Visit v : todaysVisits()) if (v.getPatientId() == id) return v;
        return null;
    }

    /** Name shown for a visit: the live name while active, the snapshot after it ended. */
    public String visitName(Visit v) {
        if (!v.isActive() && v.getNameSnapshot() != null) return v.getNameSnapshot();
        Patient p = patients.get(v.getPatientId());
        return p != null ? p.getName() : v.getNameSnapshot() == null ? "\u2014" : v.getNameSnapshot();
    }

    /** What completing the current consultation would do to the heap, without doing it (null if nobody is examined). */
    public String previewCompleteConsultation() {
        return currentPatientId == null ? null : queue.previewRemove(currentPatientId);
    }

    public QueueEntry currentPatient() {
        return currentPatientId == null ? null : queue.search(currentPatientId);
    }

    public List<QueueEntry> queueInServiceOrder() { return queue.displayQueue(); }

    /** Service order for display: the patient in consultation pinned first, then the waiting patients. The heap is not changed. */
    public List<QueueEntry> queueForDisplay() {
        List<QueueEntry> order = new ArrayList<>(queue.displayQueue());
        if (currentPatientId != null) {
            for (int i = 0; i < order.size(); i++)
                if (order.get(i).getPatientId() == currentPatientId) { order.add(0, order.remove(i)); break; }
        }
        return order;
    }

    public List<QueueEntry> heapArray()           { return queue.heapArray(); }
    public int waitingCount() { return queue.size() - (currentPatientId == null ? 0 : 1); }
    public PatientPriorityQueue queueAdt()        { return queue; }

    // ---------------------------------------------------------------- appointments (Activity 2 service)

    /** Checks the clinic's booking rules for a new date and time: working hours, 15-minute slots, not in the past. */
    public void checkBookableSlot(LocalDate date, LocalTime time) {
        if (date == null || time == null) throw new InvalidInputException("Date and time are required");
        if (time.getSecond() != 0 || time.getNano() != 0 || time.getMinute() % ClinicHours.SLOT_MINUTES != 0)
            throw new InvalidInputException("Use a " + ClinicHours.SLOT_MINUTES + "-minute slot, e.g. 09:00 or 09:15");
        if (time.isBefore(ClinicHours.OPENING) || time.isAfter(ClinicHours.LAST_BOOKING))
            throw new InvalidInputException("Booking hours are 08:00\u201314:30");
        if (!ClinicHours.isWorkingDay(date))
            throw new InvalidInputException("Closed on Fridays; choose Saturday\u2013Thursday");
        if (!LocalDateTime.of(date, time).isAfter(now()))
            throw new InvalidInputException("This date and time has already passed");
    }

    /** Books a new appointment; the system gives it the next internal Appointment ID. */
    public boolean bookAppointment(int patientId, LocalDate date, LocalTime time) {
        return bookAppointment(nextAppointmentId, patientId, date, time);
    }

    /** Books with a given internal ID (used by the Activity 3 tests). An ID is never used twice. */
    public boolean bookAppointment(int appointmentId, int patientId, LocalDate date, LocalTime time) {
        if (appointmentId <= 0) throw new InvalidInputException("Appointment ID must be a positive number");
        findPatient(patientId);                           // an appointment needs a registered patient
        checkBookableSlot(date, time);
        if (appointmentIdUsedBefore(appointmentId))
            return fail(Ids.appt(appointmentId) + " was already used by an earlier booking");
        boolean ok = appointments.book(appointmentId, patientId, date, time);
        if (ok) {
            usedAppointmentIds.add(appointmentId);
            nextAppointmentId = Math.max(nextAppointmentId, appointmentId + 1);
        }
        return ok;
    }

    /**
     * An ID booked once is never given again, even after its booking was undone or cancelled, so a past visit
     * that kept the ID can never point at somebody else's appointment.
     */
    private boolean appointmentIdUsedBefore(int id) { return usedAppointmentIds.contains(id); }

    /** Next ID the system will give (shown next to the booking form). */
    public int nextAppointmentId() { return nextAppointmentId; }

    /** Keeps the same Appointment ID; the daily number follows the new date and time. */
    public boolean rescheduleAppointment(int appointmentId, LocalDate date, LocalTime time) {
        checkNotInProgress(appointmentId, "reschedule");
        AppointmentSnapshot a = appointmentBook.find(appointmentId);
        if (a != null && a.getStatus() == AppointmentStatus.BOOKED) checkBookableSlot(date, time);
        return appointments.reschedule(appointmentId, date, time);
    }

    public boolean cancelAppointment(int appointmentId) {
        checkNotInProgress(appointmentId, "cancel");
        AppointmentSnapshot before = appointmentBook.find(appointmentId);
        boolean ok = appointments.cancel(appointmentId);
        if (ok) cancelled.add(new CancelledAppointment(before, now()));
        return ok;
    }

    /**
     * Daily appointment number: 1, 2, 3 ... in time order among the appointments of the same date (cancelled ones
     * are not counted). It is worked out from the current list, so booking, rescheduling and cancelling renumber it.
     */
    public int dailyNumber(int appointmentId) {
        AppointmentSnapshot a = appointmentBook.find(appointmentId);
        if (a == null) return 0;
        int n = 1;
        for (AppointmentSnapshot o : appointmentBook.view())
            if (o.getAppointmentId() != appointmentId && o.getDate().equals(a.getDate())
                    && (o.getTime().isBefore(a.getTime())
                        || (o.getTime().equals(a.getTime()) && o.getAppointmentId() < appointmentId))) n++;
        return n;
    }

    /** Appointments of one date in daily order. */
    public List<AppointmentSnapshot> appointmentsOn(LocalDate date) {
        List<AppointmentSnapshot> list = new ArrayList<>();
        for (AppointmentSnapshot a : appointmentBook.view()) if (a.getDate().equals(date)) list.add(a);
        list.sort(Comparator.comparing(AppointmentSnapshot::getTime).thenComparingInt(AppointmentSnapshot::getAppointmentId));
        return list;
    }

    /** Why the patient cannot be marked as no-show yet, or null if allowed. */
    public String noShowBlockedReason(int appointmentId) {
        AppointmentSnapshot a = appointmentBook.find(appointmentId);
        if (a == null) return Ids.appt(appointmentId) + " not found";
        if (a.getStatus() != AppointmentStatus.BOOKED) return Ids.appt(appointmentId) + " is not booked";
        if (LocalDateTime.of(a.getDate(), a.getTime()).isAfter(now())) return "the appointment time has not come yet";
        if (visitForAppointment(appointmentId) != null) return "the patient has arrived for it";
        if (patientArrivedFor(appointmentId)) return "the patient came and left (visit recorded as Left), which is not a no-show";
        return null;
    }

    /** Patient did not attend: status becomes No-show; the patient is not added to the queue. Undoable. */
    public boolean markNoShow(int appointmentId) {
        String reason = noShowBlockedReason(appointmentId);
        if (reason != null) throw new InvalidOperationException("Can't mark " + Ids.appt(appointmentId) + " as no-show: " + reason);
        return appointments.markNoShow(appointmentId);
    }

    /**
     * Undoing a reschedule or a cancellation would book the old date and time again. Once that time has passed,
     * it is the same as booking in the past, so the action has expired.
     */
    private String pastRestoreReason(AppointmentAction a) {
        if (a == null || (a.getType() != ActionType.RESCHEDULE && a.getType() != ActionType.CANCEL)) return null;
        AppointmentSnapshot pre = a.getPreState();
        if (LocalDateTime.of(pre.getDate(), pre.getTime()).isAfter(now())) return null;
        return "the original time of " + Ids.appt(a.getAppointmentId()) + " (" + pre.getDate() + " " + pre.getTime() + ") has passed";
    }

    public boolean undoLastAction() {
        AppointmentAction top = history.isEmpty() ? null : history.peek();
        if (top != null) checkNotInProgress(top.getAppointmentId(), "undo the change to");
        String past = pastRestoreReason(top);
        if (past != null) return fail("can't undo " + top + ": " + past);
        boolean ok = appointments.undoLastAction();
        if (ok && top.getType() == ActionType.CANCEL)     // the appointment is active again
            cancelled.removeIf(c -> c.getAppointment().getAppointmentId() == top.getAppointmentId());
        return ok;
    }

    /** Why the top action is locked for now (its appointment's visit is in progress), or null. Not the same as expired. */
    public String topLockedReason() {
        if (history.isEmpty()) return null;
        Visit v = activeVisitForAppointment(history.peek().getAppointmentId());
        if (v == null) return null;
        return pid(v.getPatientId()) + (v.getStatus() == VisitStatus.IN_CONSULTATION ? " is in consultation" : " is waiting in the queue")
                + " for " + Ids.appt(history.peek().getAppointmentId());
    }

    /** True if the top action can still be undone; false when it has expired (or the stack is empty). */
    public boolean canUndoTop() {
        return appointments.canUndoTop() && pastRestoreReason(history.peek()) == null;
    }

    /** Why the top action can't be undone any more, or null. */
    public String topExpiredReason() {
        if (history.isEmpty() || canUndoTop()) return null;
        AppointmentAction top = history.peek();
        String past = pastRestoreReason(top);
        if (past != null) return past;
        AppointmentSnapshot now = appointmentBook.find(top.getAppointmentId());
        if (now == null) return Ids.appt(top.getAppointmentId()) + " no longer exists";
        if (now.getStatus() == AppointmentStatus.COMPLETED) return Ids.appt(top.getAppointmentId()) + " was completed in a consultation";
        if (now.getStatus() == AppointmentStatus.NO_SHOW && top.getType() != ActionType.NO_SHOW)
            return Ids.appt(top.getAppointmentId()) + " was marked as no-show";
        return "the time slot or appointment has changed since";
    }

    /** Removes the top action only if it has expired; keeps LIFO order and frees one place of the 10. */
    public boolean discardExpiredTop() {
        return appointments.discardExpiredTop(!history.isEmpty() && pastRestoreReason(history.peek()) != null);
    }

    private String lastFailure;
    private boolean fail(String m) { lastFailure = "FAILURE: " + m; return false; }

    public String lastAppointmentMessage() {
        if (lastFailure != null) { String m = lastFailure; lastFailure = null; return m; }
        return appointments.getLastMessage();
    }

    public List<AppointmentSnapshot> allAppointments()  { return appointmentBook.view(); }
    public List<CancelledAppointment> cancelledAppointments() { return Collections.unmodifiableList(cancelled); }
    public AppointmentSnapshot findAppointment(int id)  { return appointmentBook.find(id); }
    public int historySize()                            { return appointments.historySize(); }

    /** Actions in the undo history, newest first, read through the ActionStack interface and restored unchanged. */
    public List<AppointmentAction> historyNewestFirst() {
        ArrayDeque<AppointmentAction> tmp = new ArrayDeque<>();
        List<AppointmentAction> list = new ArrayList<>();
        while (!history.isEmpty()) { AppointmentAction a = history.pop(); list.add(a); tmp.push(a); }
        while (!tmp.isEmpty()) history.push(tmp.pop());
        return list;
    }

    // ---------------------------------------------------------------- dashboard figures

    public int patientCount()     { return patients.size(); }
    public int appointmentCount() { return appointmentBook.view().size(); }
    public int upcomingAppointments() {
        LocalDateTime t = now();
        int n = 0;
        for (AppointmentSnapshot a : appointmentBook.view())
            if (a.getStatus() == AppointmentStatus.BOOKED && LocalDateTime.of(a.getDate(), a.getTime()).isAfter(t)) n++;
        return n;
    }

    /** Appointments of today (any status except cancelled). */
    public int todaysAppointmentCount() { return appointmentsOn(today()).size(); }

    /** Today's appointments that are still booked (the patient has not been seen or marked as no-show). */
    public int todaysBookedCount() {
        int n = 0;
        for (AppointmentSnapshot a : appointmentsOn(today())) if (a.getStatus() == AppointmentStatus.BOOKED) n++;
        return n;
    }

    /** Latest recorded change to an appointment (from the undo history), or null if none is stored. */
    public AppointmentAction lastChangeFor(int appointmentId) {
        for (AppointmentAction a : historyNewestFirst()) if (a.getAppointmentId() == appointmentId) return a;
        return null;
    }

    public boolean isRescheduled(AppointmentAction a) { return a != null && a.getType() == ActionType.RESCHEDULE; }

    public long urgentWaiting() {
        return queue.heapArray().stream().filter(e -> e.isUrgent()
                && (currentPatientId == null || e.getPatientId() != currentPatientId)).count();
    }
}
