import java.util.*;

public class Day07_NetworkDelay {

    // @@begin dijkstra
    private record Edge(int to, int weight) {}

    private record State(int node, long dist) {}

    /**
     * LC 743. times[i] = {u, v, w}: a signal sent from node u reaches node v after w time units.
     * Nodes are 1..n. Returns the time until ALL nodes have the signal, or -1 if some never do.
     * Dijkstra with lazy deletion: O((V + E) log E) = O((V + E) log V). Requires w >= 0.
     */
    static int networkDelayTime(int[][] times, int n, int k) {
        List<List<Edge>> adj = new ArrayList<>(n + 1);
        for (int i = 0; i <= n; i++) adj.add(new ArrayList<>());
        for (int[] t : times) adj.get(t[0]).add(new Edge(t[1], t[2]));

        long[] dist = new long[n + 1];
        Arrays.fill(dist, Long.MAX_VALUE);
        dist[k] = 0;
        PriorityQueue<State> pq = new PriorityQueue<>(Comparator.comparingLong(State::dist));
        pq.offer(new State(k, 0));
        int settled = 0;
        long latest = 0;
        while (!pq.isEmpty()) {
            State s = pq.poll();
            if (s.dist() > dist[s.node()]) continue;          // stale entry: a shorter path was found later
            settled++;                                          // first valid pop = final distance
            latest = s.dist();                                  // pops come out in non-decreasing order
            for (Edge e : adj.get(s.node())) {
                long candidate = s.dist() + e.weight();
                if (candidate < dist[e.to()]) {
                    dist[e.to()] = candidate;
                    pq.offer(new State(e.to(), candidate));    // no decrease-key: push a duplicate
                }
            }
        }
        return settled == n ? (int) latest : -1;
    }
    // @@end dijkstra

    // @@begin bellman
    /** Reference / brute force: Bellman-Ford, O(V * E). Also handles negative weights (no negative cycles). */
    static int networkDelayBellmanFord(int[][] times, int n, int k) {
        long[] dist = new long[n + 1];
        Arrays.fill(dist, Long.MAX_VALUE);
        dist[k] = 0;
        for (int round = 1; round < n; round++) {              // n - 1 rounds: a shortest path has < n edges
            boolean changed = false;
            for (int[] t : times) {
                if (dist[t[0]] != Long.MAX_VALUE && dist[t[0]] + t[2] < dist[t[1]]) {
                    dist[t[1]] = dist[t[0]] + t[2];
                    changed = true;
                }
            }
            if (!changed) break;
        }
        long worst = 0;
        for (int v = 1; v <= n; v++) {
            if (dist[v] == Long.MAX_VALUE) return -1;
            worst = Math.max(worst, dist[v]);
        }
        return (int) worst;
    }
    // @@end bellman

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        int[][] ex1 = {{2, 1, 1}, {2, 3, 1}, {3, 4, 1}};
        check(networkDelayTime(ex1, 4, 2) == 2, "LC ex1");
        check(networkDelayTime(new int[][] {{1, 2, 1}}, 2, 1) == 1, "LC ex2");
        check(networkDelayTime(new int[][] {{1, 2, 1}}, 2, 2) == -1, "LC ex3");
        check(networkDelayTime(new int[0][], 1, 1) == 0, "single node");
        // Direct edge is slower than a two-hop path: greedy-by-hops would be wrong.
        int[][] detour = {{1, 2, 10}, {1, 3, 1}, {3, 2, 1}};
        check(networkDelayTime(detour, 3, 1) == 2, "detour");
        // Zero-weight edges and parallel edges.
        int[][] zeros = {{1, 2, 0}, {2, 3, 0}, {1, 3, 5}, {1, 3, 0}};
        check(networkDelayTime(zeros, 3, 1) == 0, "zero weights");
        check(networkDelayBellmanFord(ex1, 4, 2) == 2 && networkDelayBellmanFord(detour, 3, 1) == 2
                && networkDelayBellmanFord(new int[][] {{1, 2, 1}}, 2, 2) == -1, "bellman-ford on examples");
        // Negative edge: Dijkstra's answer is wrong, Bellman-Ford's is right.
        int[][] negative = {{1, 2, 2}, {1, 3, 3}, {3, 2, -2}, {2, 4, 1}};
        check(networkDelayBellmanFord(negative, 4, 1) == 3, "bellman-ford handles negative");
        check(networkDelayTime(negative, 4, 1) != networkDelayBellmanFord(negative, 4, 1),
                "demonstration: dijkstra is not valid with negative edges");

        Random rnd = new Random(743);
        for (int iter = 0; iter < 5000; iter++) {
            int n = 1 + rnd.nextInt(12);
            int m = rnd.nextInt(n * 3);
            int[][] times = new int[m][];
            for (int i = 0; i < m; i++) {
                times[i] = new int[] {1 + rnd.nextInt(n), 1 + rnd.nextInt(n), rnd.nextInt(20)};
            }
            int k = 1 + rnd.nextInt(n);
            check(networkDelayTime(times, n, k) == networkDelayBellmanFord(times, n, k), "random vs bellman-ford");
        }
        System.out.println("Day07_NetworkDelay: ALL TESTS PASSED");
    }
}
