import java.util.*;

/** Exercise 5: Range Sum Query - Immutable (LeetCode 303). */
public class Day02_P6_RangeSumQuery {

    // @begin solution
    static final class NumArray {
        private final long[] prefix;   // prefix[i] = nums[0] + ... + nums[i-1]

        NumArray(int[] nums) {
            prefix = new long[nums.length + 1];
            for (int i = 0; i < nums.length; i++) {
                prefix[i + 1] = prefix[i] + nums[i];
            }
        }

        /** Inclusive range [left, right]; O(1) per query after O(n) preprocessing. */
        long sumRange(int left, int right) {
            if (left < 0 || right >= prefix.length - 1 || left > right) {
                throw new IllegalArgumentException("bad range [" + left + ", " + right + "]");
            }
            return prefix[right + 1] - prefix[left];
        }
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        // Operation sequence of Exercise 5: every step asserted exactly.
        NumArray ops = new NumArray(new int[] {-2, 0, 3, -5, 2, -1});
        check(Arrays.equals(ops.prefix, new long[] {0, -2, -2, 1, -4, -2, -3}), "op step 1 (prefix)");
        check(ops.sumRange(0, 2) == 1, "op step 2");
        check(ops.sumRange(2, 5) == -1, "op step 3");
        check(ops.sumRange(0, 5) == -3, "op step 4");
        check(ops.sumRange(3, 3) == -5, "op step 5");
        boolean rejected = false;
        try { ops.sumRange(4, 2); } catch (IllegalArgumentException e) { rejected = true; }
        check(rejected, "op step 6");
        check(new NumArray(new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE}).sumRange(0, 2)
              == 6_442_450_941L, "op step 7-8");

        NumArray dv = new NumArray(new int[] {-2, 0, 3, -5, 2, -1});
        check(dv.sumRange(0, 2) == 1 && dv.sumRange(2, 5) == -1 && dv.sumRange(0, 5) == -3, "LC example");
        check(dv.sumRange(3, 3) == -5, "single cell");
        boolean threw = false;
        try { dv.sumRange(4, 2); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "invalid range rejected");
        NumArray big = new NumArray(new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE});
        check(big.sumRange(0, 2) == 3L * Integer.MAX_VALUE, "no overflow");
        Random rnd = new Random(15);
        for (int iter = 0; iter < 3000; iter++) {
            int n = 1 + rnd.nextInt(12);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(201) - 100;
            NumArray q = new NumArray(a);
            for (int l = 0; l < n; l++) {
                long s = 0;
                for (int r = l; r < n; r++) {
                    s += a[r];
                    check(q.sumRange(l, r) == s, "random range");
                }
            }
        }
        System.out.println("PASS Day02_P6_RangeSumQuery (" + checks + " checks)");
    }
}
