import java.util.*;

public class Day07_Bipartite {

    // @@begin solution
    /**
     * LC 785. graph[u] lists u's neighbours (undirected, possibly disconnected).
     * 2-colour each component by BFS; a same-colour edge means an odd cycle => not bipartite.
     * O(V + E).
     */
    static boolean isBipartite(int[][] graph) {
        int n = graph.length;
        int[] color = new int[n];                     // 0 = uncoloured, 1 / -1 = the two sides
        Deque<Integer> queue = new ArrayDeque<>();
        for (int start = 0; start < n; start++) {
            if (color[start] != 0) continue;          // every component needs its own seed
            color[start] = 1;
            queue.offer(start);
            while (!queue.isEmpty()) {
                int u = queue.poll();
                for (int v : graph[u]) {
                    if (color[v] == 0) {
                        color[v] = -color[u];
                        queue.offer(v);
                    } else if (color[v] == color[u]) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
    // @@end solution

    // @@begin uf
    /** Alternative: all neighbours of u must end up on the same side, and never with u itself. */
    static boolean isBipartiteUnionFind(int[][] graph) {
        int n = graph.length;
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) parent[i] = i;
        for (int u = 0; u < n; u++) {
            for (int v : graph[u]) {
                if (find(parent, u) == find(parent, v)) return false;
                parent[find(parent, v)] = find(parent, graph[u][0]);   // union v with u's first neighbour
            }
        }
        return true;
    }

    private static int find(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }
    // @@end uf

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static boolean brute(int[][] graph) {
        int n = graph.length;
        for (int mask = 0; mask < (1 << n); mask++) {
            boolean ok = true;
            for (int u = 0; u < n && ok; u++) {
                for (int v : graph[u]) {
                    if (((mask >> u) & 1) == ((mask >> v) & 1)) { ok = false; break; }
                }
            }
            if (ok) return true;
        }
        return false;
    }

    public static void main(String[] args) {
        check(!isBipartite(new int[][] {{1, 2, 3}, {0, 2}, {0, 1, 3}, {0, 2}}), "LC ex1");
        check(isBipartite(new int[][] {{1, 3}, {0, 2}, {1, 3}, {0, 2}}), "LC ex2");
        check(isBipartite(new int[0][]), "empty");
        check(isBipartite(new int[][] {{}, {}}), "isolated nodes");
        // Disconnected: first component fine, second has a triangle.
        check(!isBipartite(new int[][] {{1}, {0}, {3, 4}, {2, 4}, {2, 3}}), "odd cycle in 2nd component");
        check(!isBipartite(new int[][] {{0}}), "self loop");
        check(!isBipartiteUnionFind(new int[][] {{0}}), "self loop uf");
        check(!isBipartiteUnionFind(new int[][] {{1, 2, 3}, {0, 2}, {0, 1, 3}, {0, 2}}), "LC ex1 uf");
        check(isBipartiteUnionFind(new int[][] {{1, 3}, {0, 2}, {1, 3}, {0, 2}}), "LC ex2 uf");
        check(!isBipartiteUnionFind(new int[][] {{1}, {0}, {3, 4}, {2, 4}, {2, 3}}), "2nd component uf");
        check(isBipartiteUnionFind(new int[0][]) && isBipartiteUnionFind(new int[][] {{}, {}}), "empty / isolated uf");

        Random rnd = new Random(785);
        for (int iter = 0; iter < 5000; iter++) {
            int n = 1 + rnd.nextInt(10);
            List<Set<Integer>> adj = new ArrayList<>();
            for (int i = 0; i < n; i++) adj.add(new TreeSet<>());
            int m = rnd.nextInt(n + 3);
            for (int i = 0; i < m; i++) {
                int u = rnd.nextInt(n), v = rnd.nextInt(n);
                if (u == v) continue;                          // LC: no self-loops, no parallel edges
                adj.get(u).add(v);
                adj.get(v).add(u);
            }
            int[][] g = new int[n][];
            for (int i = 0; i < n; i++) g[i] = adj.get(i).stream().mapToInt(Integer::intValue).toArray();
            boolean want = brute(g);
            check(isBipartite(g) == want, "random bfs");
            check(isBipartiteUnionFind(g) == want, "random uf");
        }
        System.out.println("Day07_Bipartite: ALL TESTS PASSED");
    }
}
