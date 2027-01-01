package clinicqueuesystem.testing;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * A clock that starts at a chosen date and time and then runs at normal speed, so waiting and consultation times
 * still grow. Used only to try the GUI at other times (07:59, 15:00, a Friday...) without changing the laptop clock.
 */
public class SimulatedClock extends Clock {

    private final ZoneId zone = ZoneId.systemDefault();
    private volatile LocalDateTime base;
    private volatile long baseNanos;

    public SimulatedClock(LocalDateTime start) { set(start); }

    public void set(LocalDateTime t)   { base = t; baseNanos = System.nanoTime(); }
    public void plusMinutes(long m)    { set(current().plusMinutes(m)); }
    public LocalDateTime current()     { return base.plus(Duration.ofNanos(System.nanoTime() - baseNanos)); }

    @Override public ZoneId getZone()         { return zone; }
    @Override public Clock withZone(ZoneId z) { return this; }
    @Override public Instant instant()        { return current().atZone(zone).toInstant(); }
}
