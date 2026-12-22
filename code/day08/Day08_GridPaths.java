import java.util.*;

/** Practice P4: LC 62 Unique Paths and LC 64 Minimum Path Sum (1-D rolling rows). */
public class Day08_GridPaths {

    // >>> unique-paths
    /** Right/down moves from top-left to bottom-right of an m x n grid. dp[c] += dp[c - 1] row by row. */
    static long uniquePaths(int m, int n) {
        if (m <= 0 || n <= 0) return 0;
        long[] dp = new long[n];
        Arrays.fill(dp, 1);                              // first row: exactly one way to each cell
        for (int r = 1; r < m; r++) {
            for (int c = 1; c < n; c++) dp[c] += dp[c - 1];   // from above (old dp[c]) + from left
        }
        return dp[n - 1];
    }
    // <<< unique-paths

    // >>> min-path-sum
    /** Cheapest right/down path; negative costs are fine (moves form a DAG). dp[r][c] = grid[r][c] + min(up, left). */
    static long minPathSum(int[][] grid) {
        if (grid == null || grid.length == 0 || grid[0].length == 0) throw new IllegalArgumentException("empty grid");
        int rows = grid.length, cols = grid[0].length;
        long[] dp = new long[cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (r == 0 && c == 0) dp[c] = grid[0][0];
                else if (r == 0) dp[c] = dp[c - 1] + grid[r][c];            // only from the left
                else if (c == 0) dp[c] = dp[c] + grid[r][c];                // only from above
                else dp[c] = Math.min(dp[c], dp[c - 1]) + grid[r][c];
            }
        }
        return dp[cols - 1];
    }
    // <<< min-path-sum

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static long binom(int n, int k) {
        long r = 1;
        for (int i = 1; i <= k; i++) r = r * (n - k + i) / i;
        return r;
    }

    private static long bruteMin(int[][] g, int r, int c) {
        long here = g[r][c];
        boolean lastRow = r == g.length - 1, lastCol = c == g[0].length - 1;
        if (lastRow && lastCol) return here;
        if (lastRow) return here + bruteMin(g, r, c + 1);
        if (lastCol) return here + bruteMin(g, r + 1, c);
        return here + Math.min(bruteMin(g, r + 1, c), bruteMin(g, r, c + 1));
    }

    public static void main(String[] args) {
        check(uniquePaths(3, 7) == 28 && uniquePaths(3, 2) == 3, "LC 62 examples");
        check(uniquePaths(1, 1) == 1 && uniquePaths(1, 50) == 1 && uniquePaths(0, 5) == 0, "edges");
        for (int m = 1; m <= 30; m++)
            for (int n = 1; n <= 30; n++) check(uniquePaths(m, n) == binom(m + n - 2, m - 1), "binomial " + m + "x" + n);
        check(minPathSum(new int[][]{{1, 3, 1}, {1, 5, 1}, {4, 2, 1}}) == 7, "LC 64 ex 1");
        check(minPathSum(new int[][]{{1, 2, 3}, {4, 5, 6}}) == 12, "LC 64 ex 2");
        check(minPathSum(new int[][]{{-5}}) == -5, "single negative cell");
        boolean threw = false;
        try {
            minPathSum(new int[0][0]);
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        check(threw, "empty grid rejected");
        Random rnd = new Random(64);
        for (int trial = 0; trial < 3000; trial++) {
            int rows = 1 + rnd.nextInt(6), cols = 1 + rnd.nextInt(6);
            int[][] g = new int[rows][cols];
            for (int[] row : g) for (int c = 0; c < cols; c++) row[c] = rnd.nextInt(21) - 5;
            check(minPathSum(g) == bruteMin(g, 0, 0), "min path vs brute");
        }
        System.out.println("Day08_GridPaths: all tests passed");
    }
}
