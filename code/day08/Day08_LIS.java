import java.util.*;

/** LC 300 Longest Increasing Subsequence: O(n^2) DP, O(n log n) patience sorting, and reconstruction. */
public class Day08_LIS {

    // >>> lis-quadratic
    /** end[i] = length of the longest strictly increasing subsequence that ENDS at index i. */
    static int lisQuadratic(int[] a) {
        if (a == null || a.length == 0) return 0;
        int n = a.length, best = 1;
        int[] end = new int[n];
        for (int i = 0; i < n; i++) {
            end[i] = 1;                                  // a[i] alone
            for (int j = 0; j < i; j++) {
                if (a[j] < a[i]) end[i] = Math.max(end[i], end[j] + 1);
            }
            best = Math.max(best, end[i]);              // answer is the max over ALL end positions
        }
        return best;
    }
    // <<< lis-quadratic

    // >>> lis-patience
    /**
     * tails[k] = smallest possible tail value of any increasing subsequence of length k + 1 seen so far.
     * tails is strictly increasing, so each element is placed by binary search.
     */
    static int lisPatience(int[] a) {
        if (a == null) return 0;
        int[] tails = new int[a.length];
        int size = 0;
        for (int x : a) {
            int pos = lowerBound(tails, size, x);        // first tail >= x (strict increase)
            tails[pos] = x;                              // extend (pos == size) or lower an existing tail
            if (pos == size) size++;
        }
        return size;
    }

    /** First index in [0, size) with tails[i] >= x, or size if none. */
    private static int lowerBound(int[] tails, int size, int x) {
        int lo = 0, hi = size;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (tails[mid] < x) lo = mid + 1;
            else hi = mid;
        }
        return lo;
    }
    // <<< lis-patience

    // >>> lis-reconstruct
    /** O(n log n) with parent pointers: returns one longest strictly increasing subsequence. */
    static List<Integer> lisSequence(int[] a) {
        if (a == null || a.length == 0) return List.of();
        int n = a.length;
        int[] tailIdx = new int[n];                      // tailIdx[k] = index in a of the tail for length k + 1
        int[] parent = new int[n];                       // parent[i] = previous index in the chain ending at i
        int size = 0;
        for (int i = 0; i < n; i++) {
            int lo = 0, hi = size;
            while (lo < hi) {                            // lower bound on a[tailIdx[..]]
                int mid = (lo + hi) >>> 1;
                if (a[tailIdx[mid]] < a[i]) lo = mid + 1;
                else hi = mid;
            }
            parent[i] = lo > 0 ? tailIdx[lo - 1] : -1;
            tailIdx[lo] = i;
            if (lo == size) size++;
        }
        int[] seq = new int[size];
        for (int k = size - 1, i = tailIdx[size - 1]; k >= 0; k--, i = parent[i]) seq[k] = a[i];
        List<Integer> out = new ArrayList<>(size);
        for (int v : seq) out.add(v);
        return out;
    }
    // <<< lis-reconstruct

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static int bruteLis(int[] a) {
        int best = 0;
        for (int mask = 0; mask < (1 << a.length); mask++) {
            long prev = Long.MIN_VALUE;
            boolean ok = true;
            for (int i = 0; i < a.length && ok; i++) {
                if ((mask & (1 << i)) != 0) {
                    if (a[i] <= prev) ok = false;
                    prev = a[i];
                }
            }
            if (ok) best = Math.max(best, Integer.bitCount(mask));
        }
        return best;
    }

    private static boolean isStrictlyIncreasingSubsequence(List<Integer> s, int[] a) {
        for (int k = 1; k < s.size(); k++) if (s.get(k - 1) >= s.get(k)) return false;
        int j = 0;
        for (int i = 0; i < a.length && j < s.size(); i++) if (a[i] == s.get(j)) j++;
        return j == s.size();
    }

    public static void main(String[] args) {
        int[][] cases = {{10, 9, 2, 5, 3, 7, 101, 18}, {0, 1, 0, 3, 2, 3}, {7, 7, 7, 7}, {}, {42}, {5, 4, 3, 2, 1},
                {Integer.MIN_VALUE, Integer.MAX_VALUE}, {-3, -2, -5, -1}};
        int[] expect = {4, 4, 1, 0, 1, 1, 2, 3};
        for (int e = 0; e < cases.length; e++) {
            int[] a = cases[e];
            check(lisQuadratic(a) == expect[e], "quadratic " + Arrays.toString(a));
            check(lisPatience(a) == expect[e], "patience " + Arrays.toString(a));
            List<Integer> seq = lisSequence(a);
            check(seq.size() == expect[e] && isStrictlyIncreasingSubsequence(seq, a), "sequence " + Arrays.toString(a));
        }
        check(lisPatience(null) == 0 && lisQuadratic(null) == 0 && lisSequence(null).isEmpty(), "null");
        check(lisSequence(new int[]{10, 9, 2, 5, 3, 7, 101, 18}).equals(List.of(2, 3, 7, 18)), "specific sequence");
        check(lisSequence(new int[]{0, 1, 0, 3, 2, 3}).equals(List.of(0, 1, 2, 3)), "specific sequence 2");

        Random rnd = new Random(300);
        for (int trial = 0; trial < 3000; trial++) {
            int n = rnd.nextInt(15);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(8) - 3;   // small range forces duplicates
            int b = bruteLis(a);
            check(lisQuadratic(a) == b, "quadratic vs brute " + Arrays.toString(a));
            check(lisPatience(a) == b, "patience vs brute " + Arrays.toString(a));
            List<Integer> seq = lisSequence(a);
            check(seq.size() == b && isStrictlyIncreasingSubsequence(seq, a), "sequence vs brute");
        }
        for (int trial = 0; trial < 50; trial++) {
            int[] a = rnd.ints(2000, -1000, 1000).toArray();
            check(lisQuadratic(a) == lisPatience(a), "quadratic vs patience on n=2000");
        }
        System.out.println("Day08_LIS: all tests passed");
    }
}
