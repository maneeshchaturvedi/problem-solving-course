import java.util.*;

/** Problem 7: Longest Consecutive Sequence (LeetCode 128). */
public class Day02_LongestConsecutive {

    // @begin sortbased
    /** O(n log n) baseline: sort, then scan runs, skipping duplicates. */
    static int longestConsecutiveBySorting(int[] nums) {
        if (nums == null || nums.length == 0) {
            return 0;
        }
        int[] sorted = nums.clone();
        Arrays.sort(sorted);
        int best = 1;
        int run = 1;
        for (int i = 1; i < sorted.length; i++) {
            if (sorted[i] == sorted[i - 1]) {
                continue;                                   // duplicate value: run unchanged
            }
            run = ((long) sorted[i] - sorted[i - 1] == 1) ? run + 1 : 1;
            best = Math.max(best, run);
        }
        return best;
    }
    // @end

    // @begin solution
    /** O(n) expected: only walk forward from a run's first value, so each value is visited O(1) times. */
    static int longestConsecutive(int[] nums) {
        if (nums == null) {
            return 0;
        }
        Set<Integer> set = new HashSet<>();
        for (int x : nums) {
            set.add(x);
        }
        int best = 0;
        for (int start : set) {                          // iterate the SET: duplicates in input cost nothing
            if (start != Integer.MIN_VALUE && set.contains(start - 1)) {
                continue;                                   // not the first value of its run
            }
            int end = start;
            while (end != Integer.MAX_VALUE && set.contains(end + 1)) {
                end++;
            }
            best = Math.max(best, end - start + 1);         // length <= set size, so no overflow
        }
        return best;
    }
    // @end

    // ---------------------------------------------------------------- tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        // Sample input/output of Problem 7: every row asserted exactly.
        check(longestConsecutive(new int[] {100, 4, 200, 1, 3, 2}) == 4, "table row 1");
        check(longestConsecutive(new int[] {0, 3, 7, 2, 5, 8, 4, 6, 0, 1}) == 9, "table row 2");
        check(longestConsecutive(new int[] {1, 2, 0, 1}) == 3, "table row 3");
        check(longestConsecutive(new int[] {-2, -1, 0, 5}) == 3, "table row 4");
        check(longestConsecutive(new int[] {}) == 0, "table row 5");
        check(longestConsecutive(new int[] {Integer.MAX_VALUE, Integer.MIN_VALUE}) == 1, "table row 6");

        check(longestConsecutive(new int[] {100, 4, 200, 1, 3, 2}) == 4, "LC example 1");
        check(longestConsecutive(new int[] {0, 3, 7, 2, 5, 8, 4, 6, 0, 1}) == 9, "LC example 2");
        check(longestConsecutive(new int[] {}) == 0 && longestConsecutive(null) == 0, "empty/null");
        check(longestConsecutive(new int[] {42}) == 1, "single");
        check(longestConsecutive(new int[] {1, 2, 0, 1}) == 3, "duplicates");
        check(longestConsecutive(new int[] {-2, -1, 0, 5}) == 3, "negatives");
        check(longestConsecutive(new int[] {Integer.MAX_VALUE, Integer.MIN_VALUE}) == 1, "no wrap-around run");
        check(longestConsecutive(new int[] {Integer.MAX_VALUE - 1, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE + 1}) == 2,
              "extremes");
        check(longestConsecutiveBySorting(new int[] {Integer.MAX_VALUE, Integer.MIN_VALUE}) == 1, "sorting extremes");

        Random rnd = new Random(6);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(15);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(25) - 12;
            check(longestConsecutive(a) == longestConsecutiveBySorting(a), "random " + Arrays.toString(a));
        }
        System.out.println("PASS Day02_LongestConsecutive (" + checks + " checks)");
    }
}
