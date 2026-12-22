import java.util.*;

public class Day07_GraphTemplates {

    // @@begin build
    /** Nodes 0..n-1. edges[i] = {u, v}. */
    static List<List<Integer>> buildUndirected(int n, int[][] edges) {
        List<List<Integer>> adj = new ArrayList<>(n);
        for (int i = 0; i < n; i++) adj.add(new ArrayList<>());
        for (int[] e : edges) {
            adj.get(e[0]).add(e[1]);
            adj.get(e[1]).add(e[0]);
        }
        return adj;
    }

    static List<List<Integer>> buildDirected(int n, int[][] edges) {
        List<List<Integer>> adj = new ArrayList<>(n);
        for (int i = 0; i < n; i++) adj.add(new ArrayList<>());
        for (int[] e : edges) adj.get(e[0]).add(e[1]);
        return adj;
    }

    /** Sparse / non-contiguous ids (strings, sparse ids): a map instead of a list. */
    static <T> Map<T, List<T>> buildUndirectedMap(List<List<T>> edges) {
        Map<T, List<T>> adj = new HashMap<>();
        for (List<T> e : edges) {
            adj.computeIfAbsent(e.get(0), k -> new ArrayList<>()).add(e.get(1));
            adj.computeIfAbsent(e.get(1), k -> new ArrayList<>()).add(e.get(0));
        }
        return adj;
    }
    // @@end build

    // @@begin bfs
    /** Unweighted shortest distances (edge count) from source; -1 = unreachable. O(V + E). */
    static int[] bfsDistances(List<List<Integer>> adj, int source) {
        int[] dist = new int[adj.size()];
        Arrays.fill(dist, -1);
        Deque<Integer> queue = new ArrayDeque<>();
        dist[source] = 0;                        // mark on ENQUEUE, not on dequeue
        queue.offer(source);
        while (!queue.isEmpty()) {
            int u = queue.poll();
            for (int v : adj.get(u)) {
                if (dist[v] == -1) {
                    dist[v] = dist[u] + 1;
                    queue.offer(v);
                }
            }
        }
        return dist;
    }

    /** Multi-source: seed the queue with every source at distance 0 ("distance to the nearest source"). */
    static int[] multiSourceBfs(List<List<Integer>> adj, Collection<Integer> sources) {
        int[] dist = new int[adj.size()];
        Arrays.fill(dist, -1);
        Deque<Integer> queue = new ArrayDeque<>();
        for (int s : sources) {
            if (dist[s] == -1) {
                dist[s] = 0;
                queue.offer(s);
            }
        }
        while (!queue.isEmpty()) {
            int u = queue.poll();
            for (int v : adj.get(u)) {
                if (dist[v] == -1) {
                    dist[v] = dist[u] + 1;
                    queue.offer(v);
                }
            }
        }
        return dist;
    }
    // @@end bfs

    // @@begin dfs
    /** Iterative DFS pre-order from start; visits in the same order as the recursive version. */
    static List<Integer> dfsOrder(List<List<Integer>> adj, int start) {
        List<Integer> order = new ArrayList<>();
        boolean[] visited = new boolean[adj.size()];
        Deque<Integer> stack = new ArrayDeque<>();
        stack.push(start);
        while (!stack.isEmpty()) {
            int u = stack.pop();
            if (visited[u]) continue;            // a node can be pushed several times; process once
            visited[u] = true;
            order.add(u);
            List<Integer> nbrs = adj.get(u);
            for (int i = nbrs.size() - 1; i >= 0; i--) {   // reverse so the first neighbour pops first
                if (!visited[nbrs.get(i)]) stack.push(nbrs.get(i));
            }
        }
        return order;
    }

    static List<Integer> dfsOrderRecursive(List<List<Integer>> adj, int start) {
        List<Integer> order = new ArrayList<>();
        dfs(adj, start, new boolean[adj.size()], order);
        return order;
    }

