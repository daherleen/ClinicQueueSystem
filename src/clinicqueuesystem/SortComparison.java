package clinicqueuesystem;

import java.util.Arrays;
import java.util.Random;

/**
 * Compares Bubble Sort and Quick Sort on clinic appointment records (unique booking numbers)
 * by counting comparisons and swaps for sorted, random and reversed data.
 */
public class SortComparison {

    static long comparisons, swaps;

    // ---------------- Bubble Sort (with early exit) ----------------
    static void bubbleSort(int[] a) {
        for (int pass = 0; pass < a.length - 1; pass++) {
            boolean swapped = false;
            for (int j = 0; j < a.length - 1 - pass; j++) {
                comparisons++;
                if (a[j] > a[j + 1]) {
                    swap(a, j, j + 1);
                    swapped = true;
                }
            }
            if (!swapped) break;        // list already sorted
        }
    }

    // ---------------- Quick Sort (Lomuto partition, last element as pivot) ----------------
    static void quickSort(int[] a, int low, int high) {
        if (low < high) {
            int p = partition(a, low, high);
            quickSort(a, low, p - 1);
            quickSort(a, p + 1, high);
        }
    }

    static int partition(int[] a, int low, int high) {
        int pivot = a[high];
        int i = low - 1;
        for (int j = low; j < high; j++) {
            comparisons++;
            if (a[j] <= pivot) {
                i++;
                swap(a, i, j);
            }
        }
        swap(a, i + 1, high);
        return i + 1;
    }

    static void swap(int[] a, int i, int j) {
        if (i == j) return;             // no real exchange
        swaps++;
        int t = a[i]; a[i] = a[j]; a[j] = t;
    }

    static long[] run(String algorithm, int[] data) {
        int[] a = Arrays.copyOf(data, data.length);
        comparisons = 0; swaps = 0;
        if (algorithm.equals("bubble")) bubbleSort(a);
        else quickSort(a, 0, a.length - 1);
        return new long[]{comparisons, swaps};
    }

    public static void main(String[] args) {
        Random random = new Random(2027);                 // fixed seed -> same data on any machine
        int[] sizes = {10, 100, 1000, 10000};
        System.out.println("n | case | bubble comparisons | bubble swaps | quick comparisons | quick swaps");
        for (int n : sizes) {
            int[] rnd = new int[n];                       // unique booking numbers 1..n
            for (int i = 0; i < n; i++) rnd[i] = i + 1;
            for (int i = n - 1; i > 0; i--) {             // Fisher-Yates shuffle
                int k = random.nextInt(i + 1);
                int t = rnd[i]; rnd[i] = rnd[k]; rnd[k] = t;
            }
            int[] sorted = Arrays.copyOf(rnd, n);
            Arrays.sort(sorted);
            int[] reversed = new int[n];
            for (int i = 0; i < n; i++) reversed[i] = sorted[n - 1 - i];

            String[] names = {"sorted", "random", "reversed"};
            int[][] cases = {sorted, rnd, reversed};
            for (int c = 0; c < 3; c++) {
                long[] b = run("bubble", cases[c]);
                long[] q = run("quick", cases[c]);
                System.out.println(n + " | " + names[c] + " | " + b[0] + " | " + b[1] + " | " + q[0] + " | " + q[1]);
            }
        }
    }
}
