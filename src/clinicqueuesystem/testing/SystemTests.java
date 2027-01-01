package clinicqueuesystem.testing;

import clinicqueuesystem.AppointmentAction;
import clinicqueuesystem.Ids;
import clinicqueuesystem.ds.HeapOperation;
import clinicqueuesystem.ds.PatientPriorityQueue;
import clinicqueuesystem.model.Patient;
import clinicqueuesystem.ds.QueueEntry;
import clinicqueuesystem.service.ClinicSystem;
import clinicqueuesystem.service.Visit;
import clinicqueuesystem.service.VisitStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Automated tests TC34-TC102 for the in-memory clinic system: visits, Leave Queue, No-show, snapshots, delete rules,
 * trace and preview, undo states, clinic hours, the Friday holiday, daily numbering, and the start and end of the work day.
 * A TestClock sets "now", so the time rules give the same results on any day. Run QueueTests and StackTests for regression.
 */
public class SystemTests {

    static int passed = 0, total = 0;

    /** Sunday 10 January 2027: the test work day. */
    static final LocalDate DAY = LocalDate.of(2027, 1, 10), NEXT = DAY.plusDays(1), WEEK = DAY.plusDays(7);

    static void check(String id, String type, String test, String expected, String actual) {
        total++;
        boolean ok = expected.equals(actual);
        if (ok) passed++;
        System.out.printf("%-5s %-12s %-44s expected = %s%n", id, type, test, expected);
        System.out.printf("%-63s actual   = %-44s %s%n", "", actual, ok ? "PASS" : "FAIL");
    }

    static String error(Runnable r) {
        try { r.run(); return "no error"; }
        catch (RuntimeException e) { return e.getClass().getSimpleName(); }
    }

    static String ids(List<QueueEntry> list) {
        return list.stream().map(e -> String.valueOf(e.getPatientId())).collect(Collectors.joining(","));
    }

    static LocalTime t(int h, int m) { return LocalTime.of(h, m); }

    /** A clinic at 07:30 on DAY with six registered patients. */
    static ClinicSystem clinic(TestClock clock) {
        ClinicSystem c = new ClinicSystem(clock);
        String[] names = {"Ahmad Khalil", "Sara Haddad", "Omar Nasser", "Lina Saleh", "Yousef Odeh", "Rania Fares"};
        for (int i = 0; i < 6; i++) c.registerPatient(101 + i, names[i]);
        return c;
    }

    static TestClock at(int h, int m) { return new TestClock(DAY.atTime(h, m)); }

    static VisitStatus lastStatus(ClinicSystem c, int id) {
        Visit v = c.latestVisitToday(id);
        return v == null ? null : v.getStatus();
    }

