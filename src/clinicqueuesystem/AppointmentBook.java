package clinicqueuesystem;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The clinic appointment list (ArrayList from Activity 1), shared by reception desks. */
public class AppointmentBook {

    private final ArrayList<AppointmentSnapshot> appointments = new ArrayList<>();

    public AppointmentSnapshot find(int appointmentId) {
        for (AppointmentSnapshot a : appointments)
            if (a.getAppointmentId() == appointmentId) return a;
        return null;
    }

    /** true if another appointment already uses this date and time */
    public boolean isSlotTaken(LocalDate date, LocalTime time, int ignoreId) {
        for (AppointmentSnapshot a : appointments)
            if (a.getAppointmentId() != ignoreId && a.getStatus() == AppointmentStatus.BOOKED   // only an active booking holds a slot
                    && a.getDate().equals(date) && a.getTime().equals(time))
                return true;
        return false;
    }

    void add(AppointmentSnapshot a)         { appointments.add(a); }
    void remove(int appointmentId)          { appointments.removeIf(a -> a.getAppointmentId() == appointmentId); }
    void replace(AppointmentSnapshot a) {
        for (int i = 0; i < appointments.size(); i++)
            if (appointments.get(i).getAppointmentId() == a.getAppointmentId()) appointments.set(i, a);
    }

    /** Read-only view: callers cannot modify the internal list (no reference leak). */
    public List<AppointmentSnapshot> view() { return Collections.unmodifiableList(appointments); }

    public String describe(int appointmentId) {
        AppointmentSnapshot a = find(appointmentId);
        return a == null ? "not found" : a.getDate() + " " + a.getTime();
    }
}
