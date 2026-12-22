import java.util.*;

public class Day07_ShortestPathBinaryMatrix {

    // @@begin solution
    private static final int[][] DIRS8 = {
            {-1, -1}, {-1, 0}, {-1, 1}, {0, -1}, {0, 1}, {1, -1}, {1, 0}, {1, 1}};

    /**
     * LC 1091. n x n grid, 0 = open, 1 = blocked, 8-directional moves. Length of the shortest clear
     * path from top-left to bottom-right counted in CELLS (so a 1x1 open grid is 1); -1 if none.
     * BFS: O(n^2).
     */
    static int shortestPathBinaryMatrix(int[][] grid) {
        int n = grid.length;
        if (grid[0][0] != 0 || grid[n - 1][n - 1] != 0) return -1;
        int[][] dist = new int[n][n];                      // 0 = unvisited; else path length in cells
        Deque<int[]> queue = new ArrayDeque<>();
        dist[0][0] = 1;
        queue.offer(new int[] {0, 0});
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            int d = dist[cell[0]][cell[1]];
            if (cell[0] == n - 1 && cell[1] == n - 1) return d;   // first dequeue of target is optimal
            for (int[] step : DIRS8) {
                int r = cell[0] + step[0], c = cell[1] + step[1];
                if (r < 0 || r >= n || c < 0 || c >= n || grid[r][c] != 0 || dist[r][c] != 0) continue;
                dist[r][c] = d + 1;
                queue.offer(new int[] {r, c});
            }
        }
        return -1;
    }
    // @@end solution

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    /** Brute: Bellman-Ford-style relaxation to a fixed point. */
    static int brute(int[][] g) {
        int n = g.length, INF = Integer.MAX_VALUE / 2;
        if (g[0][0] != 0 || g[n - 1][n - 1] != 0) return -1;
        int[][] d = new int[n][n];
        for (int[] row : d) Arrays.fill(row, INF);
        d[0][0] = 1;
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int r = 0; r < n; r++) for (int c = 0; c < n; c++) {
                if (g[r][c] != 0 || d[r][c] == INF) continue;
                for (int[] s : DIRS8) {
                    int nr = r + s[0], nc = c + s[1];
                    if (nr >= 0 && nr < n && nc >= 0 && nc < n && g[nr][nc] == 0 && d[r][c] + 1 < d[nr][nc]) {
                        d[nr][nc] = d[r][c] + 1;
                        changed = true;
                    }
                }
            }
        }
        return d[n - 1][n - 1] == INF ? -1 : d[n - 1][n - 1];
    }

    public static void main(String[] args) {
        check(shortestPathBinaryMatrix(new int[][] {{0, 1}, {1, 0}}) == 2, "LC ex1");
        check(shortestPathBinaryMatrix(new int[][] {{0, 0, 0}, {1, 1, 0}, {1, 1, 0}}) == 4, "LC ex2");
        check(shortestPathBinaryMatrix(new int[][] {{1, 0, 0}, {1, 1, 0}, {1, 1, 0}}) == -1, "LC ex3");
        check(shortestPathBinaryMatrix(new int[][] {{0}}) == 1, "1x1 open");
        check(shortestPathBinaryMatrix(new int[][] {{1}}) == -1, "1x1 blocked");
        check(shortestPathBinaryMatrix(new int[][] {{0, 0}, {0, 1}}) == -1, "target blocked");

        Random rnd = new Random(1091);
        for (int iter = 0; iter < 5000; iter++) {
            int n = 1 + rnd.nextInt(7);
            int[][] g = new int[n][n];
            for (int[] row : g) for (int c = 0; c < n; c++) row[c] = rnd.nextInt(10) < 3 ? 1 : 0;
            check(shortestPathBinaryMatrix(g) == brute(g), "random");
        }
        System.out.println("Day07_ShortestPathBinaryMatrix: ALL TESTS PASSED");
    }
}
