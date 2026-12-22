import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.function.IntPredicate;
import java.util.function.LongPredicate;

public class Day05_Templates {

    // <snippet firstTrue>
    /**
     * THE binary-search template. Precondition: pred is monotone on [lo, hi): false...false true...true.
     * Returns the smallest x in [lo, hi) with pred(x) == true, or hi if there is none.
     * Invariant: every x < lo is false; every x >= hi is true (or out of range).
     */
    static int firstTrue(int lo, int hi, IntPredicate pred) {
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;     // overflow-safe for lo >= 0; always lo <= mid < hi
            if (pred.test(mid)) {
                hi = mid;                     // mid may be the answer: keep it in range
            } else {
                lo = mid + 1;                 // mid is false: discard it and everything left of it
            }
        }
        return lo;                            // lo == hi: the boundary
    }

    /** Same template over a long domain (distinct name: an int/long overload is ambiguous with implicit lambdas). */
    static long firstTrueLong(long lo, long hi, LongPredicate pred) {
        while (lo < hi) {
            long mid = lo + (hi - lo) / 2;
            if (pred.test(mid)) hi = mid;
            else lo = mid + 1;
        }
        return lo;
    }
    // </snippet>

    // <snippet bounds>
    /** First index with a[i] >= target (a sorted ascending); a.length if none. == C++ lower_bound. */
    static int lowerBound(int[] a, int target) {
        return firstTrue(0, a.length, i -> a[i] >= target);
    }

    /** First index with a[i] > target; a.length if none. == C++ upper_bound. */
    static int upperBound(int[] a, int target) {
        return firstTrue(0, a.length, i -> a[i] > target);
    }

    /** Index of target or -1: lower bound, then confirm. */
    static int indexOf(int[] a, int target) {
        int i = lowerBound(a, target);
        return (i < a.length && a[i] == target) ? i : -1;
    }
    // </snippet>

    // <snippet topK>
    /** Top-k template: the k largest values, in descending order. O(n log k) time, O(k) space. */
    static List<Integer> topK(int[] values, int k) {
        if (k <= 0) return List.of();
        PriorityQueue<Integer> keep = new PriorityQueue<>();   // min-heap: root = weakest of the current top k
        for (int v : values) {
            if (keep.size() < k) {
                keep.offer(v);
            } else if (v > keep.peek()) {                     // beats the weakest: replace it
                keep.poll();
                keep.offer(v);
            }
        }
        List<Integer> result = new ArrayList<>(keep.size());
        while (!keep.isEmpty()) result.add(keep.poll());      // ascending
        return result.reversed();                             // Java 21 SequencedCollection view: descending
    }
    // </snippet>

    // <snippet jobOrder>
    record Job(String id, int priority, long submittedAt) { }

    /** Highest priority first; then earliest submitted; then id for a total, deterministic order. */
    static final Comparator<Job> JOB_ORDER =
        Comparator.comparingInt(Job::priority).reversed()        // reversed() here applies to priority only
                  .thenComparingLong(Job::submittedAt)
                  .thenComparing(Job::id);
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        int[] a = {1, 2, 2, 2, 5, 7};
        check(lowerBound(a, 2) == 1 && upperBound(a, 2) == 4, "bounds of 2");
        check(lowerBound(a, 0) == 0 && lowerBound(a, 8) == 6 && upperBound(a, 7) == 6, "bounds out of range");
        check(lowerBound(a, 3) == 4 && indexOf(a, 3) == -1 && indexOf(a, 5) == 4, "missing/present");
        check(lowerBound(new int[0], 1) == 0 && indexOf(new int[0], 1) == -1, "empty");
        check(firstTrueLong(0L, 3_000_000_000L, x -> x * x >= 4_000_000_000_000_000_000L) == 2_000_000_000L, "long domain");
        check(firstTrue(Integer.MAX_VALUE - 10, Integer.MAX_VALUE, x -> x >= Integer.MAX_VALUE - 3) == Integer.MAX_VALUE - 3,
            "no overflow near MAX_VALUE");
        check(firstTrue(5, 5, x -> true) == 5, "empty range returns hi");
        check(topK(new int[] {3, 1, 5, 12, 2, 11}, 3).equals(List.of(12, 11, 5)), "topK");
        check(topK(new int[] {3, 3, 3}, 5).equals(List.of(3, 3, 3)), "topK k > n");
        check(topK(new int[] {1}, 0).isEmpty(), "topK k = 0");

        List<Job> js = new ArrayList<>(List.of(
            new Job("c", 1, 100), new Job("b", 3, 200), new Job("a", 3, 200), new Job("d", 3, 50)));
        js.sort(JOB_ORDER);
        check(js.stream().map(Job::id).toList().equals(List.of("d", "a", "b", "c")), "job order");

        Random rnd = new Random(5);
        for (int t = 0; t < 20_000; t++) {
            int n = rnd.nextInt(20);
            int[] arr = new int[n];
            for (int i = 0; i < n; i++) arr[i] = rnd.nextInt(10);
            int[] sorted = arr.clone();
            Arrays.sort(sorted);
            int target = rnd.nextInt(12) - 1;
            int lb = 0;
            while (lb < n && sorted[lb] < target) lb++;
            int ub = 0;
            while (ub < n && sorted[ub] <= target) ub++;
            check(lowerBound(sorted, target) == lb && upperBound(sorted, target) == ub, "random bounds");
            int k = rnd.nextInt(n + 2);
            List<Integer> exp = new ArrayList<>();
            for (int i = n - 1; i >= 0 && exp.size() < k; i--) exp.add(sorted[i]);
            check(topK(arr, k).equals(exp), "random topK");
        }
        System.out.println("Day05_Templates: all " + checks + " checks passed");
    }
}
