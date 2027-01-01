package clinicqueuesystem.ds;

import clinicqueuesystem.errors.DuplicateEntryException;
import clinicqueuesystem.errors.InvalidInputException;
import clinicqueuesystem.errors.InvalidOperationException;
import clinicqueuesystem.errors.NotFoundException;
import clinicqueuesystem.model.Patient;
import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Complex ADT: indexed binary min-heap of waiting patients.
 * Order: lower priority number first (1 = urgent), then lower arrival order (FIFO).
 * The HashMap index keeps patientId -> position in the heap array.
 */
public class PatientPriorityQueue {

    private static final int INITIAL_CAPACITY = 8;

    private QueueEntry[] heap = new QueueEntry[INITIAL_CAPACITY];   // dynamic array
    private int size = 0;
    private final HashMap<Integer, Integer> index = new HashMap<>();  // patientId -> heap position
    private long arrivalCounter = 0;

    // Operation trace for the Algorithm Visualizer. Off by default, so benchmarks measure the plain heap.
    private static final int TRACE_LIMIT = 20;
    private boolean traceEnabled = false;
    private final Deque<HeapOperation> trace = new ArrayDeque<>();   // newest first
    private StringBuilder steps;                                      // steps of the operation in progress
    private Set<Integer> changed;
    private int swapCount;
    private String siftLabel = "";

    // ---------------------------------------------------------------- public operations

    /** Adds a patient with priority 1 (urgent) or 2 (regular). O(log n), amortized for resizing. */
    public QueueEntry enqueue(Patient patient, int priority) {
        if (patient == null) throw new InvalidInputException("Patient cannot be null");
        if (priority != QueueEntry.URGENT && priority != QueueEntry.REGULAR)
            throw new InvalidInputException("Priority must be 1 (urgent) or 2 (regular)");
        if (index.containsKey(patient.getPatientId()))
            throw new DuplicateEntryException("P" + patient.getPatientId() + " is already in the waiting queue");
        ensureCapacity();
        QueueEntry entry = new QueueEntry(patient, priority, ++arrivalCounter);
        heap[size] = entry;
        index.put(patient.getPatientId(), size);
        size++;
        if (traceEnabled) beginTrace("Placed at [" + (size - 1) + "]", size - 1);
        siftUp(size - 1);
        if (traceEnabled) endTrace(entry.isUrgent() ? HeapOperation.Kind.ENQUEUE_URGENT : HeapOperation.Kind.ENQUEUE_REGULAR,
                "enqueue(P" + patient.getPatientId() + ", " + (entry.isUrgent() ? "Urgent" : "Regular") + ")");
        return entry;
    }

    /** Returns the patient with the highest service priority without removing it. O(1). */
    public QueueEntry peek() {
        if (size == 0) throw new InvalidOperationException("The waiting queue is empty");
        return heap[0];
    }

    /** Highest-priority entry other than the given patient (used while that patient is being examined). O(1). */
    public QueueEntry peekExcluding(int patientId) {
        Integer pos = index.get(patientId);
        if (pos == null || pos != 0) return size == 0 ? null : heap[0];
        if (size == 1) return null;
        if (size == 2) return heap[1];
        return compare(1, 2) <= 0 ? heap[1] : heap[2];
    }

    /** Finds a waiting patient by ID through the index. O(1) expected. */
    public QueueEntry search(int patientId) {
        Integer pos = index.get(patientId);
        if (pos == null) throw new NotFoundException("P" + patientId + " is not in the waiting queue");
        return heap[pos];
    }

    public boolean contains(int patientId) { return index.containsKey(patientId); }

    /** Position of the patient inside the heap array (for tracing). */
    public int positionOf(int patientId) {
        Integer pos = index.get(patientId);
        if (pos == null) throw new NotFoundException("P" + patientId + " is not in the waiting queue");
        return pos;
    }

    /** Removes the given patient from any position. O(log n) expected. */
    public QueueEntry remove(int patientId) {
        Integer pos = index.get(patientId);
        if (pos == null) throw new NotFoundException("P" + patientId + " is not in the waiting queue");
        if (traceEnabled) beginTrace("Removed [" + pos + "]", pos);
        QueueEntry removed = removeAt(pos);
        if (traceEnabled) endTrace(HeapOperation.Kind.REMOVE, "remove(P" + patientId + ")");
        return removed;
    }

    // ---------------------------------------------------------------- operation trace (visualizer only)

    public void setTraceEnabled(boolean on) { traceEnabled = on; }

    private java.time.Clock clock = java.time.Clock.systemDefaultZone();   // time shown on each trace entry
    public void setClock(java.time.Clock c) { clock = c; }

    /** Recorded operations, newest first. */
    public List<HeapOperation> trace() { return new ArrayList<>(trace); }

    /** Positions written by the most recent operation (empty if none). */
    public Set<Integer> lastChanged() {
        HeapOperation last = trace.peekFirst();
        return last == null ? Set.of() : last.getChanged();
    }

    /** Describes what removing the patient would do, without changing this heap (runs on a copy). */
    public String previewRemove(int patientId) {
        PatientPriorityQueue copy = new PatientPriorityQueue();
        copy.heap = heap.clone();
        copy.size = size;
        copy.index.putAll(index);
        copy.arrivalCounter = arrivalCounter;
        copy.traceEnabled = true;
        copy.remove(patientId);
        return copy.trace.peekFirst().getSteps();
    }

