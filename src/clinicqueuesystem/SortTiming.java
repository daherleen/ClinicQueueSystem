package clinicqueuesystem;

import java.util.Arrays;
import java.util.Random;

/**
 * Measures the running time of Bubble Sort and Quick Sort with a stopwatch
 * (System.nanoTime) for different numbers of clinic appointments.
 * Uses the same sort methods and the same data as SortComparison.
 */
public class SortTiming {

    // Simple stopwatch based on System.nanoTime()
    static class Stopwatch {
        private long startTime;
        void start() { startTime = System.nanoTime(); }
        double stopMillis() { return (System.nanoTime() - startTime) / 1_000_000.0; }
    }

    static final int REPEATS = 5;

    // Runs one sort REPEATS times on fresh copies and returns the median time in ms
    static double measure(String algorithm, int[] data) {
        double[] times = new double[REPEATS];
        Stopwatch watch = new Stopwatch();
        for (int r = 0; r < REPEATS; r++) {
            int[] a = Arrays.copyOf(data, data.length);
            watch.start();
            if (algorithm.equals("bubble")) SortComparison.bubbleSort(a);
            else SortComparison.quickSort(a, 0, a.length - 1);
            times[r] = watch.stopMillis();
        }
        Arrays.sort(times);
        return times[REPEATS / 2];
    }

    public static void main(String[] args) {
        Random random = new Random(2027);                 // same seed as SortComparison
        int[] sizes = {10, 100, 1000, 10000};
        int[][][] allCases = new int[sizes.length][][];
        for (int s = 0; s < sizes.length; s++) {
            int n = sizes[s];
            int[] rnd = new int[n];
            for (int i = 0; i < n; i++) rnd[i] = i + 1;
            for (int i = n - 1; i > 0; i--) {
                int k = random.nextInt(i + 1);
                int t = rnd[i]; rnd[i] = rnd[k]; rnd[k] = t;
            }
            int[] sorted = Arrays.copyOf(rnd, n);
            Arrays.sort(sorted);
            int[] reversed = new int[n];
            for (int i = 0; i < n; i++) reversed[i] = sorted[n - 1 - i];
            allCases[s] = new int[][]{sorted, rnd, reversed};
        }

        // Warm-up so the JIT compiler does not distort the first measurements
        for (int w = 0; w < 3; w++)
            for (int[][] c : allCases) { measure("bubble", c[1]); measure("quick", c[1]); }

        String[] names = {"sorted", "random", "reversed"};
        System.out.println("Stopwatch: System.nanoTime(), median of " + REPEATS + " runs, time in ms");
        System.out.println("n | case | Bubble Sort (ms) | Quick Sort (ms)");
        for (int s = 0; s < sizes.length; s++)
            for (int c = 0; c < 3; c++)
                System.out.printf("%d | %s | %.4f | %.4f%n", sizes[s], names[c],
                        measure("bubble", allCases[s][c]), measure("quick", allCases[s][c]));
    }
}