    private static void dfs(List<List<Integer>> adj, int u, boolean[] visited, List<Integer> order) {
        visited[u] = true;
        order.add(u);
        for (int v : adj.get(u)) {
            if (!visited[v]) dfs(adj, v, visited, order);
        }
    }
    // @@end dfs

    // @@begin cycle
    private static final int WHITE = 0, GRAY = 1, BLACK = 2;   // unvisited / on current path / finished

    /** Directed cycle detection. A GRAY -> GRAY edge is a back edge, i.e. a cycle. */
    static boolean hasCycle(List<List<Integer>> adj) {
        int[] color = new int[adj.size()];
        for (int u = 0; u < adj.size(); u++) {
            if (color[u] == WHITE && reachesGray(adj, u, color)) return true;
        }
        return false;
    }

    private static boolean reachesGray(List<List<Integer>> adj, int u, int[] color) {
        color[u] = GRAY;
        for (int v : adj.get(u)) {
            if (color[v] == GRAY) return true;                  // back edge
            if (color[v] == WHITE && reachesGray(adj, v, color)) return true;
            // BLACK: fully explored earlier, known cycle-free from there; skip.
        }
        color[u] = BLACK;
        return false;
    }
    // @@end cycle

    // @@begin topo
    /** Kahn's algorithm. Returns a topological order, or an empty array if the graph has a cycle. */
    static int[] topoSortKahn(List<List<Integer>> adj) {
        int n = adj.size();
        int[] indegree = new int[n];
        for (List<Integer> out : adj) for (int v : out) indegree[v]++;
        Deque<Integer> ready = new ArrayDeque<>();
        for (int u = 0; u < n; u++) if (indegree[u] == 0) ready.offer(u);
        int[] order = new int[n];
        int count = 0;
        while (!ready.isEmpty()) {
            int u = ready.poll();
            order[count++] = u;
            for (int v : adj.get(u)) {
                if (--indegree[v] == 0) ready.offer(v);
            }
        }
        return count == n ? order : new int[0];                 // leftovers all sit on/behind a cycle
    }

    /** DFS variant: reverse post-order. Returns null on a cycle. */
    static List<Integer> topoSortDfs(List<List<Integer>> adj) {
        int[] color = new int[adj.size()];
        List<Integer> postorder = new ArrayList<>();
        for (int u = 0; u < adj.size(); u++) {
            if (color[u] == WHITE && !finish(adj, u, color, postorder)) return null;
        }
        Collections.reverse(postorder);                          // a node finishes after all it points to
        return postorder;
    }

    private static boolean finish(List<List<Integer>> adj, int u, int[] color, List<Integer> postorder) {
        color[u] = GRAY;
        for (int v : adj.get(u)) {
            if (color[v] == GRAY) return false;
            if (color[v] == WHITE && !finish(adj, v, color, postorder)) return false;
        }
        color[u] = BLACK;
        postorder.add(u);
        return true;
    }
    // @@end topo