    private void beginTrace(String first, int position) {
        steps = new StringBuilder(first);
        changed = new LinkedHashSet<>();
        changed.add(position);
        swapCount = 0;
    }

    private void endTrace(HeapOperation.Kind kind, String call) {
        steps.append(" \u00b7 ").append(swapCount).append(swapCount == 1 ? " swap" : " swaps");
        trace.addFirst(new HeapOperation(kind, call, steps.toString(), swapCount, changed, LocalTime.now(clock).withNano(0)));
        while (trace.size() > TRACE_LIMIT) trace.removeLast();
        steps = null;
    }

    private void note(String text, int... positions) {
        if (steps == null) return;
        siftLabel = "";
        steps.append(" \u00b7 ").append(text);
        for (int p : positions) changed.add(p);
    }

    /** Service order (who is called first, second, ...) taken from a copy; the real heap is not changed. O(n log n). */
    public List<QueueEntry> displayQueue() {
        QueueEntry[] copy = new QueueEntry[size];
        System.arraycopy(heap, 0, copy, 0, size);
        List<QueueEntry> order = new ArrayList<>(size);
        int n = size;
        while (n > 0) {                       // repeatedly take the root of the copied heap
            order.add(copy[0]);
            copy[0] = copy[--n];
            copy[n] = null;
            int i = 0;
            while (true) {                    // sift down inside the copy only
                int l = 2 * i + 1, r = l + 1, best = i;
                if (l < n && before(copy[l], copy[best])) best = l;
                if (r < n && before(copy[r], copy[best])) best = r;
                if (best == i) break;
                QueueEntry t = copy[i]; copy[i] = copy[best]; copy[best] = t;
                i = best;
            }
        }
        return order;
    }

    /** Raw heap array order (level by level), used for tracing the internal structure. O(n). */
    public List<QueueEntry> heapArray() {
        List<QueueEntry> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) list.add(heap[i]);
        return list;
    }

    public boolean isEmpty() { return size == 0; }
    public int size()        { return size; }
    public int capacity()    { return heap.length; }

    /** Checks the heap order and that every index entry points to the right patient. O(n). */
    public boolean isConsistent() {
        if (index.size() != size) return false;
        for (int i = 0; i < size; i++) {
            Integer pos = index.get(heap[i].getPatientId());
            if (pos == null || pos != i) return false;
            int parent = (i - 1) / 2;
            if (i > 0 && before(heap[i], heap[parent])) return false;
        }
        return true;
    }

    // ---------------------------------------------------------------- heap algorithms

    /** True if entry a must be served before entry b: priority first, then arrival order. */
    static boolean before(QueueEntry a, QueueEntry b) {
        if (a.getPriority() != b.getPriority()) return a.getPriority() < b.getPriority();
        return a.getArrivalOrder() < b.getArrivalOrder();
    }

    private int compare(int i, int j) {
        QueueEntry a = heap[i], b = heap[j];
        if (a.getPriority() != b.getPriority()) return Integer.compare(a.getPriority(), b.getPriority());
        return Long.compare(a.getArrivalOrder(), b.getArrivalOrder());
    }

    private void siftUp(int i) {
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (compare(i, parent) >= 0) break;
            if (steps != null) { note(siftLabel + "swapped with [" + parent + "] P" + heap[parent].getPatientId(), parent); swapCount++; }
            swap(i, parent);
            i = parent;
        }
    }

    private void siftDown(int i) {
        while (true) {
            int l = 2 * i + 1, r = l + 1, best = i;
            if (l < size && compare(l, best) < 0) best = l;
            if (r < size && compare(r, best) < 0) best = r;
            if (best == i) return;
            if (steps != null) { note(siftLabel + "swapped with [" + best + "] P" + heap[best].getPatientId(), best); swapCount++; }
            swap(i, best);
            i = best;
        }
    }

    private QueueEntry removeAt(int i) {
        QueueEntry removed = heap[i];
        int last = size - 1;
        if (i != last && steps != null) note("moved [" + last + "] P" + heap[last].getPatientId() + " to [" + i + "]", last);
        if (i != last) swap(i, last);             // move the last entry into the hole
        heap[last] = null;
        size--;
        index.remove(removed.getPatientId());
        if (i < size) {                           // repair in the needed direction
            if (i > 0 && compare(i, (i - 1) / 2) < 0) { siftLabel = "sift up: "; siftUp(i); }
            else { siftLabel = "sift down: "; siftDown(i); }
            siftLabel = "";
        }
        return removed;
    }

    private void swap(int i, int j) {
        QueueEntry t = heap[i];
        heap[i] = heap[j];
        heap[j] = t;
        index.put(heap[i].getPatientId(), i);     // keep the index in step with every move
        index.put(heap[j].getPatientId(), j);
    }

    private void ensureCapacity() {
        if (size == heap.length) {
            QueueEntry[] bigger = new QueueEntry[heap.length * 2];
            System.arraycopy(heap, 0, bigger, 0, size);
            heap = bigger;
        }
    }

    // ---------------------------------------------------------------- work day

    /** Arrival number given to the most recent enqueue (0 before the first patient of the day). */
    public long arrivalCounter() { return arrivalCounter; }

    /**
     * Starts the arrival numbering again for a new work day, so the first patient to arrive gets order 1.
     * Allowed only when the heap is empty: FIFO order among waiting patients is never changed.
     */
    public void resetArrivalOrder() {
        if (size != 0) throw new InvalidOperationException("Arrival order can only restart when the queue is empty");
        arrivalCounter = 0;
    }
}
