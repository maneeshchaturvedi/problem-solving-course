import java.util.*;
import java.util.function.*;

/**
 * Day 8 pattern templates: backtracking skeleton, memoization (array and packed-long HashMap keys),
 * bottom-up tabulation, and running deep recursion on a thread with a larger stack.
 */
public class Day08_Templates {

    // >>> backtrack-template
    /** Template instance: all k-element combinations of 1..n (LC 77 Combinations). Assumes n >= 0. */
    static List<List<Integer>> combine(int n, int k) {
        List<List<Integer>> out = new ArrayList<>();
        if (k < 0 || k > n) return out;
        backtrack(1, n, k, new ArrayList<>(), out);
        return out;
    }

    private static void backtrack(int start, int n, int k, List<Integer> path, List<List<Integer>> out) {
        if (path.size() == k) {                          // goal test
            out.add(new ArrayList<>(path));              // record a COPY; path keeps mutating
            return;
        }
        int stillNeeded = k - path.size();
        for (int x = start; x <= n - stillNeeded + 1; x++) {   // prune: leave room for remaining picks
            path.add(x);                                 // choose
            backtrack(x + 1, n, k, path, out);           // explore
            path.remove(path.size() - 1);                // un-choose (restore state for next sibling)
        }
    }
    // <<< backtrack-template

    // >>> memo-array-template
    /**
     * Number of monotone (right/down) paths from (0,0) to (r,c) avoiding blocked cells.
     * Top-down with an array memo: state fits in small dense integer ranges.
     */
    static long countPathsMemo(boolean[][] blocked) {
        int rows = blocked.length, cols = blocked[0].length;
        long[][] memo = new long[rows][cols];
        for (long[] row : memo) Arrays.fill(row, -1L);   // -1 = "not computed"; 0 is a legal answer
        return paths(blocked, rows - 1, cols - 1, memo);
    }

    private static long paths(boolean[][] blocked, int r, int c, long[][] memo) {
        if (r < 0 || c < 0 || blocked[r][c]) return 0;  // base: off-grid or wall
        if (r == 0 && c == 0) return 1;                 // base: the start cell
        if (memo[r][c] != -1L) return memo[r][c];
        long ways = paths(blocked, r - 1, c, memo) + paths(blocked, r, c - 1, memo);
        memo[r][c] = ways;
        return ways;
    }
    // <<< memo-array-template

    // >>> memo-map-template
    /** Same recurrence, memoised in a HashMap with two ints packed into one long key. */
    static long countPathsMapMemo(boolean[][] blocked) {
        return pathsMap(blocked, blocked.length - 1, blocked[0].length - 1, new HashMap<>());
    }

    static long key(int a, int b) {
        return ((long) a << 32) | (b & 0xFFFFFFFFL);    // mask b: a negative int must not smear the high bits
    }

    private static long pathsMap(boolean[][] blocked, int r, int c, Map<Long, Long> memo) {
        if (r < 0 || c < 0 || blocked[r][c]) return 0;
        if (r == 0 && c == 0) return 1;
        long k = key(r, c);
        Long cached = memo.get(k);                       // get + null-check: never computeIfAbsent
        if (cached != null) return cached;              // with a recursive mapping function
        long ways = pathsMap(blocked, r - 1, c, memo) + pathsMap(blocked, r, c - 1, memo);
        memo.put(k, ways);
        return ways;
    }
    // <<< memo-map-template

