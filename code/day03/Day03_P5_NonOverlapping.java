import java.util.*;

/** LC 435 Non-overlapping Intervals: fewest intervals to remove so the rest do not overlap. */
public class Day03_P5_NonOverlapping {

    // @begin solution
    /**
     * Intervals are [start, end) in LC 435 semantics: touching ([1,2],[2,3]) does NOT overlap.
     * Greedy: keep the interval that ends earliest (leaves the most room); count the rest that clash. O(n log n).
     */
    static int minRemovals(int[][] intervals) {
        if (intervals.length == 0) {
            return 0;
        }
        int[][] byEnd = intervals.clone();
        Arrays.sort(byEnd, Comparator.comparingInt(iv -> iv[1]));
        int kept = 1;
        int lastEnd = byEnd[0][1];
        for (int i = 1; i < byEnd.length; i++) {
            if (byEnd[i][0] >= lastEnd) {          // compatible with everything kept so far
                kept++;
                lastEnd = byEnd[i][1];
            }
        }
        return intervals.length - kept;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    /** Exhaustive: largest subset with no overlaps. */
    static int brute(int[][] a) {
        int n = a.length, bestKeep = 0;
        for (int mask = 0; mask < (1 << n); mask++) {
            boolean ok = true;
            for (int i = 0; i < n && ok; i++)
                for (int j = i + 1; j < n && ok; j++)
                    if ((mask >> i & 1) == 1 && (mask >> j & 1) == 1 && a[i][0] < a[j][1] && a[j][0] < a[i][1]) ok = false;
            if (ok) bestKeep = Math.max(bestKeep, Integer.bitCount(mask));
        }
        return n - bestKeep;
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Exercise 5 in the chapter: every row asserted exactly.
        check(minRemovals(new int[][] {{1, 2}, {2, 3}, {3, 4}, {1, 3}}) == 1, "table row 1");
        check(minRemovals(new int[][] {{1, 2}, {1, 2}, {1, 2}}) == 2, "table row 2");
        check(minRemovals(new int[][] {{1, 2}, {2, 3}}) == 0, "table row 3");
        check(minRemovals(new int[][] {{1, 100}, {2, 3}, {4, 5}}) == 1, "table row 4");
        check(minRemovals(new int[][] {}) == 0, "table row 5");

        check(minRemovals(new int[][] {{1, 2}, {2, 3}, {3, 4}, {1, 3}}) == 1, "LC ex1");
        check(minRemovals(new int[][] {{1, 2}, {1, 2}, {1, 2}}) == 2, "LC ex2");
        check(minRemovals(new int[][] {{1, 2}, {2, 3}}) == 0, "LC ex3 touching");
        check(minRemovals(new int[][] {}) == 0, "empty");
        check(minRemovals(new int[][] {{-100, 100}, {-5, -1}, {1, 5}}) == 1, "one long one");
        Random rnd = new Random(45);
        for (int iter = 0; iter < 5000; iter++) {
            int n = rnd.nextInt(9);
            int[][] a = new int[n][];
            for (int i = 0; i < n; i++) {
                int s = rnd.nextInt(12);
                a[i] = new int[] {s, s + 1 + rnd.nextInt(5)};
            }
            check(minRemovals(a) == brute(a), "random " + Arrays.deepToString(a));
        }
        System.out.println("PASS Day03_P5_NonOverlapping (" + checks + " checks)");
    }
}
