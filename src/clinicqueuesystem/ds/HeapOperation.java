package clinicqueuesystem.ds;

import java.time.LocalTime;
import java.util.Collections;
import java.util.Set;

/** One heap operation recorded for the Algorithm Visualizer: what was called and how the heap changed. */
public final class HeapOperation {

    public enum Kind { ENQUEUE_URGENT, ENQUEUE_REGULAR, REMOVE }

    private final Kind kind;
    private final String call;            // e.g. enqueue(P105, Urgent)
    private final String steps;           // e.g. Placed at [3] \u00b7 swapped with [1] P102 \u00b7 1 swap
    private final int swaps;
    private final Set<Integer> changed;   // heap positions written by the operation
    private final LocalTime time;

    HeapOperation(Kind kind, String call, String steps, int swaps, Set<Integer> changed, LocalTime time) {
        this.kind = kind;
        this.call = call;
        this.steps = steps;
        this.swaps = swaps;
        this.changed = Collections.unmodifiableSet(changed);
        this.time = time;
    }

    public Kind getKind()              { return kind; }
    public String getCall()            { return call; }
    public String getSteps()           { return steps; }
    public int getSwaps()              { return swaps; }
    public Set<Integer> getChanged()   { return changed; }
    public LocalTime getTime()         { return time; }
}
