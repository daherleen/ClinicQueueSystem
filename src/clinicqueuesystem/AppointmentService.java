package clinicqueuesystem;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Reception-desk service: changes appointments and records each change for undo. */
public class AppointmentService {

    private final AppointmentBook book;
    private final ActionStack history;         // any ActionStack implementation
    private final java.time.Clock clock;       // time written into each history record
    private String lastMessage = "";

    public AppointmentService(AppointmentBook book, ActionStack history) {
        this(book, history, java.time.Clock.systemDefaultZone());
    }

    public AppointmentService(AppointmentBook book, ActionStack history, java.time.Clock clock) {
        this.book = book;
        this.history = history;
        this.clock = clock;
    }

    public boolean book(int id, int patientId, LocalDate date, LocalTime time) {
        if (book.find(id) != null)               return fail(Ids.appt(id) + " already exists");
        if (book.isSlotTaken(date, time, id))    return fail("slot " + time + " is taken");
        AppointmentSnapshot post = new AppointmentSnapshot(id, patientId, date, time, AppointmentStatus.BOOKED);
        return applyAndRecord(new AppointmentAction(ActionType.BOOK, null, post, LocalDateTime.now(clock)));
    }

    public boolean reschedule(int id, LocalDate date, LocalTime time) {
        AppointmentSnapshot pre = book.find(id);
        if (pre == null)                         return fail(Ids.appt(id) + " not found");
        if (pre.getStatus() != AppointmentStatus.BOOKED) return fail(Ids.appt(id) + " is not booked");
        if (book.isSlotTaken(date, time, id))    return fail("slot " + time + " is taken");
        return applyAndRecord(new AppointmentAction(ActionType.RESCHEDULE, pre,
                              pre.withSchedule(date, time), LocalDateTime.now(clock)));
    }

    public boolean cancel(int id) {
        AppointmentSnapshot pre = book.find(id);
        if (pre == null)                         return fail(Ids.appt(id) + " not found");
        if (pre.getStatus() != AppointmentStatus.BOOKED) return fail(Ids.appt(id) + " is not booked");
        return applyAndRecord(new AppointmentAction(ActionType.CANCEL, pre, null, LocalDateTime.now(clock)));
    }

    /** Patient did not attend: BOOKED -> NO_SHOW, recorded so it can be undone. */
    public boolean markNoShow(int id) {
        AppointmentSnapshot pre = book.find(id);
        if (pre == null)                         return fail(Ids.appt(id) + " not found");
        if (pre.getStatus() != AppointmentStatus.BOOKED) return fail(Ids.appt(id) + " is not booked");
        return applyAndRecord(new AppointmentAction(ActionType.NO_SHOW, pre,
                              pre.withStatus(AppointmentStatus.NO_SHOW), LocalDateTime.now(clock)));
    }

    /** The linked visit ended: BOOKED -> COMPLETED. A clinical event, so it is not an undoable desk action. */
    public boolean markCompleted(int id) {
        AppointmentSnapshot pre = book.find(id);
        if (pre == null || pre.getStatus() != AppointmentStatus.BOOKED) return false;
        book.replace(pre.withStatus(AppointmentStatus.COMPLETED));
        return true;
    }

    // The change and its history record succeed together, or nothing changes.
    private boolean applyAndRecord(AppointmentAction action) {
        if (history.isFull()) return fail("history full, change rejected");
        apply(action.getPreState(), action.getPostState());
        try {
            history.push(action);
        } catch (RuntimeException e) {
            apply(action.getPostState(), action.getPreState());   // roll back the change
            return fail("could not record action: " + e.getMessage());
        }
        return ok(action + " done");
    }

    /** Undo: peek first, reverse the action, and pop ONLY if the reversal succeeded. */
    public boolean undoLastAction() {
        if (history.isEmpty()) return fail("nothing to undo");
        AppointmentAction action = history.peek();
        if (!canRestore(action)) return fail("conflict, " + action + " kept");
        apply(action.getPostState(), action.getPreState());
        history.pop();
        return ok("undo " + action);
    }

    /** True if the action on top of the stack can still be reversed. */
    public boolean canUndoTop() { return !history.isEmpty() && canRestore(history.peek()); }

    /**
     * Removes the top action ONLY when it can no longer be reversed (for example the appointment was completed).
     * The stack stays LIFO: nothing below the top is touched, and the freed place counts toward the capacity of 10.
     */
    public boolean discardExpiredTop() { return discardExpiredTop(false); }

    /** Same, where the caller may add a clinic rule that also makes the top action expired (alsoExpired). */
    public boolean discardExpiredTop(boolean alsoExpired) {
        if (history.isEmpty()) return fail("nothing to remove");
        AppointmentAction top = history.peek();
        if (canRestore(top) && !alsoExpired) return fail(top + " can still be undone, so it is kept");
        history.pop();
        return ok("removed expired " + top);
    }

    // All checks happen BEFORE any change, so a failed undo changes nothing.
    private boolean canRestore(AppointmentAction a) {
        AppointmentSnapshot current = book.find(a.getAppointmentId());
        AppointmentSnapshot pre = a.getPreState(), post = a.getPostState();
        boolean currentMatches = (post == null)
                ? current == null
                : current != null
                  && current.getAppointmentId() == post.getAppointmentId()
                  && current.getPatientId() == post.getPatientId()
                  && current.getDate().equals(post.getDate())
                  && current.getTime().equals(post.getTime())
                  && current.getStatus() == post.getStatus();
        boolean slotFree = (pre == null)
                || !book.isSlotTaken(pre.getDate(), pre.getTime(), a.getAppointmentId());
        return currentMatches && slotFree;
    }

    // Replaces state 'from' with state 'to' in the appointment book.
    private void apply(AppointmentSnapshot from, AppointmentSnapshot to) {
        if (from == null)    book.add(to);
        else if (to == null) book.remove(from.getAppointmentId());
        else                 book.replace(to);
    }

    private boolean ok(String m)   { lastMessage = "SUCCESS: " + m; return true; }
    private boolean fail(String m) { lastMessage = "FAILURE: " + m; return false; }

    public String getLastMessage() { return lastMessage; }
    public int historySize()       { return history.size(); }
    public String historyTop()     { return history.isEmpty() ? "-" : history.peek().toString(); }
}
