import java.util.*;

/** Problem 6: Subarray Sum Equals K (LeetCode 560). */
public class Day02_SubarraySumK {

    // @begin brute
    /** O(n^2): fix the start, extend the end, keep a running sum. */
    static long subarraySumBrute(int[] nums, int k) {
        long count = 0;
        for (int start = 0; start < nums.length; start++) {
            long sum = 0;
            for (int end = start; end < nums.length; end++) {
                sum += nums[end];
                if (sum == k) {
                    count++;
                }
            }
        }
        return count;
    }
    // @end

    // @begin solution
    /**
     * Number of non-empty contiguous subarrays whose sum is exactly k. Values may be negative,
     * which rules out a sliding window. O(n) expected time, O(n) space.
     */
    static long subarraySum(int[] nums, int k) {
        if (nums == null) {
            return 0;
        }
        Map<Long, Integer> prefixCount = new HashMap<>();
        prefixCount.put(0L, 1);            // the empty prefix: lets subarrays that start at index 0 be counted
        long prefix = 0;
        long count = 0;
        for (int v : nums) {
            prefix += v;
            // subarray (i, j] sums to k  <=>  prefix_i == prefix_j - k
            count += prefixCount.getOrDefault(prefix - k, 0);
            prefixCount.merge(prefix, 1, Integer::sum);   // record AFTER counting: subarrays must be non-empty
        }
        return count;
    }
    // @end

    // ---------------------------------------------------------------- tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        // Sample input/output of Problem 6: every row asserted exactly.
        check(subarraySum(new int[] {1, 1, 1}, 2) == 2, "table row 1");
        check(subarraySum(new int[] {1, 2, 3}, 3) == 2, "table row 2");
        check(subarraySum(new int[] {1, -1, 1, -1}, 0) == 4, "table row 3");
        check(subarraySum(new int[] {0, 0, 0}, 0) == 6, "table row 4");
        check(subarraySum(new int[] {}, 0) == 0, "table row 5");
        check(subarraySum(new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE, -Integer.MAX_VALUE}, Integer.MAX_VALUE) == 3,
              "table row 6");

        check(subarraySum(new int[] {1, 1, 1}, 2) == 2, "LC example 1");
        check(subarraySum(new int[] {1, 2, 3}, 3) == 2, "LC example 2");
        check(subarraySum(new int[] {}, 0) == 0, "empty, k=0 (no non-empty subarray)");
        check(subarraySum(null, 0) == 0, "null");
        check(subarraySum(new int[] {5}, 5) == 1 && subarraySum(new int[] {5}, 4) == 0, "single");
        check(subarraySum(new int[] {0, 0, 0}, 0) == 6, "zeros: n(n+1)/2");
        check(subarraySum(new int[] {1, -1, 1, -1}, 0) == 4, "negatives");
        check(subarraySum(new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE, -Integer.MAX_VALUE}, Integer.MAX_VALUE) == 3,
              "long prefix: no overflow");
        int[] zeros = new int[20000];
        check(subarraySum(zeros, 0) == 20000L * 20001 / 2, "large count");

        Random rnd = new Random(5);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(15);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(11) - 5;
            int k = rnd.nextInt(11) - 5;
            check(subarraySum(a, k) == subarraySumBrute(a, k), "random " + Arrays.toString(a) + " k=" + k);
        }
        System.out.println("PASS Day02_SubarraySumK (" + checks + " checks)");
    }
}
