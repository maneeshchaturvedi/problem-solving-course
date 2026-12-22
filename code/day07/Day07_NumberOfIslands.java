import java.util.*;

public class Day07_NumberOfIslands {

    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    // @@begin bfs
    /** LC 200 with BFS. Does not mutate the input: a separate visited grid. O(R*C) time and space. */
    static int numIslands(char[][] grid) {
        if (grid == null || grid.length == 0 || grid[0].length == 0) return 0;
        int rows = grid.length, cols = grid[0].length;
        boolean[][] visited = new boolean[rows][cols];
        int islands = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] != '1' || visited[r][c]) continue;
                islands++;                                   // new component; flood it
                Deque<int[]> queue = new ArrayDeque<>();
                visited[r][c] = true;
                queue.offer(new int[] {r, c});
                while (!queue.isEmpty()) {
                    int[] cell = queue.poll();
                    for (int[] d : DIRS) {
                        int nr = cell[0] + d[0], nc = cell[1] + d[1];
                        if (nr >= 0 && nr < rows && nc >= 0 && nc < cols
                                && grid[nr][nc] == '1' && !visited[nr][nc]) {
                            visited[nr][nc] = true;
                            queue.offer(new int[] {nr, nc});
                        }
                    }
                }
            }
        }
        return islands;
    }
    // @@end bfs

    // @@begin dfs
    /** Recursive DFS, sinking land in place ('1' -> '0'). Mutates input; depth up to R*C. */
    static int numIslandsDfs(char[][] grid) {
        if (grid == null || grid.length == 0 || grid[0].length == 0) return 0;
        int islands = 0;
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < grid[0].length; c++) {
                if (grid[r][c] == '1') {
                    islands++;
                    sink(grid, r, c);
                }
            }
        }
        return islands;
    }

    private static void sink(char[][] grid, int r, int c) {
        if (r < 0 || r >= grid.length || c < 0 || c >= grid[0].length || grid[r][c] != '1') return;
        grid[r][c] = '0';
        for (int[] d : DIRS) sink(grid, r + d[0], c + d[1]);
    }
    // @@end dfs

    // @@begin uf
    /** Union-Find: count land cells, subtract one per successful union. Also works for streaming land. */
    static int numIslandsUnionFind(char[][] grid) {
        if (grid == null || grid.length == 0 || grid[0].length == 0) return 0;
        int rows = grid.length, cols = grid[0].length;
        int[] parent = new int[rows * cols];
        int count = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] == '1') {
                    parent[r * cols + c] = r * cols + c;
                    count++;
                }
            }
        }
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] != '1') continue;
                // Only look right and down: each adjacent pair is considered exactly once.
                if (c + 1 < cols && grid[r][c + 1] == '1' && union(parent, r * cols + c, r * cols + c + 1)) count--;
                if (r + 1 < rows && grid[r + 1][c] == '1' && union(parent, r * cols + c, (r + 1) * cols + c)) count--;
            }
        }
        return count;
    }

    private static int find(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];         // path halving: cheap one-pass compression
            x = parent[x];
        }
        return x;
    }

    private static boolean union(int[] parent, int a, int b) {
        int ra = find(parent, a), rb = find(parent, b);
        if (ra == rb) return false;
        parent[ra] = rb;                           // no rank here: halving alone keeps trees shallow in practice
        return true;
    }
    // @@end uf

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static char[][] grid(String... rows) {
        char[][] g = new char[rows.length][];
        for (int i = 0; i < rows.length; i++) g[i] = rows[i].toCharArray();
        return g;
    }

    static char[][] copy(char[][] g) {
        char[][] c = new char[g.length][];
        for (int i = 0; i < g.length; i++) c[i] = g[i].clone();
        return c;
    }

    static int all(char[][] g) {
        int a = numIslands(g), b = numIslandsDfs(copy(g)), c = numIslandsUnionFind(g);
        check(a == b && b == c, "methods disagree " + a + " " + b + " " + c);
        return a;
    }

    public static void main(String[] args) {
        check(all(grid("11110", "11010", "11000", "00000")) == 1, "LC ex1");
        check(all(grid("11000", "11000", "00100", "00011")) == 3, "LC ex2");
        check(all(grid("0")) == 0 && all(grid("1")) == 1, "single cell");
        check(all(grid("101", "010", "101")) == 5, "diagonals don't connect");
        check(numIslands(new char[0][0]) == 0 && numIslandsUnionFind(null) == 0, "empty");
        check(numIslandsDfs(new char[0][0]) == 0 && numIslandsUnionFind(new char[0][0]) == 0, "empty (all methods)");
        char[][] g = grid("11", "01");
        numIslands(g);
        check(g[0][0] == '1', "BFS version leaves input untouched");

        Random rnd = new Random(200);
        for (int iter = 0; iter < 5000; iter++) {
            int rows = 1 + rnd.nextInt(9), cols = 1 + rnd.nextInt(9);
            char[][] rg = new char[rows][cols];
            for (char[] row : rg) for (int c = 0; c < cols; c++) row[c] = rnd.nextInt(100) < 45 ? '1' : '0';
            all(rg);                                            // three independent methods must agree
        }
        System.out.println("Day07_NumberOfIslands: ALL TESTS PASSED");
    }
}
