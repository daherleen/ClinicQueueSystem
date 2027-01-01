package clinicqueuesystem.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

/** Working hours of the General Internal Medicine Clinic. */
public final class ClinicHours {

    private ClinicHours() { }

    public static final LocalTime OPENING      = LocalTime.of(8, 0);    // patients are received from 08:00 AM
    public static final LocalTime LAST_BOOKING = LocalTime.of(14, 30);  // last appointment that can be booked
    public static final LocalTime CLOSING      = LocalTime.of(15, 0);   // official end of the working day
    public static final int SLOT_MINUTES = 15;                          // one appointment every 15 minutes
    public static final DayOfWeek WEEKLY_HOLIDAY = DayOfWeek.FRIDAY;    // the clinic works Saturday to Thursday

    /** True on Saturday to Thursday; Friday is the weekly holiday. */
    public static boolean isWorkingDay(LocalDate d) { return d != null && d.getDayOfWeek() != WEEKLY_HOLIDAY; }

    /** True from 08:00 until just before 15:00: the time patients can join the queue. */
    public static boolean isReceptionTime(LocalTime t) { return !t.isBefore(OPENING) && t.isBefore(CLOSING); }

    /** True if the time is a slot start between 08:00 and 14:30 (08:00, 08:15, ... 14:30). */
    public static boolean isBookableTime(LocalTime t) {
        return t != null && t.getSecond() == 0 && t.getNano() == 0 && t.getMinute() % SLOT_MINUTES == 0
                && !t.isBefore(OPENING) && !t.isAfter(LAST_BOOKING);
    }

    public static String describe() { return "Saturday to Thursday, 08:00 to 14:30, every " + SLOT_MINUTES + " minutes"; }
}
