import java.util.*;

/** Day 03 pattern templates: opposite-end, read/write, fast/slow pointers; fixed and variable windows. */
public class Day03_Patterns {

    // @begin opposite
    /** Opposite ends on a SORTED array (LC 167): indices {i, j}, i < j, with a[i] + a[j] == target, or {}. */
    static int[] pairWithSumSorted(int[] sorted, int target) {
        int lo = 0, hi = sorted.length - 1;
        while (lo < hi) {
            long sum = (long) sorted[lo] + sorted[hi];
            if (sum == target) {
                return new int[] {lo, hi};
            } else if (sum < target) {
                lo++;          // sorted[lo] is too small even with the largest partner: discard it
            } else {
                hi--;          // sorted[hi] is too large even with the smallest partner: discard it
            }
        }
        return new int[0];
    }
    // @end

    // @begin readwrite
    /** Read/write pointers (LC 27): compact in place, keeping order; returns the new logical length. */
    static int removeAll(int[] a, int unwanted) {
        int write = 0;                               // invariant: a[0..write) is the kept output so far
        for (int read = 0; read < a.length; read++) {
            if (a[read] != unwanted) {
                a[write++] = a[read];
            }
        }
        return write;
    }
    // @end

    // @begin fastslow
    /**
     * Fast/slow (Floyd) on an implicit linked list i -> a[i] (LC 287). Precondition: a has n + 1 values
     * in [1, n], so a duplicate exists. Phase 1 finds a meeting point inside the cycle; phase 2 finds its entry,
     * which is the duplicated value. O(n) time, O(1) space, array not modified.
     */
    static int findDuplicate(int[] a) {
        int slow = a[0], fast = a[a[0]];
        while (slow != fast) {
            slow = a[slow];
            fast = a[a[fast]];
        }
        slow = 0;
        while (slow != fast) {
            slow = a[slow];
            fast = a[fast];
        }
        return slow;
    }
    // @end

    // @begin fixed
    /** Fixed window: the maximum sum of k consecutive elements. O(n). Requires 1 <= k <= n. */
    static long maxSumWindow(int[] nums, int k) {
        if (k <= 0 || k > nums.length) {
            throw new IllegalArgumentException("need 1 <= k <= n");
        }
        long window = 0;
        for (int i = 0; i < k; i++) {
            window += nums[i];
        }
        long best = window;
        for (int right = k; right < nums.length; right++) {
            window += nums[right] - (long) nums[right - k];       // slide: add the newcomer, drop the oldest
            best = Math.max(best, window);
        }
        return best;
    }
    // @end

    // @begin longest
    /**
     * Variable window, "longest valid": longest subarray whose sum is at most limit.
     * Requires non-negative values, so shrinking a window can only make it more valid (monotonicity).
     */
    static int longestSumAtMost(int[] nums, long limit) {
        long windowSum = 0;
        int best = 0;
        int left = 0;
        for (int right = 0; right < nums.length; right++) {
            windowSum += nums[right];                    // 1. expand: admit nums[right]
            while (windowSum > limit) {                  // 2. shrink while invalid (left may pass right: empty window)
                windowSum -= nums[left++];
            }
            best = Math.max(best, right - left + 1);     // 3. window [left, right] is valid: record
        }
        return best;
    }
    // @end

    // @begin shortest
    /** Variable window, "shortest valid" (LC 209): shortest run with sum >= target; 0 if none. Non-negative values. */
    static int minSubArrayLen(int[] nums, long target) {
        long windowSum = 0;
        int best = Integer.MAX_VALUE;
        int left = 0;
        for (int right = 0; right < nums.length; right++) {
            windowSum += nums[right];                    // 1. expand
            while (left <= right && windowSum >= target) {   // 2. while VALID: record, then shrink to try shorter
                best = Math.min(best, right - left + 1);
                windowSum -= nums[left++];
            }
        }
        return best == Integer.MAX_VALUE ? 0 : best;
    }
    // @end

    // ---------------------------------------------------------------- tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        check(Arrays.equals(pairWithSumSorted(new int[] {2, 7, 11, 15}, 9), new int[] {0, 1}), "LC 167");
        check(pairWithSumSorted(new int[] {}, 1).length == 0 && pairWithSumSorted(new int[] {1}, 2).length == 0, "tiny");
        check(Arrays.equals(pairWithSumSorted(new int[] {Integer.MIN_VALUE, Integer.MAX_VALUE}, -1), new int[] {0, 1}), "extremes");

