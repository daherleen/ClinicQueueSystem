package clinicqueuesystem.testing;

import clinicqueuesystem.ds.PatientPriorityQueue;
import clinicqueuesystem.ds.QueueEntry;
import clinicqueuesystem.model.Patient;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.PriorityQueue;
import java.util.Random;

/**
 * Measures the indexed heap with synthetic data (fixed seed, warm-up, repeated runs).
 * Printing and data generation are outside the timed parts. Results are printed as tables and as CSV.
 */
public class PerformanceBenchmark {

    static final int[] SIZES = {1_000, 5_000, 10_000, 50_000, 100_000};
    static final int REPS = 7;
    static final int PEEK_CALLS = 1_000_000;
    static final int ALT_REMOVALS = 1_000;
    static final long SEED = 2027;
    static long sink = 0;   // keeps results alive so the JIT cannot drop the measured work
    static volatile int peekSink;   // volatile write: every peek() result must really be produced

    /** Synthetic patients: about 30% urgent. */
    static Patient[] patients(int n) {
        Patient[] p = new Patient[n];
        for (int i = 0; i < n; i++) p[i] = new Patient(i + 1, "Patient " + (i + 1));
        return p;
    }

    static int[] priorities(int n, Random rnd) {
        int[] pr = new int[n];
        for (int i = 0; i < n; i++) pr[i] = rnd.nextInt(10) < 3 ? 1 : 2;
        return pr;
    }

    static int[] shuffledIds(int n, Random rnd) {
        int[] ids = new int[n];
        for (int i = 0; i < n; i++) ids[i] = i + 1;
        for (int i = n - 1; i > 0; i--) { int j = rnd.nextInt(i + 1); int t = ids[i]; ids[i] = ids[j]; ids[j] = t; }
        return ids;
    }

    /** One run for size n: nanoseconds for enqueue-all, peek (per call), search-all, display, remove half. */
    static double[] run(int n, Random rnd) {
        Patient[] ps = patients(n);
        int[] pr = priorities(n, rnd);
        int[] order = shuffledIds(n, rnd);
        PatientPriorityQueue q = new PatientPriorityQueue();

        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) q.enqueue(ps[i], pr[i]);
        long tEnq = System.nanoTime() - t0;

        t0 = System.nanoTime();
        for (int i = 0; i < PEEK_CALLS; i++) peekSink = q.peek().getPatientId();
        long tPeek = System.nanoTime() - t0;

        t0 = System.nanoTime();
        for (int i = 0; i < n; i++) sink += q.search(order[i]).getArrivalOrder();
        long tSearch = System.nanoTime() - t0;

        t0 = System.nanoTime();
        List<QueueEntry> shown = q.displayQueue();
        long tDisplay = System.nanoTime() - t0;
        sink += shown.size();

        int half = n / 2;
        t0 = System.nanoTime();
        for (int i = 0; i < half; i++) q.remove(order[i]);
        long tRemove = System.nanoTime() - t0;
        if (!q.isConsistent() || q.size() != n - half) throw new IllegalStateException("benchmark check failed");

