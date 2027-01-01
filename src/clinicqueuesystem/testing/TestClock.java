package clinicqueuesystem.testing;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** A clock the tests can set and move forward, so time rules (booking hours, past dates, new days) are repeatable. */
public class TestClock extends Clock {

    private final ZoneId zone = ZoneId.systemDefault();
    private LocalDateTime now;

    public TestClock(LocalDateTime start) { now = start; }

    public void set(LocalDateTime t)      { now = t; }
    public void plusMinutes(long m)       { now = now.plusMinutes(m); }
    public LocalDateTime current()        { return now; }

    @Override public ZoneId getZone()               { return zone; }
    @Override public Clock withZone(ZoneId z)       { return this; }
    @Override public Instant instant()              { return now.atZone(zone).toInstant(); }
}
