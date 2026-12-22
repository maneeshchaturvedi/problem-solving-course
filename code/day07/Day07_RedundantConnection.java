import java.util.*;

public class Day07_RedundantConnection {

    // @@begin solution
    /**
     * LC 684. A tree on nodes 1..n plus one extra edge. Return the edge that, if removed, leaves a tree;
     * if several qualify, the one appearing last in the input. The first edge whose endpoints are
     * already connected closes the only cycle, and every other cycle edge appears before it.
     * O(n * alpha(n)).
     */
    static int[] findRedundantConnection(int[][] edges) {
        int n = edges.length;                           // a tree + 1 edge on n nodes has n edges
        int[] parent = new int[n + 1];
        int[] size = new int[n + 1];
        for (int i = 1; i <= n; i++) {
            parent[i] = i;
            size[i] = 1;
        }
        for (int[] e : edges) {
            int a = find(parent, e[0]), b = find(parent, e[1]);
            if (a == b) return e;
            if (size[a] < size[b]) {
                int t = a;
                a = b;
                b = t;
            }
            parent[b] = a;
            size[a] += size[b];
        }
        throw new IllegalArgumentException("input has no redundant edge");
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

    /** Brute: try removing edges from last to first; the first removal leaving a connected graph wins. */
    static int[] brute(int[][] edges) {
        int n = edges.length;
        for (int skip = n - 1; skip >= 0; skip--) {
            List<List<Integer>> adj = new ArrayList<>();
            for (int i = 0; i <= n; i++) adj.add(new ArrayList<>());
            for (int i = 0; i < n; i++) {
                if (i == skip) continue;
                adj.get(edges[i][0]).add(edges[i][1]);
                adj.get(edges[i][1]).add(edges[i][0]);
            }
            boolean[] seen = new boolean[n + 1];
            Deque<Integer> st = new ArrayDeque<>();
            st.push(1);
            seen[1] = true;
            int count = 1;
            while (!st.isEmpty()) {
                int u = st.pop();
                for (int v : adj.get(u)) if (!seen[v]) { seen[v] = true; count++; st.push(v); }
            }
            if (count == n) return edges[skip];         // n nodes, n-1 edges, connected => tree
        }
        return null;
    }

    public static void main(String[] args) {
        check(Arrays.equals(findRedundantConnection(new int[][] {{1, 2}, {1, 3}, {2, 3}}), new int[] {2, 3}), "LC ex1");
        check(Arrays.equals(findRedundantConnection(new int[][] {{1, 2}, {2, 3}, {3, 4}, {1, 4}, {1, 5}}),
                new int[] {1, 4}), "LC ex2");
        check(Arrays.equals(findRedundantConnection(new int[][] {{2, 3}, {1, 2}, {1, 3}, {3, 4}}), new int[] {1, 3}),
                "cycle-closing edge is not the last input edge");
        check(Arrays.equals(findRedundantConnection(new int[][] {{1, 2}, {2, 3}, {3, 1}}), new int[] {3, 1}),
                "triangle: last edge closes it");

        Random rnd = new Random(684);
        for (int iter = 0; iter < 5000; iter++) {
            int n = 3 + rnd.nextInt(10);
            List<int[]> es = new ArrayList<>();
            Set<Long> present = new HashSet<>();
            for (int v = 2; v <= n; v++) {
                int u = 1 + rnd.nextInt(v - 1);
                es.add(new int[] {u, v});
                present.add((long) Math.min(u, v) * 100 + Math.max(u, v));
            }
            while (true) {                              // one extra edge, no duplicates, no self-loops
                int a = 1 + rnd.nextInt(n), b = 1 + rnd.nextInt(n);
                if (a == b || present.contains((long) Math.min(a, b) * 100 + Math.max(a, b))) continue;
                es.add(new int[] {Math.min(a, b), Math.max(a, b)});
                break;
            }
            Collections.shuffle(es, rnd);
            int[][] edges = es.toArray(new int[0][]);
            check(Arrays.equals(findRedundantConnection(edges), brute(edges)), "random vs brute");
        }
        System.out.println("Day07_RedundantConnection: ALL TESTS PASSED");
    }
}
