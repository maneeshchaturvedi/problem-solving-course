import java.util.Arrays;
import java.util.Random;
import java.util.function.IntPredicate;

public class Day05_SearchRange {

    // <snippet searchRange>
    /** LC 34: [first, last] index of target in an ascending array, or [-1, -1]. Two O(log n) searches. */
    static int[] searchRange(int[] sorted, int target) {
        int first = firstTrue(0, sorted.length, i -> sorted[i] >= target);
        if (first == sorted.length || sorted[first] != target) return new int[] {-1, -1};
        int afterLast = firstTrue(first, sorted.length, i -> sorted[i] > target);
        return new int[] {first, afterLast - 1};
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

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        check(Arrays.equals(searchRange(new int[] {5, 7, 7, 8, 8, 10}, 8), new int[] {3, 4}), "LC ex1");
        check(Arrays.equals(searchRange(new int[] {5, 7, 7, 8, 8, 10}, 6), new int[] {-1, -1}), "LC ex2");
        check(Arrays.equals(searchRange(new int[] {}, 0), new int[] {-1, -1}), "LC ex3");
        check(Arrays.equals(searchRange(new int[] {2, 2, 2}, 2), new int[] {0, 2}), "all target");
        check(Arrays.equals(searchRange(new int[] {1}, 2), new int[] {-1, -1}), "past end");
        Random rnd = new Random(34);
        for (int t = 0; t < 50_000; t++) {
            int[] a = new int[rnd.nextInt(20)];
            for (int i = 0; i < a.length; i++) a[i] = rnd.nextInt(8);
            Arrays.sort(a);
            int target = rnd.nextInt(10) - 1;
            int f = -1, l = -1;
            for (int i = 0; i < a.length; i++) if (a[i] == target) { if (f < 0) f = i; l = i; }
            check(Arrays.equals(searchRange(a, target), new int[] {f, l}), "random");
        }
        System.out.println("Day05_SearchRange: all " + checks + " checks passed");
    }
}
