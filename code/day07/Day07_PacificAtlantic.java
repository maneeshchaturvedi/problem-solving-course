import java.util.*;

public class Day07_PacificAtlantic {

    // @@begin solution
    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /**
     * LC 417. Water flows to a neighbour of equal or lower height. Pacific touches top/left edges,
     * Atlantic touches bottom/right. Reverse the flow: multi-source BFS uphill from each ocean's
     * border, then intersect. O(R*C) instead of O((R*C)^2) for a search from every cell.
     */
    static List<List<Integer>> pacificAtlantic(int[][] heights) {
        List<List<Integer>> result = new ArrayList<>();
        if (heights == null || heights.length == 0 || heights[0].length == 0) return result;
        int rows = heights.length, cols = heights[0].length;
        Deque<int[]> pacificSeeds = new ArrayDeque<>(), atlanticSeeds = new ArrayDeque<>();
        for (int r = 0; r < rows; r++) {
            pacificSeeds.offer(new int[] {r, 0});
            atlanticSeeds.offer(new int[] {r, cols - 1});
        }
        for (int c = 0; c < cols; c++) {
            pacificSeeds.offer(new int[] {0, c});
            atlanticSeeds.offer(new int[] {rows - 1, c});
        }
        boolean[][] pacific = climb(heights, pacificSeeds);
        boolean[][] atlantic = climb(heights, atlanticSeeds);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (pacific[r][c] && atlantic[r][c]) result.add(List.of(r, c));
            }
        }
        return result;
    }

    /** Cells from which water can reach the seeds = cells reachable from the seeds going uphill. */
    private static boolean[][] climb(int[][] heights, Deque<int[]> queue) {
        int rows = heights.length, cols = heights[0].length;
        boolean[][] reached = new boolean[rows][cols];
        for (int[] seed : queue) reached[seed[0]][seed[1]] = true;   // duplicates (corners) are harmless
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            for (int[] d : DIRS) {
                int r = cell[0] + d[0], c = cell[1] + d[1];
                if (r < 0 || r >= rows || c < 0 || c >= cols || reached[r][c]) continue;
                if (heights[r][c] < heights[cell[0]][cell[1]]) continue;   // water can't flow up to here
                reached[r][c] = true;
                queue.offer(new int[] {r, c});
            }
        }
        return reached;
    }
    // @@end solution

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    /** Brute: from every cell, DFS downhill and see which borders are touched. */
    static List<List<Integer>> brute(int[][] h) {
        int rows = h.length, cols = h[0].length;
        List<List<Integer>> out = new ArrayList<>();
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
            boolean[][] seen = new boolean[rows][cols];
            Deque<int[]> st = new ArrayDeque<>();
            st.push(new int[] {r, c});
            seen[r][c] = true;
            boolean pac = false, atl = false;
            while (!st.isEmpty()) {
                int[] x = st.pop();
                if (x[0] == 0 || x[1] == 0) pac = true;
                if (x[0] == rows - 1 || x[1] == cols - 1) atl = true;
                for (int[] d : DIRS) {
                    int nr = x[0] + d[0], nc = x[1] + d[1];
                    if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && !seen[nr][nc] && h[nr][nc] <= h[x[0]][x[1]]) {
                        seen[nr][nc] = true;
                        st.push(new int[] {nr, nc});
                    }
                }
            }
            if (pac && atl) out.add(List.of(r, c));
        }
        return out;
    }

    public static void main(String[] args) {
        int[][] ex1 = {{1, 2, 2, 3, 5}, {3, 2, 3, 4, 4}, {2, 4, 5, 3, 1}, {6, 7, 1, 4, 5}, {5, 1, 1, 2, 4}};
        List<List<Integer>> want = List.of(List.of(0, 4), List.of(1, 3), List.of(1, 4), List.of(2, 2),
                List.of(3, 0), List.of(3, 1), List.of(4, 0));
        check(pacificAtlantic(ex1).equals(want), "LC ex1");
        check(pacificAtlantic(new int[][] {{1}}).equals(List.of(List.of(0, 0))), "LC ex2");
        check(pacificAtlantic(new int[0][0]).isEmpty(), "empty");
        check(pacificAtlantic(new int[][] {{1, 2}, {4, 3}}).equals(List.of(List.of(0, 1), List.of(1, 0), List.of(1, 1))),
                "2x2: (0,0) cannot reach the Atlantic");

        Random rnd = new Random(417);
        for (int iter = 0; iter < 3000; iter++) {
            int rows = 1 + rnd.nextInt(7), cols = 1 + rnd.nextInt(7);
            int[][] h = new int[rows][cols];
            for (int[] row : h) for (int c = 0; c < cols; c++) row[c] = rnd.nextInt(5);
            check(pacificAtlantic(h).equals(brute(h)), "random");
        }
        System.out.println("Day07_PacificAtlantic: ALL TESTS PASSED");
    }
}