    public static void main(String[] args) {
        System.out.println("--- Visits: Complete and Leave Queue ---");
        TestClock k1 = at(9, 0);
        ClinicSystem c = clinic(k1);
        c.addToQueue(101, 2); c.addToQueue(102, 2); c.addToQueue(103, 1);
        c.callNextPatient();                                   // 103 urgent
        c.completeConsultation();
        c.updatePatient(103, "Omar N. Nasser");
        Visit done = c.completedVisits().get(0);
        check("TC34", "Snapshot", "rename after completed visit", "visit Omar Nasser, record Omar N. Nasser",
              "visit " + c.visitName(done) + ", record " + c.findPatient(103).getName());
        c.leaveQueue(102);
        check("TC35", "Functional", "patient leaves the queue", "LEFT, order 101, size 1, index has 102 false, valid true",
              lastStatus(c, 102) + ", order " + ids(c.queueInServiceOrder()) + ", size " + c.queueAdt().size()
              + ", index has 102 " + c.queueAdt().contains(102) + ", valid " + c.queueAdt().isConsistent());
        c.callNextPatient();                                   // 101 in consultation
        check("TC36", "Negative", "leave while in consultation", "InvalidOperationException, size 1",
              error(() -> c.leaveQueue(101)) + ", size " + c.queueAdt().size());
        long before = c.queueAdt().arrivalCounter();
        QueueEntry again = c.addToQueue(102, 1);
        check("TC37", "Functional", "patient who left joins again", "new arrival true, WAITING, visits for 102: 2",
              "new arrival " + (again.getArrivalOrder() > before) + ", " + lastStatus(c, 102) + ", visits for 102: "
              + c.todaysVisits().stream().filter(v -> v.getPatientId() == 102).count());
        QueueEntry back = c.addToQueue(103, 2);
        check("TC38", "Functional", "completed patient starts a new visit", "103 in queue, completed visits 1",
              back.getPatientId() + " in queue, completed visits " + c.completedVisits().size());
        check("TC39", "Display", "consultation patient pinned first", "display 101,102,103, heap root 102",
              "display " + ids(c.queueForDisplay()) + ", heap root " + c.heapArray().get(0).getPatientId());

        System.out.println("--- Appointments: linked visit and No-show ---");
        TestClock k2 = at(7, 30);
        ClinicSystem a = clinic(k2);
        a.bookAppointment(1, 102, DAY, t(9, 0));
        a.bookAppointment(3, 105, DAY, t(8, 0));
        a.bookAppointment(2, 104, WEEK, t(9, 0));
        k2.set(DAY.atTime(8, 50));
        a.addToQueue(102, 2);
        Visit linked = a.activeVisitOf(102);
        a.callNextPatient();
        a.completeConsultation();
        check("TC40", "Integration", "attended appointment completed", "visit linked to A01, A01 COMPLETED",
              "visit linked to " + Ids.appt(linked.getAppointmentId()) + ", A01 " + a.findAppointment(1).getStatus());
        check("TC41", "Negative", "no-show before appointment time", "InvalidOperationException, BOOKED",
              error(() -> a.markNoShow(2)) + ", " + a.findAppointment(2).getStatus());
        a.markNoShow(3);                                     // 08:00 has passed and P105 did not come
        AppointmentAction top = a.historyNewestFirst().get(0);
        check("TC42", "Functional", "mark past appointment as no-show", "NO_SHOW, in queue false, top NO_SHOW",
              a.findAppointment(3).getStatus() + ", in queue " + a.isInQueue(105) + ", top " + top.getType());
        a.undoLastAction();
        check("TC43", "Undo", "undo no-show", "BOOKED, history 3",
              a.findAppointment(3).getStatus() + ", history " + a.historySize());
        a.bookAppointment(4, 106, DAY, t(9, 15));
        k2.set(DAY.atTime(9, 20));
        a.addToQueue(106, 2);
        check("TC44", "Negative", "no-show after the patient arrived", "InvalidOperationException, BOOKED",
              error(() -> a.markNoShow(4)) + ", " + a.findAppointment(4).getStatus());
        check("TC45", "Negative", "reschedule a completed appointment", "false",
              String.valueOf(a.rescheduleAppointment(1, WEEK, t(10, 0))));

        System.out.println("--- Deleting patients and Undo ---");
        ClinicSystem d = clinic(at(9, 0));
        d.addToQueue(101, 2);
        d.bookAppointment(1, 102, WEEK, t(9, 0));
        d.bookAppointment(2, 103, WEEK, t(9, 30));
        d.cancelAppointment(2);
        check("TC46", "Negative", "delete patient in queue / booked", "InvalidOperationException, InvalidOperationException",
              error(() -> d.deletePatient(101)) + ", " + error(() -> d.deletePatient(102)));
        check("TC47", "Undo", "delete blocked by cancel in undo stack", "InvalidOperationException, records 6",
              error(() -> d.deletePatient(103)) + ", records " + d.patientCount());
        d.undoLastAction();                                    // A02 restored
        check("TC48", "Undo", "undo cancel restores the appointment", "BOOKED, cancelled log 0",
              d.findAppointment(2).getStatus() + ", cancelled log " + d.cancelledAppointments().size());
        d.deletePatient(104);
        check("TC49", "Functional", "delete patient with no links", "records 5, 104 registered false",
              "records " + d.patientCount() + ", 104 registered " + d.isRegistered(104));
        d.cancelAppointment(1);
        check("TC50", "Negative", "reuse ID of a cancelled appointment", "false",
              String.valueOf(d.bookAppointment(1, 105, WEEK, t(11, 0))));

        System.out.println("--- Trace and preview (Algorithm Visualizer) ---");
        ClinicSystem tr = clinic(at(9, 0));
        tr.addToQueue(101, 2); tr.addToQueue(102, 2); tr.addToQueue(104, 2);
        tr.callNextPatient();
        tr.addToQueue(105, 1);
        HeapOperation op = tr.queueAdt().trace().get(0);
        check("TC51", "Trace", "trace of urgent enqueue", "enqueue(P105, Urgent), 2 swaps, root 105, changed has 0 true",
              op.getCall() + ", " + op.getSwaps() + " swaps, root " + tr.heapArray().get(0).getPatientId()
              + ", changed has 0 " + op.getChanged().contains(0));
        String heapBefore = ids(tr.heapArray());
        int traceBefore = tr.queueAdt().trace().size();
        String preview = tr.previewCompleteConsultation();
        check("TC52", "Preview", "preview does not change the heap", "same heap true, same trace true, removes 101 true",
              "same heap " + heapBefore.equals(ids(tr.heapArray())) + ", same trace " + (traceBefore == tr.queueAdt().trace().size())
              + ", removes 101 " + preview.startsWith("Removed [" + tr.heapPosition(101) + "]"));
        ClinicSystem big = new ClinicSystem(at(9, 0));
        for (int i = 1; i <= 9; i++) { big.registerPatient(i, "Patient " + i); big.addToQueue(i, i % 3 == 0 ? 1 : 2); }
        check("TC53", "Boundary", "heap grows past capacity 8", "size 9, capacity 16, valid true, first 3",
              "size " + big.queueAdt().size() + ", capacity " + big.queueAdt().capacity() + ", valid "
              + big.queueAdt().isConsistent() + ", first " + big.queueInServiceOrder().get(0).getPatientId());
        ClinicSystem empty = clinic(at(9, 0));
        check("TC54", "Boundary", "call / complete with empty queue", "InvalidOperationException, InvalidOperationException",
              error(empty::callNextPatient) + ", " + error(empty::completeConsultation));

        System.out.println("--- Undo states and linked appointments ---");
        TestClock k3 = at(7, 30);
        ClinicSystem e = clinic(k3);
        e.bookAppointment(1, 102, DAY, t(8, 0));
        k3.set(DAY.atTime(8, 0));
        e.addToQueue(102, 2);                                   // linked to A01
        e.callNextPatient();
        e.completeConsultation();                               // A01 COMPLETED -> its BOOK can't be undone
        boolean undone = e.undoLastAction();
        check("TC55", "Undo", "expired top action is not undone", "false, history 1, can undo top false, A01 COMPLETED",
              undone + ", history " + e.historySize() + ", can undo top " + e.canUndoTop() + ", A01 " + e.findAppointment(1).getStatus());
        boolean removed = e.discardExpiredTop();
        check("TC56", "Undo", "remove expired top keeps LIFO", "true, history 0, A01 COMPLETED",
              removed + ", history " + e.historySize() + ", A01 " + e.findAppointment(1).getStatus());
        e.bookAppointment(2, 103, WEEK, t(9, 0));
        check("TC57", "Negative", "remove a top action that can be undone", "false, history 1",
              e.discardExpiredTop() + ", history " + e.historySize());

        TestClock k4 = at(7, 30);
        ClinicSystem g = clinic(k4);
        g.bookAppointment(1, 104, DAY, t(8, 0));
        g.bookAppointment(2, 105, DAY, t(8, 15));
        k4.set(DAY.atTime(8, 0));
        g.addToQueue(105, 2);                                   // linked to A02 (top of the stack is BOOK A02)
        g.addToQueue(104, 2);                                   // linked to A01
        check("TC58", "Negative", "undo booking while patient waits for it", "InvalidOperationException, history 2, A02 BOOKED",
              error(g::undoLastAction) + ", history " + g.historySize() + ", A02 " + g.findAppointment(2).getStatus());
        check("TC59", "Negative", "cancel appointment of a waiting patient", "InvalidOperationException, A01 BOOKED",
              error(() -> g.cancelAppointment(1)) + ", A01 " + g.findAppointment(1).getStatus());
        g.callNextPatient();                                    // 105 in consultation
        check("TC60", "Negative", "reschedule during the consultation", "InvalidOperationException, A02 08:15",
              error(() -> g.rescheduleAppointment(2, WEEK, t(9, 0))) + ", A02 " + g.findAppointment(2).getTime());
        g.leaveQueue(104);
        g.addToQueue(104, 2);                                   // comes back: A01 is linked again
        Integer relinked = g.activeVisitOf(104).getAppointmentId();
        g.completeConsultation();
        g.callNextPatient();
        g.completeConsultation();
        check("TC61", "Integration", "patient leaves, returns, is seen", "linked A01, A01 COMPLETED",
              "linked " + Ids.appt(relinked) + ", A01 " + g.findAppointment(1).getStatus());

        TestClock k5 = at(7, 30);
        ClinicSystem f = clinic(k5);
        f.bookAppointment(1, 101, DAY, t(8, 0));
        for (int i = 1; i <= 9; i++) f.bookAppointment(1 + i, 102, WEEK, t(8, 0).plusMinutes(15L * i));
        k5.set(DAY.atTime(9, 0));
        boolean ns = f.markNoShow(1);
        check("TC62", "Boundary", "no-show when the undo stack is full", "false, history 10, A01 BOOKED",
              ns + ", history " + f.historySize() + ", A01 " + f.findAppointment(1).getStatus());

        TestClock k6 = at(7, 30);
        ClinicSystem h = clinic(k6);
        h.bookAppointment(1, 101, DAY, t(10, 0));
        h.bookAppointment(3, 103, WEEK, t(10, 0));
        k6.set(DAY.atTime(8, 0));
        h.rescheduleAppointment(1, NEXT, t(10, 0));          // DAY 10:00 is free again
        boolean freeAfterMove = h.bookAppointment(2, 102, DAY, t(10, 0));
        boolean bookedBlocks = h.bookAppointment(4, 104, WEEK, t(10, 0));
        check("TC63", "Functional", "only booked appointments hold a slot", "freed slot free true, booked slot free false",
              "freed slot free " + freeAfterMove + ", booked slot free " + bookedBlocks);

        TestClock k7 = at(7, 30);
        ClinicSystem l = clinic(k7);
        l.bookAppointment(101, DAY, t(8, 0));                   // automatic ID: A01
        k7.set(DAY.atTime(8, 0));
        l.addToQueue(101, 2);                                   // linked to A01
        l.leaveQueue(101);                                      // visit ends as Left
        boolean undoBook = l.undoLastAction();                  // booking undone: A01 no longer exists
        Visit leftVisit = l.visitsNewestFirst().get(0);
        l.bookAppointment(102, DAY, t(9, 0));
        check("TC64", "Undo", "undo booking linked to a Left visit", "true, visit LEFT keeps A01, next booking A02",
              undoBook + ", visit " + leftVisit.getStatus() + " keeps " + Ids.appt(leftVisit.getAppointmentId())
              + ", next booking " + Ids.appt(l.allAppointments().get(0).getAppointmentId()));

        TestClock k8 = at(7, 30);
        ClinicSystem o = clinic(k8);
        o.bookAppointment(1, 104, DAY, t(8, 0));
        k8.set(DAY.atTime(8, 0));
        o.addToQueue(104, 2);
        o.leaveQueue(104);                                      // came and left
        check("TC65", "Negative", "no-show after the patient came and left", "InvalidOperationException, A01 BOOKED",
              error(() -> o.markNoShow(1)) + ", A01 " + o.findAppointment(1).getStatus());

        TestClock k9 = at(7, 30);
        ClinicSystem q = clinic(k9);
        q.bookAppointment(1, 105, DAY, t(8, 0));
        k9.set(DAY.atTime(8, 0));
        q.addToQueue(105, 2);
        String lockedReason = q.topLockedReason();
        String expiredReason = q.topExpiredReason();
        q.leaveQueue(105);
        check("TC66", "Undo", "locked (temporary) is not expired", "locked true, expired false, after leaving locked false",
              "locked " + (lockedReason != null) + ", expired " + (expiredReason != null) + ", after leaving locked " + (q.topLockedReason() != null));

        System.out.println("--- Clinic hours and booking rules ---");
        ClinicSystem hr = clinic(at(7, 30));
        boolean first = hr.bookAppointment(101, DAY, t(8, 0));
        boolean last = hr.bookAppointment(102, DAY, t(14, 30));
        check("TC67", "Boundary", "book first and last slots 08:00 / 14:30", "true, true, appointments 2",
              first + ", " + last + ", appointments " + hr.appointmentCount());
        check("TC68", "Negative", "book 07:45, 14:45, 09:10", "InvalidInputException, InvalidInputException, InvalidInputException, appointments 2",
              error(() -> hr.bookAppointment(103, DAY, t(7, 45))) + ", " + error(() -> hr.bookAppointment(103, DAY, t(14, 45)))
              + ", " + error(() -> hr.bookAppointment(103, DAY, t(9, 10))) + ", appointments " + hr.appointmentCount());

        TestClock kp = at(11, 0);
        ClinicSystem past = clinic(kp);
        past.bookAppointment(104, DAY, t(12, 0));               // A01
        check("TC69", "Negative", "book or reschedule to a past date/time", "InvalidInputException, InvalidInputException, InvalidInputException, A01 12:00",
              error(() -> past.bookAppointment(101, DAY.minusDays(1), t(10, 0))) + ", "
              + error(() -> past.bookAppointment(101, DAY, t(10, 30))) + ", "
              + error(() -> past.rescheduleAppointment(1, DAY, t(9, 0))) + ", A01 " + past.findAppointment(1).getTime());

        ClinicSystem cl = clinic(at(7, 30));
        cl.bookAppointment(101, DAY, t(10, 0));                 // A01
        cl.bookAppointment(102, DAY, t(10, 15));                // A02
        boolean clashBook = cl.bookAppointment(103, DAY, t(10, 0));
        boolean clashMove = cl.rescheduleAppointment(2, DAY, t(10, 0));
        check("TC70", "Negative", "two appointments in one slot", "false, false, A02 10:15, appointments 2",
              clashBook + ", " + clashMove + ", A02 " + cl.findAppointment(2).getTime() + ", appointments " + cl.appointmentCount());

        System.out.println("--- Identifiers and daily numbering ---");
        ClinicSystem nb = clinic(at(7, 30));
        nb.bookAppointment(101, DAY, t(10, 0));                 // A01
        String n1 = "A01 #" + nb.dailyNumber(1);
        nb.bookAppointment(102, DAY, t(9, 0));                  // A02 is earlier, so it becomes #1
        String n2 = "A02 #" + nb.dailyNumber(2) + " A01 #" + nb.dailyNumber(1);
        nb.bookAppointment(103, NEXT, t(11, 0));                // A03, first of the next day
        nb.rescheduleAppointment(2, DAY, t(11, 0));           // A02 moves after A01
        String n3 = "A01 #" + nb.dailyNumber(1) + " A02 #" + nb.dailyNumber(2);
        nb.cancelAppointment(1);
        String n4 = "A02 #" + nb.dailyNumber(2) + " A03 #" + nb.dailyNumber(3);
        check("TC71", "Functional", "daily number follows time order", "A01 #1 | A02 #1 A01 #2 | A01 #1 A02 #2 | A02 #1 A03 #1",
              n1 + " | " + n2 + " | " + n3 + " | " + n4);

        ClinicSystem idc = clinic(at(7, 30));
        idc.bookAppointment(101, DAY, t(9, 0));                 // A01
        idc.bookAppointment(102, DAY, t(9, 15));                // A02
        idc.rescheduleAppointment(1, NEXT, t(8, 30));
        idc.undoLastAction();                                   // reschedule undone
        idc.undoLastAction();                                   // booking of A02 undone
        idc.bookAppointment(103, DAY, t(9, 30));
        check("TC72", "Functional", "Appointment ID kept and never reused", "A01 kept, new booking A03, A02 found false",
              (idc.findAppointment(1) != null ? "A01 kept" : "A01 lost") + ", new booking " + Ids.appt(idc.nextAppointmentId() - 1)
              + ", A02 found " + (idc.findAppointment(2) != null));

        System.out.println("--- Start and end of the work day ---");
        TestClock kd = at(14, 0);
        ClinicSystem day = clinic(kd);
        day.addToQueue(101, 2); day.addToQueue(102, 1);
        kd.set(DAY.atTime(15, 10));
        String endWaiting = error(day::endWorkDay);
        day.callNextPatient();                                  // 102
        day.leaveQueue(101);
        String endInRoom = error(day::endWorkDay);
        check("TC73", "Negative", "end day with patients waiting / in room", "InvalidOperationException, InvalidOperationException, ended false",
              endWaiting + ", " + endInRoom + ", ended " + day.isDayEnded());
        day.completeConsultation();
        day.endWorkDay();
        String sameDay = error(() -> day.addToQueue(103, 2));
        check("TC74", "Functional", "end day, then join on the same day", "ended true, InvalidOperationException, queue 0",
              "ended " + day.isDayEnded() + ", " + sameDay + ", queue " + day.queueAdt().size());
        kd.set(NEXT.atTime(8, 5));
        QueueEntry firstTomorrow = day.addToQueue(103, 2);
        QueueEntry secondTomorrow = day.addToQueue(104, 2);
        check("TC75", "Functional", "arrival order restarts on a new day", "arrival 1, 2, visit V03, ended false, work day " + NEXT,
              "arrival " + firstTomorrow.getArrivalOrder() + ", " + secondTomorrow.getArrivalOrder() + ", visit "
              + day.activeVisitOf(103).getVisitId() + ", ended " + day.isDayEnded() + ", work day " + day.workDate());
        check("TC76", "Functional", "Today's visits shows only the new day", "today 2, all visits 4",
              "today " + day.todaysVisits().size() + ", all visits " + day.visitsNewestFirst().size());

        TestClock ka = at(14, 40);
        ClinicSystem after = clinic(ka);
        after.addToQueue(101, 2); after.addToQueue(102, 2); after.addToQueue(103, 2);
        ka.set(DAY.atTime(15, 20));                             // official hours are over
        after.callNextPatient();
        after.completeConsultation();
        after.callNextPatient();
        check("TC77", "Functional", "consultations continue after 15:00", "after hours true, completed 1, in room 102, queue 2",
              "after hours " + after.isAfterHours() + ", completed " + after.completedVisits().size()
              + ", in room " + after.currentPatient().getPatientId() + ", queue " + after.queueAdt().size());

        TestClock km = at(14, 0);
        ClinicSystem mid = clinic(km);
        mid.addToQueue(101, 2);
        km.set(NEXT.atTime(8, 5));                              // still waiting the next morning
        check("TC78", "Boundary", "patients are never removed automatically", "queue 1, 101 waiting true, work day " + DAY,
              "queue " + mid.queueAdt().size() + ", 101 waiting " + mid.isInQueue(101) + ", work day " + mid.workDate());

        TestClock kn = at(7, 30);
        ClinicSystem nsd = clinic(kn);
        nsd.bookAppointment(105, DAY, t(9, 0));                 // P105 never comes
        kn.set(DAY.atTime(15, 30));
        String summary = nsd.endWorkDay();
        check("TC79", "Functional", "patients who did not come don't block the day", "ended true, queue 0, not attended 1",
              "ended " + nsd.isDayEnded() + ", queue " + nsd.queueAdt().size() + ", not attended "
              + (summary.contains("1 unattended appointment") ? 1 : 0));

        System.out.println("--- Linking appointments and visits ---");
        TestClock kr = at(7, 30);
        ClinicSystem rs = clinic(kr);
        rs.bookAppointment(101, DAY, t(9, 0));                  // A01
        kr.set(DAY.atTime(9, 0));
        rs.addToQueue(101, 2);                                  // arrives for the original time
        rs.leaveQueue(101);                                     // and leaves (visit kept as Left)
        String sameTime = error(() -> rs.markNoShow(1));
        rs.rescheduleAppointment(1, NEXT, t(10, 0));          // new time, same ID
        kr.set(NEXT.atTime(10, 30));                            // the patient does not come again
        boolean noShowNew = rs.markNoShow(1);
        check("TC80", "Integration", "no-show for the rescheduled time", "InvalidOperationException, true, A01 NO_SHOW, Left visit kept",
              sameTime + ", " + noShowNew + ", A01 " + rs.findAppointment(1).getStatus() + ", "
              + (rs.visitsNewestFirst().get(0).getStatus() == VisitStatus.LEFT ? "Left visit kept" : "visit lost"));

        TestClock ku = at(7, 30);
        ClinicSystem up = clinic(ku);
        up.bookAppointment(102, DAY, t(9, 0));                  // A01
        up.rescheduleAppointment(1, DAY, t(11, 0));
        ku.set(DAY.atTime(9, 30));                              // the original 09:00 has passed
        boolean undoMove = up.undoLastAction();
        String expired = up.topExpiredReason();
        boolean dropped = up.discardExpiredTop();
        check("TC81", "Undo", "undo reschedule after the old time passed", "false, expired true, removed true, A01 11:00",
              undoMove + ", expired " + (expired != null) + ", removed " + dropped + ", A01 " + up.findAppointment(1).getTime());

        System.out.println("--- Visit count and Patient IDs ---");
        TestClock kv = at(8, 0);
        ClinicSystem vc = clinic(kv);
        vc.addToQueue(101, 2); vc.leaveQueue(101);
        vc.addToQueue(101, 2); vc.callNextPatient(); vc.completeConsultation();
        vc.addToQueue(102, 2);
        check("TC82", "Functional", "visit count per patient", "P101 2, P102 1, P103 0",
              "P101 " + vc.visitCount(101) + ", P102 " + vc.visitCount(102) + ", P103 " + vc.visitCount(103));
        vc.deletePatient(101);                                  // no appointments: allowed
        check("TC83", "Negative", "ID of a deleted patient with visits", "DuplicateEntryException, 101 registered false",
              error(() -> vc.registerPatient(101, "Another Person")) + ", 101 registered " + vc.isRegistered(101));

        TestClock kl = at(7, 30);
        ClinicSystem lk = clinic(kl);
        lk.bookAppointment(103, DAY, t(8, 0));                  // A01
        kl.set(DAY.atTime(8, 0));
        lk.addToQueue(103, 2);
        lk.callNextPatient();
        lk.completeConsultation();
        check("TC84", "Integration", "completed consultation completes its own appointment", "linked A01, A01 COMPLETED, Visits 1",
              "linked " + Ids.appt(lk.completedVisits().get(0).getAppointmentId()) + ", A01 " + lk.findAppointment(1).getStatus()
              + ", Visits " + lk.visitCount(103));

        System.out.println("--- Working days, reception hours and end of day ---");
        LocalDate FRI = LocalDate.of(2027, 1, 15), SAT = FRI.plusDays(1), THU = FRI.minusDays(1);
        TestClock kf = new TestClock(THU.atTime(9, 0));
        ClinicSystem fr = clinic(kf);
        check("TC85", "Negative", "book an appointment on a Friday", "InvalidInputException, appointments 0",
              error(() -> fr.bookAppointment(101, FRI, t(10, 0))) + ", appointments " + fr.appointmentCount());
        fr.bookAppointment(102, SAT, t(9, 0));                  // A01 on Saturday
        check("TC86", "Negative", "reschedule an appointment to a Friday", "InvalidInputException, A01 " + SAT,
              error(() -> fr.rescheduleAppointment(1, FRI, t(9, 0))) + ", A01 " + fr.findAppointment(1).getDate());
        kf.set(FRI.atTime(10, 0));                               // booking made on the holiday itself
        boolean onFriday = fr.bookAppointment(103, SAT, t(10, 0));
        check("TC87", "Functional", "book on Friday for a Saturday appointment", "true, A02 " + SAT,
              onFriday + ", A02 " + fr.findAppointment(2).getDate());

        TestClock kq = at(7, 59);
        ClinicSystem rq = clinic(kq);
        String at759 = error(() -> rq.addToQueue(101, 2));
        check("TC88", "Boundary", "add to queue at 07:59", "InvalidOperationException, queue 0",
              at759 + ", queue " + rq.queueAdt().size());
        kq.set(DAY.atTime(8, 0));
        String at800 = error(() -> rq.addToQueue(101, 2));
        check("TC89", "Boundary", "add to queue at 08:00", "no error, queue 1", at800 + ", queue " + rq.queueAdt().size());
        kq.set(DAY.atTime(14, 59));
        String at1459 = error(() -> rq.addToQueue(102, 2));
        check("TC90", "Boundary", "add to queue at 14:59", "no error, queue 2", at1459 + ", queue " + rq.queueAdt().size());
        kq.set(DAY.atTime(15, 0));
        String at1500 = error(() -> rq.addToQueue(103, 2));
        check("TC91", "Boundary", "add to queue at 15:00", "InvalidOperationException, queue 2",
              at1500 + ", queue " + rq.queueAdt().size());
        ClinicSystem fq = clinic(new TestClock(FRI.atTime(10, 0)));
        check("TC92", "Negative", "add to queue on a Friday", "InvalidOperationException, queue 0",
              error(() -> fq.addToQueue(101, 2)) + ", queue " + fq.queueAdt().size());

        kq.set(DAY.atTime(15, 10));                              // 101 and 102 are still in the queue
        rq.callNextPatient(); rq.completeConsultation();
        rq.callNextPatient(); rq.completeConsultation();
        check("TC93", "Functional", "finish the queue after 15:00", "completed 2, queue 0",
              "completed " + rq.completedVisits().size() + ", queue " + rq.queueAdt().size());

        TestClock ke = at(9, 0);
        ClinicSystem ee = clinic(ke);
        String early = error(ee::endWorkDay);
        check("TC94", "Negative", "end the work day before 15:00", "InvalidOperationException, ended false",
              early + ", ended " + ee.isDayEnded());
        ee.addToQueue(101, 2);
        ke.set(DAY.atTime(15, 5));
        String withPatient = error(ee::endWorkDay);
        check("TC95", "Negative", "end the work day with a patient waiting", "InvalidOperationException, ended false",
              withPatient + ", ended " + ee.isDayEnded());
        ee.callNextPatient(); ee.completeConsultation();
        String ended = error(ee::endWorkDay);
        check("TC96", "Functional", "end the work day after 15:00, queue empty", "no error, ended true",
              ended + ", ended " + ee.isDayEnded());

        TestClock kw = new TestClock(THU.atTime(9, 0));
        ClinicSystem wk = clinic(kw);
        wk.addToQueue(101, 2); wk.addToQueue(102, 2); wk.addToQueue(103, 2);
        kw.set(THU.atTime(15, 0));
        for (int i = 0; i < 3; i++) { wk.callNextPatient(); wk.completeConsultation(); }
        wk.endWorkDay();
        kw.set(FRI.atTime(10, 0));                               // holiday: nobody can join
        String holiday = error(() -> wk.addToQueue(104, 2));
        kw.set(SAT.atTime(8, 0));
        QueueEntry firstSat = wk.addToQueue(104, 2);
        check("TC97", "Functional", "new work day after the Friday holiday", "InvalidOperationException, arrival 1, work day " + SAT,
              holiday + ", arrival " + firstSat.getArrivalOrder() + ", work day " + wk.workDate());

        TestClock ks = at(7, 30);
        ClinicSystem sm = clinic(ks);
        sm.bookAppointment(101, DAY, t(8, 0));                   // A01: comes and leaves
        sm.bookAppointment(102, DAY, t(8, 15));                  // A02: comes and is seen
        sm.bookAppointment(103, DAY, t(8, 30));                  // A03: marked No-show
        sm.bookAppointment(104, DAY, t(8, 45));                  // A04: never comes, not marked
        ks.set(DAY.atTime(8, 0));
        sm.addToQueue(101, 2); sm.leaveQueue(101);
        ks.set(DAY.atTime(8, 15));
        sm.addToQueue(102, 2); sm.callNextPatient(); sm.completeConsultation();
        ks.set(DAY.atTime(9, 0));
        sm.markNoShow(3);
        ks.set(DAY.atTime(15, 0));
        String endSummary = sm.endWorkDay();
        ClinicSystem.DaySummary ds = sm.daySummary();
        check("TC98", "Functional", "end-of-day summary keeps the cases apart", "completed 1, left 1, no-show 1, unattended 1",
              "completed " + ds.completed + ", left " + ds.left + ", no-show " + ds.noShow + ", unattended " + ds.unattended
              + (endSummary.contains("1 left, 1 no-show, 1 unattended") ? "" : " (message differs)"));

        System.out.println("--- Second review: Friday and patients left from an earlier day ---");
        TestClock kfe = new TestClock(FRI.atTime(15, 30));
        ClinicSystem fe = clinic(kfe);
        check("TC99", "Negative", "End Work Day on a Friday after 15:00", "InvalidOperationException, ended false, blocked true",
              error(fe::endWorkDay) + ", ended " + fe.isDayEnded() + ", blocked " + (fe.endDayBlockedReason() != null));

        TestClock kc = at(14, 30);
        ClinicSystem cr = clinic(kc);
        cr.addToQueue(101, 2); cr.addToQueue(102, 2);
        kc.set(NEXT.atTime(8, 10));                              // 101 and 102 are still there the next morning
        String newPatient = error(() -> cr.addToQueue(103, 2));
        cr.callNextPatient(); cr.completeConsultation();
        cr.callNextPatient(); cr.completeConsultation();       // the earlier day's patients are done
        QueueEntry firstNew = cr.addToQueue(103, 2);
        Visit v103 = cr.activeVisitOf(103);
        check("TC100", "Functional", "new day waits for the earlier day's patients", "InvalidOperationException, arrival 1, visit day " + NEXT + ", work day " + NEXT,
              newPatient + ", arrival " + firstNew.getArrivalOrder() + ", visit day " + v103.getWorkDate() + ", work day " + cr.workDate());

        System.out.println("--- Identifier format ---");
        TestClock kid = at(7, 30);
        ClinicSystem idf = clinic(kid);
        for (int i = 0; i < 9; i++) idf.bookAppointment(101 + (i % 6), i < 6 ? DAY : NEXT, t(8, 0).plusMinutes(15L * (i % 6)));
        kid.set(DAY.atTime(8, 0));
        idf.addToQueue(101, 2);
        String shown = Ids.appt(1) + " " + Ids.appt(12) + " " + Ids.appt(100) + " " + Ids.visit(idf.activeVisitOf(101).getVisitNo())
                + " " + Ids.visit(150) + " | parse A07=" + Ids.parseAppt("A07") + " a7=" + Ids.parseAppt("a7") + " x=" + Ids.parseAppt("x");
        check("TC101", "Display", "IDs shown as A01 / V01, not limited to 2 digits", "A01 A12 A100 V01 V150 | parse A07=7 a7=7 x=-1, stored A09",
              shown + ", stored " + Ids.appt(idf.allAppointments().stream().mapToInt(x -> x.getAppointmentId()).max().getAsInt()));

        System.out.println("--- Null reference ---");
        PatientPriorityQueue nq = new PatientPriorityQueue();
        nq.enqueue(new Patient(101, "Ahmad Khalil"), 2);
        String heapBefore102 = ids(nq.heapArray());
        long counterBefore = nq.arrivalCounter();
        String err102 = error(() -> nq.enqueue(null, 2));
        check("TC102", "Negative", "enqueue a null patient", "InvalidInputException, heap 101, size 1, index has 101 true, counter 1, valid true",
              err102 + ", heap " + ids(nq.heapArray()) + (heapBefore102.equals(ids(nq.heapArray())) ? "" : " (changed)")
              + ", size " + nq.size() + ", index has 101 " + nq.contains(101)
              + ", counter " + nq.arrivalCounter() + (counterBefore == nq.arrivalCounter() ? "" : " (changed)")
              + ", valid " + nq.isConsistent());

        System.out.println();
        System.out.println("Passed " + passed + " of " + total + " automated test cases (TC34-TC102)");
    }
}
