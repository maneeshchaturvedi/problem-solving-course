import java.util.*;

public class Day07_FloodFill {

    // @@begin bfs
    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /**
     * LC 733. Recolour the 4-connected region of cells sharing image[sr][sc]'s colour. Mutates and
     * returns `image` (LeetCode semantics). BFS: O(R*C) time, O(R*C) worst-case queue.
     */
    static int[][] floodFill(int[][] image, int sr, int sc, int color) {
        int original = image[sr][sc];
        if (original == color) return image;       // nothing to do; also prevents endless re-visits
        int rows = image.length, cols = image[0].length;
        Deque<int[]> queue = new ArrayDeque<>();
        image[sr][sc] = color;                     // recolouring doubles as the "visited" mark
        queue.offer(new int[] {sr, sc});
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            for (int[] d : DIRS) {
                int r = cell[0] + d[0], c = cell[1] + d[1];
                if (r >= 0 && r < rows && c >= 0 && c < cols && image[r][c] == original) {
                    image[r][c] = color;
                    queue.offer(new int[] {r, c});
                }
            }
        }
        return image;
    }
    // @@end bfs

    // @@begin dfs
    /** Recursive DFS: shortest to write, but depth can reach R*C (e.g. 250k on a 500x500 grid). */
    static int[][] floodFillDfs(int[][] image, int sr, int sc, int color) {
        int original = image[sr][sc];
        if (original != color) paint(image, sr, sc, original, color);
        return image;
    }

    private static void paint(int[][] image, int r, int c, int original, int color) {
        if (r < 0 || r >= image.length || c < 0 || c >= image[0].length || image[r][c] != original) return;
        image[r][c] = color;
        paint(image, r + 1, c, original, color);
        paint(image, r - 1, c, original, color);
        paint(image, r, c + 1, original, color);
        paint(image, r, c - 1, original, color);
    }
    // @@end dfs

    // @@begin stack
    /** Iterative DFS with an explicit stack: same order-independence as BFS, heap-backed. */
    static int[][] floodFillStack(int[][] image, int sr, int sc, int color) {
        int original = image[sr][sc];
        if (original == color) return image;
        int rows = image.length, cols = image[0].length;
        Deque<int[]> stack = new ArrayDeque<>();
        stack.push(new int[] {sr, sc});
        while (!stack.isEmpty()) {
            int[] cell = stack.pop();
            int r = cell[0], c = cell[1];
            if (r < 0 || r >= rows || c < 0 || c >= cols || image[r][c] != original) continue;
            image[r][c] = color;
            for (int[] d : DIRS) stack.push(new int[] {r + d[0], c + d[1]});
        }
        return image;
    }
    // @@end stack

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static int[][] copy(int[][] g) {
        int[][] c = new int[g.length][];
        for (int i = 0; i < g.length; i++) c[i] = g[i].clone();
        return c;
    }

    /** Brute: grow a "reached" set to a fixed point, then recolour. */
    static int[][] brute(int[][] image, int sr, int sc, int color) {
        int[][] out = copy(image);
        int rows = image.length, cols = image[0].length, original = image[sr][sc];
        boolean[][] in = new boolean[rows][cols];
        in[sr][sc] = true;
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
                if (in[r][c] || image[r][c] != original) continue;
                for (int[] d : DIRS) {
                    int nr = r + d[0], nc = c + d[1];
                    if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && in[nr][nc]) { in[r][c] = true; changed = true; break; }
                }
            }
        }
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) if (in[r][c]) out[r][c] = color;
        return out;
    }

    public static void main(String[] args) {
        int[][] img = {{1, 1, 1}, {1, 1, 0}, {1, 0, 1}};
        int[][] want = {{2, 2, 2}, {2, 2, 0}, {2, 0, 1}};
        check(Arrays.deepEquals(floodFill(copy(img), 1, 1, 2), want), "LC ex1 bfs");
        check(Arrays.deepEquals(floodFillDfs(copy(img), 1, 1, 2), want), "LC ex1 dfs");
        check(Arrays.deepEquals(floodFillStack(copy(img), 1, 1, 2), want), "LC ex1 stack");
        int[][] same = {{0, 0, 0}, {0, 0, 0}};
        check(Arrays.deepEquals(floodFill(copy(same), 0, 0, 0), same), "LC ex2: same colour no-op");
        check(Arrays.deepEquals(floodFill(new int[][] {{5}}, 0, 0, 9), new int[][] {{9}}), "1x1");
        check(Arrays.deepEquals(floodFill(new int[][] {{1, 2, 1}}, 0, 0, 3), new int[][] {{3, 2, 1}}),
                "diagonal / separated cells not filled");
        check(Arrays.deepEquals(floodFillDfs(copy(same), 0, 0, 0), same)
                && Arrays.deepEquals(floodFillStack(copy(same), 0, 0, 0), same), "LC ex2 dfs/stack");
        check(Arrays.deepEquals(floodFillDfs(new int[][] {{1, 2, 1}}, 0, 0, 3), new int[][] {{3, 2, 1}})
                && Arrays.deepEquals(floodFillStack(new int[][] {{1, 2, 1}}, 0, 0, 3), new int[][] {{3, 2, 1}}),
                "separated cells dfs/stack");

        // Large grid: BFS fine; recursive DFS would need ~1M frames.
        int[][] big = new int[1000][1000];
        floodFill(big, 0, 0, 7);
        check(big[999][999] == 7, "big bfs");
        boolean overflow = false;
        try {
            floodFillDfs(new int[1000][1000], 0, 0, 7);
        } catch (StackOverflowError e) {
            overflow = true;
        }
        check(overflow, "recursive flood fill overflows on a 1000x1000 region with the default stack");

        Random rnd = new Random(733);
        for (int iter = 0; iter < 3000; iter++) {
            int rows = 1 + rnd.nextInt(7), cols = 1 + rnd.nextInt(7);
            int[][] g = new int[rows][cols];
            for (int[] row : g) for (int c = 0; c < cols; c++) row[c] = rnd.nextInt(3);
            int sr = rnd.nextInt(rows), sc = rnd.nextInt(cols), color = rnd.nextInt(3);
            int[][] expected = brute(g, sr, sc, color);
            check(Arrays.deepEquals(floodFill(copy(g), sr, sc, color), expected), "random bfs");
            check(Arrays.deepEquals(floodFillDfs(copy(g), sr, sc, color), expected), "random dfs");
            check(Arrays.deepEquals(floodFillStack(copy(g), sr, sc, color), expected), "random stack");
        }
        System.out.println("Day07_FloodFill: ALL TESTS PASSED");
    }
}
