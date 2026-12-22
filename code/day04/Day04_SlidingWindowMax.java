import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Random;

public class Day04_SlidingWindowMax {

    // <snippet maxSlidingWindow>
    /** result[i] = max(nums[i..i+k-1]) for every full window (LC 239). Requires 1 <= k <= nums.length. */
    static int[] maxSlidingWindow(int[] nums, int k) {
        int n = nums.length;
        if (n == 0) return new int[0];
        if (k < 1 || k > n) throw new IllegalArgumentException("need 1 <= k <= n, got k=" + k);
        int[] result = new int[n - k + 1];
        // Indices of "candidates": in window, and no later element >= them. Values strictly decreasing head->tail.
        Deque<Integer> candidates = new ArrayDeque<>();
        for (int i = 0; i < n; i++) {
            if (!candidates.isEmpty() && candidates.peekFirst() <= i - k) {
                candidates.pollFirst();                            // head slid out of the window
            }
            while (!candidates.isEmpty() && nums[candidates.peekLast()] <= nums[i]) {
                candidates.pollLast();                             // dominated by nums[i]: can never be a max again
            }
            candidates.offerLast(i);
            if (i >= k - 1) result[i - k + 1] = nums[candidates.peekFirst()];
        }
        return result;
    }
    // </snippet>

    // ---------------- test harness ----------------
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    static int[] brute(int[] a, int k) {
        int[] r = new int[a.length - k + 1];
        for (int i = 0; i + k <= a.length; i++) {
            int m = Integer.MIN_VALUE;
            for (int j = i; j < i + k; j++) m = Math.max(m, a[j]);
            r[i] = m;
        }
        return r;
    }

    public static void main(String[] args) {
        check(Arrays.equals(maxSlidingWindow(new int[] {1, 3, -1, -3, 5, 3, 6, 7}, 3), new int[] {3, 3, 5, 5, 6, 7}), "LC ex1");
        check(Arrays.equals(maxSlidingWindow(new int[] {1}, 1), new int[] {1}), "LC ex2");
        check(Arrays.equals(maxSlidingWindow(new int[] {}, 3), new int[] {}), "empty");
        check(Arrays.equals(maxSlidingWindow(new int[] {4, 2, 7}, 3), new int[] {7}), "k == n");
        check(Arrays.equals(maxSlidingWindow(new int[] {4, 2, 7}, 1), new int[] {4, 2, 7}), "k == 1");
        check(Arrays.equals(maxSlidingWindow(new int[] {5, 5, 5, 5}, 2), new int[] {5, 5, 5}), "duplicates");
        check(Arrays.equals(maxSlidingWindow(new int[] {9, 8, 7, 6}, 2), new int[] {9, 8, 7}), "decreasing");
        check(Arrays.equals(maxSlidingWindow(new int[] {Integer.MIN_VALUE, Integer.MIN_VALUE}, 1),
            new int[] {Integer.MIN_VALUE, Integer.MIN_VALUE}), "min values");
        boolean threw = false;
        try { maxSlidingWindow(new int[] {1, 2}, 3); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "k > n rejected");
        Random rnd = new Random(239);
        for (int t = 0; t < 20_000; t++) {
            int n = 1 + rnd.nextInt(30);
            int k = 1 + rnd.nextInt(n);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(8) - 4;
            check(Arrays.equals(maxSlidingWindow(a, k), brute(a, k)), "random " + Arrays.toString(a) + " k=" + k);
        }
        System.out.println("Day04_SlidingWindowMax: all " + checks + " checks passed");
    }
}
