import java.util.Arrays;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class Day05_KthLargest {

    // <snippet kthLargestHeap>
    /** k-th largest (1-based, duplicates count separately). O(n log k) time, O(k) space; streams well. */
    static int kthLargestHeap(int[] nums, int k) {
        if (k < 1 || k > nums.length) throw new IllegalArgumentException("need 1 <= k <= n");
        PriorityQueue<Integer> largestK = new PriorityQueue<>(k);  // min-heap; root = k-th largest so far
        for (int x : nums) {
            if (largestK.size() < k) {
                largestK.offer(x);
            } else if (x > largestK.peek()) {
                largestK.poll();
                largestK.offer(x);
            }
        }
        return largestK.peek();
    }
    // </snippet>

    // <snippet kthLargestQuickselect>
    /** Quickselect with random pivot + 3-way partition: expected O(n), worst O(n^2), O(1) extra (on a copy). */
    static int kthLargestQuickselect(int[] nums, int k) {
        if (k < 1 || k > nums.length) throw new IllegalArgumentException("need 1 <= k <= n");
        int[] a = nums.clone();                 // do not reorder the caller's array
        int target = a.length - k;                     // k-th largest == index n-k in ascending order
        int lo = 0;
        int hi = a.length - 1;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        while (true) {
            int pivot = a[lo + random.nextInt(hi - lo + 1)];
            // Dutch national flag: a[lo..lt-1] < pivot, a[lt..gt] == pivot, a[gt+1..hi] > pivot
            int lt = lo;
            int i = lo;
            int gt = hi;
            while (i <= gt) {
                if (a[i] < pivot) swap(a, lt++, i++);
                else if (a[i] > pivot) swap(a, i, gt--);
                else i++;
            }
            if (target < lt) hi = lt - 1;
            else if (target > gt) lo = gt + 1;
            else return pivot;                         // target lands in the "== pivot" block
        }
    }

    private static void swap(int[] a, int i, int j) {
        int tmp = a[i];
        a[i] = a[j];
        a[j] = tmp;
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        check(kthLargestHeap(new int[] {3, 2, 1, 5, 6, 4}, 2) == 5, "LC ex1 heap");
        check(kthLargestQuickselect(new int[] {3, 2, 1, 5, 6, 4}, 2) == 5, "LC ex1 qs");
        check(kthLargestHeap(new int[] {3, 2, 3, 1, 2, 4, 5, 5, 6}, 4) == 4, "LC ex2 heap");
        check(kthLargestQuickselect(new int[] {3, 2, 3, 1, 2, 4, 5, 5, 6}, 4) == 4, "LC ex2 qs");
        check(kthLargestHeap(new int[] {7}, 1) == 7 && kthLargestQuickselect(new int[] {7}, 1) == 7, "single");
        check(kthLargestHeap(new int[] {3, 3, 1}, 2) == 3 && kthLargestQuickselect(new int[] {3, 3, 1}, 2) == 3,
            "duplicates count separately");
        int[] same = new int[100_000];
        Arrays.fill(same, 9);
        check(kthLargestQuickselect(same, 50_000) == 9, "all equal: 3-way partition finishes in one round");
        check(kthLargestHeap(new int[] {Integer.MIN_VALUE, Integer.MAX_VALUE}, 2) == Integer.MIN_VALUE, "extremes");
        int[] orig = {5, 1, 4};
        kthLargestQuickselect(orig, 1);
        check(Arrays.equals(orig, new int[] {5, 1, 4}), "input not mutated");
        boolean threw = false;
        try { kthLargestHeap(new int[] {1}, 2); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "k > n rejected");
        Random rnd = new Random(215);
        for (int t = 0; t < 20_000; t++) {
            int n = 1 + rnd.nextInt(40);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(15) - 7;
            int k = 1 + rnd.nextInt(n);
            int[] s = a.clone();
            Arrays.sort(s);
            int exp = s[n - k];
            check(kthLargestHeap(a, k) == exp, "random heap");
            check(kthLargestQuickselect(a, k) == exp, "random quickselect");
        }
        System.out.println("Day05_KthLargest: all " + checks + " checks passed");
    }
}
