import java.util.Random;
import java.util.function.IntPredicate;

public class Day05_SearchRotated {

    // <snippet searchRotated>
    /** LC 33: distinct values, ascending array rotated at an unknown pivot. Two applications of firstTrue. */
    static int search(int[] nums, int target) {
        int n = nums.length;
        if (n == 0) return -1;
        int last = nums[n - 1];
        // 1. Index of the minimum = first index whose value is <= the last value (monotone: F..F T..T).
        int start = firstTrue(0, n, i -> nums[i] <= last);
        // 2. target is in the right-hand run [start, n) iff target <= last; otherwise in [0, start).
        int lo = (target <= last) ? start : 0;
        int hi = (target <= last) ? n : start;
        int i = firstTrue(lo, hi, j -> nums[j] >= target);
        return (i < hi && nums[i] == target) ? i : -1;
    }

    private static int firstTrue(int lo, int hi, IntPredicate pred) {
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (pred.test(mid)) hi = mid;
            else lo = mid + 1;
        }
        return lo;
    }
    // </snippet>

    // <snippet searchRotatedOnePass>
    /** One-pass alternative: at every step at least one half [lo..mid] or [mid..hi] is sorted. */
    static int searchOnePass(int[] nums, int target) {
        int lo = 0;
        int hi = nums.length - 1;                           // closed interval [lo, hi]
        while (lo <= hi) {
            int mid = lo + (hi - lo) / 2;
            if (nums[mid] == target) return mid;
            if (nums[lo] <= nums[mid]) {                     // left half sorted ("<=": lo may equal mid)
                if (nums[lo] <= target && target < nums[mid]) hi = mid - 1;
                else lo = mid + 1;
            } else {                                       // right half sorted
                if (nums[mid] < target && target <= nums[hi]) lo = mid + 1;
                else hi = mid - 1;
            }
        }
        return -1;
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        int[] ex = {4, 5, 6, 7, 0, 1, 2};
        check(search(ex, 0) == 4 && searchOnePass(ex, 0) == 4, "LC ex1");
        check(search(ex, 3) == -1 && searchOnePass(ex, 3) == -1, "LC ex2");
        check(search(new int[] {1}, 0) == -1 && searchOnePass(new int[] {1}, 0) == -1, "LC ex3");
        check(search(new int[] {}, 5) == -1 && searchOnePass(new int[] {}, 5) == -1, "empty");
        check(search(new int[] {1, 3}, 3) == 1 && search(new int[] {3, 1}, 1) == 1, "two elements");
        check(search(new int[] {Integer.MIN_VALUE, Integer.MAX_VALUE}, Integer.MAX_VALUE) == 1, "extremes");
        Random rnd = new Random(33);
        for (int t = 0; t < 20_000; t++) {
            int n = rnd.nextInt(20);
            int[] sorted = new int[n];
            int v = rnd.nextInt(5) - 30;
            for (int i = 0; i < n; i++) { v += 1 + rnd.nextInt(3); sorted[i] = v; }
            int rot = n == 0 ? 0 : rnd.nextInt(n);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = sorted[(i + rot) % n];
            for (int q = 0; q < 5; q++) {
                int target = rnd.nextInt(80) - 35;
                int exp = -1;
                for (int i = 0; i < n; i++) if (a[i] == target) exp = i;
                check(search(a, target) == exp, "random two-phase");
                check(searchOnePass(a, target) == exp, "random one-pass");
            }
        }
        System.out.println("Day05_SearchRotated: all " + checks + " checks passed");
    }
}
