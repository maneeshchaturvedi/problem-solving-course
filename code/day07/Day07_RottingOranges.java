import java.util.*;

public class Day07_RottingOranges {

    // @@begin solution
    private static final int EMPTY = 0, FRESH = 1, ROTTEN = 2;
    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /**
     * LC 994. Each minute, every rotten orange rots its fresh 4-neighbours.
     * Returns minutes until no fresh orange remains, or -1 if some fresh orange is unreachable.
     * Multi-source BFS: all initially rotten cells are level 0. O(R*C).
     */
    static int orangesRotting(int[][] grid) {
        int rows = grid.length, cols = grid[0].length;
        int[][] state = new int[rows][];
        for (int r = 0; r < rows; r++) state[r] = grid[r].clone();   // keep the caller's grid intact

        Deque<int[]> queue = new ArrayDeque<>();
        int fresh = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (state[r][c] == ROTTEN) queue.offer(new int[] {r, c});
                else if (state[r][c] == FRESH) fresh++;
            }
        }
        int minutes = 0;
        while (!queue.isEmpty() && fresh > 0) {       // stop once none is fresh: no trailing empty level
            minutes++;
            for (int i = queue.size(); i > 0; i--) {    // exactly the cells that rotted last minute
                int[] cell = queue.poll();
                for (int[] d : DIRS) {
                    int r = cell[0] + d[0], c = cell[1] + d[1];
                    if (r >= 0 && r < rows && c >= 0 && c < cols && state[r][c] == FRESH) {
                        state[r][c] = ROTTEN;
                        fresh--;
                        queue.offer(new int[] {r, c});
                    }
                }
            }
        }
        return fresh == 0 ? minutes : -1;
    }
    // @@end solution

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    /** Brute: simulate minute by minute on full-grid snapshots. */
    static int brute(int[][] grid) {
        int rows = grid.length, cols = grid[0].length;
        int[][] cur = new int[rows][];
        for (int r = 0; r < rows; r++) cur[r] = grid[r].clone();
        int minutes = 0;
        while (true) {
            int[][] next = new int[rows][];
            for (int r = 0; r < rows; r++) next[r] = cur[r].clone();
            boolean changed = false;
            for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
                if (cur[r][c] != FRESH) continue;
                for (int[] d : DIRS) {
                    int nr = r + d[0], nc = c + d[1];
                    if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && cur[nr][nc] == ROTTEN) {
                        next[r][c] = ROTTEN;
                        changed = true;
                        break;
                    }
                }
            }
            if (!changed) break;
            cur = next;
            minutes++;
        }
        for (int[] row : cur) for (int v : row) if (v == FRESH) return -1;
        return minutes;
    }

    public static void main(String[] args) {
        check(orangesRotting(new int[][] {{2, 1, 1}, {1, 1, 0}, {0, 1, 1}}) == 4, "LC ex1");
        check(orangesRotting(new int[][] {{2, 1, 1}, {0, 1, 1}, {1, 0, 1}}) == -1, "LC ex2");
        check(orangesRotting(new int[][] {{0, 2}}) == 0, "LC ex3: nothing fresh");
        check(orangesRotting(new int[][] {{0}}) == 0, "all empty");
        check(orangesRotting(new int[][] {{1}}) == -1, "fresh, no rotten source");
        check(orangesRotting(new int[][] {{2, 1, 1, 1, 2}}) == 2, "two sources meet in the middle");
        int[][] g = {{2, 1}};
        orangesRotting(g);
        check(g[0][1] == 1, "input untouched");

        Random rnd = new Random(994);
        for (int iter = 0; iter < 5000; iter++) {
            int rows = 1 + rnd.nextInt(7), cols = 1 + rnd.nextInt(7);
            int[][] rg = new int[rows][cols];
            for (int[] row : rg) for (int c = 0; c < cols; c++) {
                int x = rnd.nextInt(10);
                row[c] = x < 2 ? EMPTY : x < 9 ? FRESH : ROTTEN;
            }
            check(orangesRotting(rg) == brute(rg), "random vs simulation");
        }
        System.out.println("Day07_RottingOranges: ALL TESTS PASSED");
    }
}