    // >>> tabulation-template
    /** Bottom-up: fill in an order where every dependency (up, left) is already computed. */
    static long countPathsTab(boolean[][] blocked) {
        int rows = blocked.length, cols = blocked[0].length;
        long[] dp = new long[cols];                      // dp[c] = ways to reach (current row, c)
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (blocked[r][c]) dp[c] = 0;
                else if (r == 0 && c == 0) dp[c] = 1;
                else if (c > 0) dp[c] += dp[c - 1];      // dp[c] still holds "from above"
                // c == 0: dp[0] keeps the value from the row above
            }
        }
        return dp[cols - 1];
    }
    // <<< tabulation-template

    // >>> big-stack-template
    /** Run a deep recursion on a thread whose stack is stackBytes (a hint the JVM may round). */
    static <T> T runWithStack(long stackBytes, Supplier<T> task) {
        Object[] result = new Object[1];
        Throwable[] failure = new Throwable[1];
        Thread t = new Thread(null, () -> {
            try {
                result[0] = task.get();
            } catch (Throwable e) {
                failure[0] = e;
            }
        }, "deep-recursion", stackBytes);
        t.start();
        try {
            t.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted", e);
        }
        if (failure[0] != null) throw new IllegalStateException("task failed", failure[0]);
        @SuppressWarnings("unchecked") T value = (T) result[0];
        return value;
    }
    // <<< big-stack-template

    /** Deliberately deep, non-tail recursion used to exercise runWithStack. */
    static long sumTo(int n) {
        return n == 0 ? 0 : n + sumTo(n - 1);
    }

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static long binom(int n, int k) {
        long r = 1;
        for (int i = 1; i <= k; i++) r = r * (n - k + i) / i;   // exact at every step
        return r;
    }

    private static long bruteCount(boolean[][] b, int r, int c) {
        if (r >= b.length || c >= b[0].length || b[r][c]) return 0;
        if (r == b.length - 1 && c == b[0].length - 1) return 1;
        return bruteCount(b, r + 1, c) + bruteCount(b, r, c + 1);
    }

    public static void main(String[] args) {
        // combine
        check(combine(4, 2).toString().equals("[[1, 2], [1, 3], [1, 4], [2, 3], [2, 4], [3, 4]]"), "combine(4,2)");
        check(combine(3, 0).toString().equals("[[]]"), "combine k=0");
        check(combine(0, 0).toString().equals("[[]]"), "combine n=0,k=0");
        check(combine(2, 3).isEmpty(), "combine k>n");
        check(combine(3, -1).isEmpty(), "combine k<0");
        for (int n = 0; n <= 12; n++)
            for (int k = 0; k <= n; k++) {
                List<List<Integer>> got = combine(n, k);
                check(got.size() == binom(n, k), "C(" + n + "," + k + ")");
                check(new HashSet<>(got).size() == got.size(), "distinct combos");
                for (List<Integer> combo : got)
                    for (int i = 1; i < combo.size(); i++) check(combo.get(i - 1) < combo.get(i), "increasing");
            }

        // key packing
        check(key(1, -1) != key(0, -1) && key(-1, 5) != key(0, 5), "negative components are distinct");
        check(key(3, 7) == ((3L << 32) | 7L), "positive packing");
        Set<Long> keys = new HashSet<>();
        for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) keys.add(key(a, b));
        check(keys.size() == 49, "packing is injective on a small range");

        // path counting: open grid equals binomial; random grids vs brute force
        boolean[][] open = new boolean[10][12];
        check(countPathsMemo(open) == binom(20, 9), "open grid memo");
        check(countPathsMapMemo(open) == binom(20, 9), "open grid map");
        check(countPathsTab(open) == binom(20, 9), "open grid tab");
        boolean[][] single = new boolean[1][1];
        check(countPathsMemo(single) == 1 && countPathsTab(single) == 1 && countPathsMapMemo(single) == 1, "1x1");
        boolean[][] startBlocked = {{true, false}, {false, false}};
        check(countPathsMemo(startBlocked) == 0 && countPathsTab(startBlocked) == 0
                && countPathsMapMemo(startBlocked) == 0, "start blocked");
        Random rnd = new Random(8);
        for (int trial = 0; trial < 2000; trial++) {
            int rows = 1 + rnd.nextInt(6), cols = 1 + rnd.nextInt(6);
            boolean[][] g = new boolean[rows][cols];
            for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) g[r][c] = rnd.nextInt(4) == 0;
            long expect = bruteCount(g, 0, 0);
            check(countPathsMemo(g) == expect, "memo vs brute");
            check(countPathsMapMemo(g) == expect, "map vs brute");
            check(countPathsTab(g) == expect, "tab vs brute");
        }

        // deep recursion: 1,000,000 frames on a 512 MB stack
        long deep = runWithStack(512L * 1024 * 1024, () -> sumTo(1_000_000));
        check(deep == 1_000_000L * 1_000_001L / 2, "deep recursion on big stack");
        try {
            sumTo(1_000_000);
            System.out.println("  (note) default main-thread stack survived depth 1e6 on this JVM");
        } catch (StackOverflowError e) {
            System.out.println("  (note) default stack overflowed at depth 1e6, as expected");
        }

        System.out.println("Day08_Templates: all tests passed");
    }
}