    // @@begin grid
    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** Grid as an implicit graph: BFS steps from (sr, sc) to every open cell ('.'); '#' is a wall. */
    static int[][] gridDistances(char[][] grid, int sr, int sc) {
        int rows = grid.length, cols = grid[0].length;
        int[][] dist = new int[rows][cols];
        for (int[] row : dist) Arrays.fill(row, -1);
        Deque<int[]> queue = new ArrayDeque<>();
        dist[sr][sc] = 0;
        queue.offer(new int[] {sr, sc});
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            for (int[] d : DIRS) {
                int r = cell[0] + d[0], c = cell[1] + d[1];
                if (r < 0 || r >= rows || c < 0 || c >= cols) continue;    // bounds first
                if (grid[r][c] == '#' || dist[r][c] != -1) continue;
                dist[r][c] = dist[cell[0]][cell[1]] + 1;
                queue.offer(new int[] {r, c});
            }
        }
        return dist;
    }
    // @@end grid

    // @@begin uf
    /** Disjoint-set union with path compression + union by size: ~O(alpha(n)) amortised per op. */
    static final class UnionFind {
        private final int[] parent;
        private final int[] size;
        private int components;

        UnionFind(int n) {
            parent = new int[n];
            size = new int[n];
            for (int i = 0; i < n; i++) {
                parent[i] = i;
                size[i] = 1;
            }
            components = n;
        }

        int find(int x) {
            int root = x;
            while (parent[root] != root) root = parent[root];
            while (parent[x] != root) {          // second pass: point every node on the path at the root
                int next = parent[x];
                parent[x] = root;
                x = next;
            }
            return root;
        }

        /** Returns false if x and y were already connected (the edge would close a cycle). */
        boolean union(int x, int y) {
            int rx = find(x), ry = find(y);
            if (rx == ry) return false;
            if (size[rx] < size[ry]) {           // attach the smaller tree under the larger
                int tmp = rx;
                rx = ry;
                ry = tmp;
            }
            parent[ry] = rx;
            size[rx] += size[ry];
            components--;
            return true;
        }

        boolean connected(int x, int y) {
            return find(x) == find(y);
        }

        int components() {
            return components;
        }

        int sizeOf(int x) {
            return size[find(x)];
        }
    }
    // @@end uf

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static int[][] randomEdges(Random rnd, int n, int m, boolean allowSelf) {
        int[][] edges = new int[m][];
        for (int i = 0; i < m; i++) {
            int u = rnd.nextInt(n), v = rnd.nextInt(n);
            if (!allowSelf) while (v == u && n > 1) v = rnd.nextInt(n);
            edges[i] = new int[] {u, v};
        }
        return edges;
    }

    static boolean validTopo(List<List<Integer>> adj, int[] order) {
        int n = adj.size();
        if (order.length != n) return false;
        int[] pos = new int[n];
        Arrays.fill(pos, -1);
        for (int i = 0; i < n; i++) {
            if (pos[order[i]] != -1) return false;
            pos[order[i]] = i;
        }
        for (int u = 0; u < n; u++) for (int v : adj.get(u)) if (pos[u] >= pos[v]) return false;
        return true;
    }

    public static void main(String[] args) {
        List<List<Integer>> g = buildUndirected(6, new int[][] {{0, 1}, {0, 2}, {1, 3}, {2, 3}, {3, 4}});
        check(Arrays.equals(bfsDistances(g, 0), new int[] {0, 1, 1, 2, 3, -1}), "bfs");
        check(Arrays.equals(multiSourceBfs(g, List.of(0, 4)), new int[] {0, 1, 1, 1, 0, -1}), "multi-source");
        check(dfsOrder(g, 0).equals(List.of(0, 1, 3, 2, 4)), "dfs order " + dfsOrder(g, 0));
        check(dfsOrder(g, 0).equals(dfsOrderRecursive(g, 0)), "dfs iter == rec");

        List<List<Integer>> dag = buildDirected(4, new int[][] {{0, 1}, {0, 2}, {1, 3}, {2, 3}});
        check(!hasCycle(dag) && validTopo(dag, topoSortKahn(dag)), "dag");
        List<List<Integer>> cyc = buildDirected(3, new int[][] {{0, 1}, {1, 2}, {2, 1}});
        check(hasCycle(cyc) && topoSortKahn(cyc).length == 0 && topoSortDfs(cyc) == null, "cycle");
        check(hasCycle(buildDirected(1, new int[][] {{0, 0}})), "self loop is a cycle");
        // Diamond: 3 is reached twice but there is no cycle (why 2 colours are not enough).
        check(!hasCycle(buildDirected(4, new int[][] {{0, 1}, {1, 3}, {0, 2}, {2, 3}})), "diamond");

        Map<String, List<String>> named = buildUndirectedMap(List.of(List.of("a", "b"), List.of("a", "c")));
        check(named.get("a").equals(List.of("b", "c")) && named.get("b").equals(List.of("a")), "map adj");

        char[][] grid = {"..#".toCharArray(), ".##".toCharArray(), "...".toCharArray()};
        int[][] gd = gridDistances(grid, 0, 0);
        check(gd[2][2] == 4 && gd[0][2] == -1 && gd[0][1] == 1, "grid bfs");

        UnionFind uf = new UnionFind(5);
        check(uf.union(0, 1) && uf.union(3, 4) && !uf.union(1, 0), "uf union");
        check(uf.components() == 3 && uf.connected(0, 1) && !uf.connected(1, 3) && uf.sizeOf(4) == 2, "uf state");

        Random rnd = new Random(7);
        for (int iter = 0; iter < 2000; iter++) {
            int n = 1 + rnd.nextInt(15);
            int[][] edges = randomEdges(rnd, n, rnd.nextInt(2 * n), true);

            // Undirected: BFS distances vs Floyd-Warshall; UF components vs BFS components.
            List<List<Integer>> ug = buildUndirected(n, edges);
            int INF = 1_000_000;
            int[][] fw = new int[n][n];
            for (int i = 0; i < n; i++) { Arrays.fill(fw[i], INF); fw[i][i] = 0; }
            for (int[] e : edges) if (e[0] != e[1]) { fw[e[0]][e[1]] = 1; fw[e[1]][e[0]] = 1; }
            for (int k = 0; k < n; k++) for (int i = 0; i < n; i++) for (int j = 0; j < n; j++)
                fw[i][j] = Math.min(fw[i][j], fw[i][k] + fw[k][j]);
            for (int s = 0; s < n; s++) {
                int[] d = bfsDistances(ug, s);
                for (int t = 0; t < n; t++) check(d[t] == (fw[s][t] >= INF ? -1 : fw[s][t]), "bfs vs floyd");
            }
            UnionFind u = new UnionFind(n);
            for (int[] e : edges) u.union(e[0], e[1]);
            int bfsComponents = 0;
            boolean[] seen = new boolean[n];
            for (int s = 0; s < n; s++) {
                if (seen[s]) continue;
                bfsComponents++;
                int[] d = bfsDistances(ug, s);
                for (int t = 0; t < n; t++) {
                    if (d[t] >= 0) seen[t] = true;
                    check(u.connected(s, t) == (d[t] >= 0), "uf vs bfs connectivity");
                }
            }
            check(u.components() == bfsComponents, "uf vs bfs component count");
            check(dfsOrder(ug, 0).equals(dfsOrderRecursive(ug, 0)), "random dfs iter == rec");

            // Multi-source BFS vs min over single-source BFS.
            List<Integer> sources = new ArrayList<>();
            for (int s = 0; s < n; s++) if (rnd.nextInt(4) == 0) sources.add(s);
            int[] ms = multiSourceBfs(ug, sources);
            for (int t = 0; t < n; t++) {
                int best = -1;
                for (int s : sources) {
                    int d = bfsDistances(ug, s)[t];
                    if (d >= 0 && (best == -1 || d < best)) best = d;
                }
                check(ms[t] == best, "multi-source vs brute");
            }

            // Directed: cycle iff some node reaches itself (Floyd-Warshall reachability).
            List<List<Integer>> dg = buildDirected(n, edges);
            boolean[][] reach = new boolean[n][n];
            for (int[] e : edges) reach[e[0]][e[1]] = true;
            for (int k = 0; k < n; k++) for (int i = 0; i < n; i++) for (int j = 0; j < n; j++)
                if (reach[i][k] && reach[k][j]) reach[i][j] = true;
            boolean expectedCycle = false;
            for (int i = 0; i < n; i++) expectedCycle |= reach[i][i];
            check(hasCycle(dg) == expectedCycle, "3-colour vs reachability");
            int[] kahn = topoSortKahn(dg);
            List<Integer> dfsTopo = topoSortDfs(dg);
            check((kahn.length == 0) == expectedCycle && (dfsTopo == null) == expectedCycle, "topo cycle agreement");
            if (!expectedCycle) {
                check(validTopo(dg, kahn), "kahn valid");
                check(validTopo(dg, dfsTopo.stream().mapToInt(Integer::intValue).toArray()), "dfs topo valid");
            }
        }
        System.out.println("Day07_GraphTemplates: ALL TESTS PASSED");
    }
}
