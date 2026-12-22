import java.util.*;

public class Day07_NumberOfProvinces {

    // @@begin solution
    /** LC 547. isConnected is an n x n symmetric adjacency matrix. DFS: O(n^2) (matrix scan dominates). */
    static int findCircleNum(int[][] isConnected) {
        int n = isConnected.length;
        boolean[] visited = new boolean[n];
        int provinces = 0;
        Deque<Integer> stack = new ArrayDeque<>();
        for (int start = 0; start < n; start++) {
            if (visited[start]) continue;
            provinces++;
            visited[start] = true;
            stack.push(start);
            while (!stack.isEmpty()) {
                int u = stack.pop();
                for (int v = 0; v < n; v++) {
                    if (isConnected[u][v] == 1 && !visited[v]) {
                        visited[v] = true;
                        stack.push(v);
                    }
                }
            }
        }
        return provinces;
    }

    /** Union-Find: start with n components, each successful union removes one. */
    static int findCircleNumUnionFind(int[][] isConnected) {
        int n = isConnected.length;
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) parent[i] = i;
        int components = n;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {            // upper triangle: matrix is symmetric
                if (isConnected[i][j] == 1) {
                    int ri = find(parent, i), rj = find(parent, j);
                    if (ri != rj) {
                        parent[ri] = rj;
                        components--;
                    }
                }
            }
        }
        return components;
    }

    private static int find(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }
    // @@end solution

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        int[][] ex1 = {{1, 1, 0}, {1, 1, 0}, {0, 0, 1}};
        int[][] ex2 = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
        check(findCircleNum(ex1) == 2 && findCircleNumUnionFind(ex1) == 2, "LC ex1");
        check(findCircleNum(ex2) == 3 && findCircleNumUnionFind(ex2) == 3, "LC ex2");
        check(findCircleNum(new int[][] {{1}}) == 1, "single");
        check(findCircleNumUnionFind(new int[][] {{1}}) == 1, "single uf");
        int[][] transitive = {{1, 0, 0, 1}, {0, 1, 1, 0}, {0, 1, 1, 1}, {1, 0, 1, 1}};
        check(findCircleNum(transitive) == 1 && findCircleNumUnionFind(transitive) == 1, "transitive chain 0-3-2-1");

        Random rnd = new Random(547);
        for (int iter = 0; iter < 3000; iter++) {
            int n = 1 + rnd.nextInt(12);
            int[][] m = new int[n][n];
            for (int i = 0; i < n; i++) {
                m[i][i] = 1;
                for (int j = i + 1; j < n; j++) if (rnd.nextInt(6) == 0) { m[i][j] = 1; m[j][i] = 1; }
            }
            // Brute: transitive closure, count distinct closure rows.
            boolean[][] r = new boolean[n][n];
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) r[i][j] = m[i][j] == 1;
            for (int k = 0; k < n; k++) for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) if (r[i][k] && r[k][j]) r[i][j] = true;
            Set<String> rows = new HashSet<>();
            for (int i = 0; i < n; i++) rows.add(Arrays.toString(r[i]));
            check(findCircleNum(m) == rows.size() && findCircleNumUnionFind(m) == rows.size(), "random");
        }
        System.out.println("Day07_NumberOfProvinces: ALL TESTS PASSED");
    }
}
