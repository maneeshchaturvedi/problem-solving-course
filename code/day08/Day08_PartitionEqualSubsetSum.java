import java.util.*;

/** Practice P5: LC 416 Partition Equal Subset Sum (0/1 subset-sum, 1-D reverse iteration). */
public class Day08_PartitionEqualSubsetSum {

    // >>> partition-equal
    /** Can the positive values be split into two groups of equal sum? Equivalent: is there a subset summing to total/2? */
    static boolean canPartition(int[] nums) {
        if (nums == null) return false;
        long total = 0;
        for (int x : nums) total += x;
        if (total % 2 != 0) return false;                // odd totals can never split evenly
        int half = (int) (total / 2);                    // assumes total/2 fits in memory as an array size
        boolean[] reachable = new boolean[half + 1];
        reachable[0] = true;                             // empty subset
        for (int x : nums) {
            for (int s = half; s >= x; s--) {            // reverse: each element used at most once
                if (reachable[s - x]) reachable[s] = true;
            }
            if (reachable[half]) return true;            // early exit
        }
        return reachable[half];
    }
    // <<< partition-equal

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static boolean brute(int[] a) {
        long total = 0;
        for (int x : a) total += x;
        for (int mask = 0; mask < (1 << a.length); mask++) {
            long sum = 0;
            for (int i = 0; i < a.length; i++) if ((mask & (1 << i)) != 0) sum += a[i];
            if (2 * sum == total) return true;
        }
        return false;
    }

    public static void main(String[] args) {
        check(canPartition(new int[]{1, 5, 11, 5}), "LC ex 1");
        check(!canPartition(new int[]{1, 2, 3, 5}), "LC ex 2");
        check(canPartition(new int[]{}), "empty: 0 = 0 + 0");
        check(!canPartition(new int[]{7}), "single");
        check(canPartition(new int[]{4, 4}), "pair");
        check(!canPartition(new int[]{2, 2, 3, 5}), "even total but impossible");
        check(!canPartition(null), "null");
        Random rnd = new Random(416);
        for (int trial = 0; trial < 3000; trial++) {
            int n = rnd.nextInt(13);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = 1 + rnd.nextInt(15);
            check(canPartition(a) == brute(a), "vs brute: " + Arrays.toString(a));
        }
        System.out.println("Day08_PartitionEqualSubsetSum: all tests passed");
    }
}