        return new double[]{(double) tEnq / n, (double) tPeek / PEEK_CALLS, (double) tSearch / n,
                tDisplay / 1e6, (double) tRemove / half};
    }

    /** Removing patients by ID: indexed heap vs java.util.PriorityQueue vs unsorted ArrayList (ns per removal). */
    static double[] alternatives(int n, Random rnd) {
        Patient[] ps = patients(n);
        int[] pr = priorities(n, rnd);
        int[] order = shuffledIds(n, rnd);

        PatientPriorityQueue heap = new PatientPriorityQueue();
        PriorityQueue<long[]> pq = new PriorityQueue<>((a, b) -> a[1] != b[1] ? Long.compare(a[1], b[1]) : Long.compare(a[2], b[2]));
        List<long[]> list = new ArrayList<>();
        long[][] items = new long[n][];
        for (int i = 0; i < n; i++) {
            heap.enqueue(ps[i], pr[i]);
            items[i] = new long[]{ps[i].getPatientId(), pr[i], i + 1};
            pq.add(items[i]);
            list.add(items[i]);
        }
        long t0 = System.nanoTime();
        for (int i = 0; i < ALT_REMOVALS; i++) heap.remove(order[i]);
        long tHeap = System.nanoTime() - t0;

        t0 = System.nanoTime();
        for (int i = 0; i < ALT_REMOVALS; i++) pq.remove(items[order[i] - 1]);          // linear search inside
        long tPq = System.nanoTime() - t0;

        t0 = System.nanoTime();
        for (int i = 0; i < ALT_REMOVALS; i++) {
            long id = order[i];
            for (int k = 0; k < list.size(); k++) if (list.get(k)[0] == id) { list.remove(k); break; }
        }
        long tList = System.nanoTime() - t0;

        t0 = System.nanoTime();                     // next patient in an unsorted list = full scan
        long[] best = null;
        for (long[] it : list) if (best == null || it[1] < best[1] || (it[1] == best[1] && it[2] < best[2])) best = it;
        long tScan = System.nanoTime() - t0;
        sink += best == null ? 0 : best[0];

        return new double[]{(double) tHeap / ALT_REMOVALS, (double) tPq / ALT_REMOVALS, (double) tList / ALT_REMOVALS, tScan / 1e3};
    }

    /** Estimated JVM heap used by a queue of n patients (MB), measured after garbage collection. */
    static double memory(int n, Random rnd) {
        MemoryMXBean mem = ManagementFactory.getMemoryMXBean();
        Patient[] ps = patients(n);
        int[] pr = priorities(n, rnd);
        gc();
        long before = mem.getHeapMemoryUsage().getUsed();
        PatientPriorityQueue q = new PatientPriorityQueue();
        for (int i = 0; i < n; i++) q.enqueue(ps[i], pr[i]);
        gc();
        long after = mem.getHeapMemoryUsage().getUsed();
        sink += q.size() + ps.length;
        return (after - before) / (1024.0 * 1024.0);
    }

    static void gc() {
        for (int i = 0; i < 3; i++) { System.gc(); try { Thread.sleep(60); } catch (InterruptedException ignored) { } }
    }

    static double median(double[] v) { double[] s = v.clone(); Arrays.sort(s); return s[s.length / 2]; }
    static double mean(double[] v) { double m = 0; for (double x : v) m += x; return m / v.length; }
    static double sd(double[] v) { double m = mean(v), s = 0; for (double x : v) s += (x - m) * (x - m); return Math.sqrt(s / (v.length - 1)); }

    public static void main(String[] args) {
        Locale.setDefault(Locale.US);
        var os = (com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
        System.out.println("=== Test environment ===");
        System.out.println("Processor   : " + System.getenv().getOrDefault("PROCESSOR_IDENTIFIER", "n/a")
                + " (" + Runtime.getRuntime().availableProcessors() + " logical cores)");
        System.out.printf("RAM         : %.1f GB%n", os.getTotalMemorySize() / 1e9);
        System.out.println("OS          : " + System.getProperty("os.name") + " " + System.getProperty("os.version") + " " + System.getProperty("os.arch"));
        System.out.println("Java        : " + System.getProperty("java.version") + " (" + System.getProperty("java.vm.name") + ")");
        System.out.printf("Max heap    : %.0f MB, JVM args: %s%n", Runtime.getRuntime().maxMemory() / 1048576.0,
                ManagementFactory.getRuntimeMXBean().getInputArguments());
        System.out.println("Runs        : " + REPS + " measured runs per size after warm-up, seed " + SEED);

        Random rnd = new Random(SEED);
        for (int w = 0; w < 5; w++) { run(10_000, rnd); alternatives(10_000, rnd); }   // warm-up for the JIT

        String[] ops = {"Enqueue (ns/op)", "Peek (ns/op)", "Search (ns/op)", "Display (ms)", "Remove (ns/op)"};
        double[][][] res = new double[SIZES.length][ops.length][REPS];
        double[][][] alt = new double[SIZES.length][4][REPS];
        double[][] memRes = new double[SIZES.length][3];
        for (int s = 0; s < SIZES.length; s++) {
            for (int r = 0; r < REPS; r++) {
                double[] one = run(SIZES[s], rnd);
                for (int o = 0; o < ops.length; o++) res[s][o][r] = one[o];
                double[] a = alternatives(SIZES[s], rnd);
                for (int o = 0; o < 4; o++) alt[s][o][r] = a[o];
            }
            for (int r = 0; r < 3; r++) memRes[s][r] = memory(SIZES[s], rnd);
        }

        System.out.println("\n=== Execution time: median (mean +/- sd) over " + REPS + " runs ===");
        System.out.printf("%-9s", "n");
        for (String o : ops) System.out.printf(" | %-26s", o);
        System.out.println();
        for (int s = 0; s < SIZES.length; s++) {
            System.out.printf("%-9d", SIZES[s]);
            for (int o = 0; o < ops.length; o++)
                System.out.printf(" | %8.2f (%7.2f +/- %6.2f)", median(res[s][o]), mean(res[s][o]), sd(res[s][o]));
            System.out.println();
        }

        System.out.println("\n=== Remove a patient by ID (" + ALT_REMOVALS + " removals, median ns/op) and next-patient scan ===");
        System.out.printf("%-9s | %-18s | %-22s | %-22s | %-24s%n", "n", "Indexed heap", "Java PriorityQueue", "Unsorted ArrayList", "Unsorted next scan (us)");
        for (int s = 0; s < SIZES.length; s++)
            System.out.printf("%-9d | %18.1f | %22.1f | %22.1f | %24.2f%n", SIZES[s],
                    median(alt[s][0]), median(alt[s][1]), median(alt[s][2]), median(alt[s][3]));

        System.out.println("\n=== Estimated JVM heap used by the queue (median of 3, after GC) ===");
        System.out.printf("%-9s | %-10s | %-16s%n", "n", "MB", "bytes per patient");
        for (int s = 0; s < SIZES.length; s++) {
            double mb = median(memRes[s]);
            System.out.printf("%-9d | %10.2f | %16.1f%n", SIZES[s], mb, mb * 1048576 / SIZES[s]);
        }

        System.out.println("\nCSV");
        System.out.println("n,enqueue_ns,peek_ns,search_ns,display_ms,remove_ns,heap_remove_ns,pq_remove_ns,list_remove_ns,list_scan_us,memory_mb");
        for (int s = 0; s < SIZES.length; s++)
            System.out.printf("%d,%.2f,%.2f,%.2f,%.3f,%.2f,%.1f,%.1f,%.1f,%.2f,%.3f%n", SIZES[s],
                    median(res[s][0]), median(res[s][1]), median(res[s][2]), median(res[s][3]), median(res[s][4]),
                    median(alt[s][0]), median(alt[s][1]), median(alt[s][2]), median(alt[s][3]), median(memRes[s]));
        System.out.println("(checksum " + (sink % 1000) + ")");
    }
}
