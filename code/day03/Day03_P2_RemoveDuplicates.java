import java.util.*;

/** LC 26 Remove Duplicates from Sorted Array, in place. */
public class Day03_P2_RemoveDuplicates {

    // @begin solution
    /** a is sorted ascending. Keeps the first copy of each value in a[0..k); returns k. O(n) time, O(1) space. */
    static int dedupeSorted(int[] a) {
        if (a.length == 0) {
            return 0;
        }
        int write = 1;                                 // a[0..write) holds distinct values; a[0] is always kept
        for (int read = 1; read < a.length; read++) {
            if (a[read] != a[write - 1]) {             // compare with the last KEPT value
                a[write++] = a[read];
            }
        }
        return write;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Exercise 2 in the chapter: every row asserted exactly.
        int[][] rowIn = {{0, 0, 1, 1, 1, 2, 2, 3, 3, 4}, {1, 1, 2}, {5, 5, 5}, {7}, {}};
        int[][] rowKept = {{0, 1, 2, 3, 4}, {1, 2}, {5}, {7}, {}};
        for (int r = 0; r < rowIn.length; r++) {
            int[] arr = rowIn[r].clone();
            int k = dedupeSorted(arr);
            check(k == rowKept[r].length && Arrays.equals(Arrays.copyOf(arr, k), rowKept[r]), "table row " + (r + 1));
        }

        int[] a = {1, 1, 2};
        check(dedupeSorted(a) == 2 && a[0] == 1 && a[1] == 2, "LC ex1");
        int[] b = {0, 0, 1, 1, 1, 2, 2, 3, 3, 4};
        check(dedupeSorted(b) == 5 && Arrays.equals(Arrays.copyOf(b, 5), new int[] {0, 1, 2, 3, 4}), "LC ex2");
        check(dedupeSorted(new int[] {}) == 0, "empty");
        check(dedupeSorted(new int[] {7}) == 1, "single");
        Random rnd = new Random(42);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(12);
            int[] x = new int[n];
            for (int i = 0; i < n; i++) x[i] = rnd.nextInt(7) - 3;
            Arrays.sort(x);
            int[] expected = Arrays.stream(x).distinct().toArray();
            int k = dedupeSorted(x);
            check(k == expected.length && Arrays.equals(Arrays.copyOf(x, k), expected), "random");
        }
        System.out.println("PASS Day03_P2_RemoveDuplicates (" + checks + " checks)");
    }
}