        int[] r = {3, 2, 2, 3};
        check(removeAll(r, 3) == 2 && r[0] == 2 && r[1] == 2, "LC 27 ex1");
        int[] r2 = {0, 1, 2, 2, 3, 0, 4, 2};
        check(removeAll(r2, 2) == 5 && Arrays.equals(Arrays.copyOf(r2, 5), new int[] {0, 1, 3, 0, 4}), "LC 27 ex2");
        check(removeAll(new int[] {}, 1) == 0, "empty");

        check(findDuplicate(new int[] {1, 3, 4, 2, 2}) == 2, "LC 287 ex1");
        check(findDuplicate(new int[] {3, 1, 3, 4, 2}) == 3, "LC 287 ex2");
        check(findDuplicate(new int[] {3, 3, 3, 3, 3}) == 3, "LC 287 all same");
        check(findDuplicate(new int[] {1, 1}) == 1, "LC 287 smallest");

        check(maxSumWindow(new int[] {1, 4, 2, 10, 23, 3, 1, 0, 20}, 4) == 39, "fixed window");
        check(maxSumWindow(new int[] {-1, -2}, 1) == -1, "fixed negative");

        check(longestSumAtMost(new int[] {3, 1, 2, 7, 1, 1}, 6) == 3, "longest sum at most limit");
        check(longestSumAtMost(new int[] {9, 9}, 5) == 0, "nothing fits");
        check(longestSumAtMost(new int[] {}, 5) == 0, "empty");
        check(longestSumAtMost(new int[] {0, 0, 0}, 0) == 3, "zero costs");

        check(minSubArrayLen(new int[] {2, 3, 1, 2, 4, 3}, 7) == 2, "LC 209 ex1");
        check(minSubArrayLen(new int[] {1, 4, 4}, 4) == 1, "LC 209 ex2");
        check(minSubArrayLen(new int[] {1, 1, 1, 1, 1, 1, 1, 1}, 11) == 0, "LC 209 ex3");
        check(minSubArrayLen(new int[] {5}, 0) == 1, "target 0: any non-empty window");

        Random rnd = new Random(21);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(12);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(8);
            long budget = rnd.nextInt(15);
            int bestLong = 0, bestShort = Integer.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                long s = 0;
                for (int j = i; j < n; j++) {
                    s += a[j];
                    if (s <= budget) bestLong = Math.max(bestLong, j - i + 1);
                    if (s >= budget) bestShort = Math.min(bestShort, j - i + 1);
                }
            }
            check(longestSumAtMost(a, budget) == bestLong, "random longest " + Arrays.toString(a));
            check(minSubArrayLen(a, budget) == (bestShort == Integer.MAX_VALUE ? 0 : bestShort), "random shortest " + Arrays.toString(a));
            if (n > 0) {
                int k = 1 + rnd.nextInt(n);
                long best = Long.MIN_VALUE;
                for (int i = 0; i + k <= n; i++) {
                    long s = 0;
                    for (int j = i; j < i + k; j++) s += a[j];
                    best = Math.max(best, s);
                }
                check(maxSumWindow(a, k) == best, "random fixed");
            }
            int[] sorted = a.clone();
            Arrays.sort(sorted);
            int t = rnd.nextInt(15);
            boolean exists = false;
            for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) if (sorted[i] + sorted[j] == t) exists = true;
            int[] p = pairWithSumSorted(sorted, t);
            check(exists == (p.length == 2), "random pair existence");
            if (p.length == 2) check(p[0] < p[1] && sorted[p[0]] + sorted[p[1]] == t, "random pair valid");
            // findDuplicate: n+1 values in [1, n]
            int m = 1 + rnd.nextInt(8);
            int[] d = new int[m + 1];
            for (int i = 0; i <= m; i++) d[i] = 1 + rnd.nextInt(m);
            Set<Integer> dups = new HashSet<>(), seen = new HashSet<>();
            for (int x : d) if (!seen.add(x)) dups.add(x);
            // LC 287 promises exactly one repeated value; Floyd returns SOME duplicate in general
            check(dups.contains(findDuplicate(d)), "random findDuplicate " + Arrays.toString(d));
        }
        System.out.println("PASS Day03_Patterns (" + checks + " checks)");
    }
}
