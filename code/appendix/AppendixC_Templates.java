import java.util.*;

/** Appendix C — the one-page template set, each template compiled and tested. */
public class AppendixC_Templates {

    // >>> t-binary-search
    /** First index in [lo, hi) where pred is true, or hi if none. pred must be F..F T..T. */
    static int firstTrue(int lo, int hi, java.util.function.IntPredicate pred) {
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (pred.test(mid)) hi = mid; else lo = mid + 1;
        }
        return lo;
    }
    // lower bound: firstTrue(0, a.length, i -> a[i] >= x)
    // upper bound: firstTrue(0, a.length, i -> a[i] >  x)
    // <<< t-binary-search

    // >>> t-sliding-window
    /** Longest window with at most k distinct values. Expand right; shrink left while invalid. */
    static int longestAtMostKDistinct(int[] a, int k) {
        Map<Integer, Integer> inWindow = new HashMap<>();
        int best = 0;
        for (int left = 0, right = 0; right < a.length; right++) {
            inWindow.merge(a[right], 1, Integer::sum);
            while (inWindow.size() > k) {                                   // invalid -> shrink
                inWindow.merge(a[left], -1, (o, d) -> o + d == 0 ? null : o + d);
                left++;
            }
            best = Math.max(best, right - left + 1);                        // valid -> record
        }
        return best;
    }
    // <<< t-sliding-window

    // >>> t-prefix-sum
    /** Number of contiguous subarrays summing to k (works with negatives). */
    static int countSubarraysWithSum(int[] a, int k) {
        Map<Long, Integer> seen = new HashMap<>();
        seen.put(0L, 1);                                                    // empty prefix
        long prefix = 0;
        int count = 0;
        for (int x : a) {
            prefix += x;
            count += seen.getOrDefault(prefix - k, 0);
            seen.merge(prefix, 1, Integer::sum);
        }
        return count;
    }
    // <<< t-prefix-sum

    // >>> t-merge-intervals
    static List<int[]> mergeIntervals(int[][] intervals) {
        int[][] sorted = intervals.clone();
        Arrays.sort(sorted, Comparator.comparingInt(iv -> iv[0]));
        List<int[]> out = new ArrayList<>();
        for (int[] iv : sorted) {
            if (!out.isEmpty() && iv[0] <= out.get(out.size() - 1)[1]) {
                int[] last = out.get(out.size() - 1);
                last[1] = Math.max(last[1], iv[1]);
            } else {
                out.add(new int[]{iv[0], iv[1]});
            }
        }
        return out;
    }
    // <<< t-merge-intervals

    // >>> t-monotonic-stack
    /** For each i, index of the next strictly greater element, or -1. */
    static int[] nextGreater(int[] a) {
        int[] next = new int[a.length];
        Arrays.fill(next, -1);
        Deque<Integer> stack = new ArrayDeque<>();                          // indices, values decreasing
        for (int i = 0; i < a.length; i++) {
            while (!stack.isEmpty() && a[stack.peek()] < a[i]) next[stack.pop()] = i;
            stack.push(i);
        }
        return next;
    }
    // <<< t-monotonic-stack

    // >>> t-top-k
    /** k largest values, largest first. Heap head = worst kept. O(n log k). */
    static List<Integer> topK(int[] a, int k) {
        PriorityQueue<Integer> heap = new PriorityQueue<>();                // min-heap
        for (int x : a) {
            heap.offer(x);
            if (heap.size() > k) heap.poll();
        }
        List<Integer> out = new ArrayList<>(heap);
        out.sort(Comparator.reverseOrder());
        return out;
    }
    // <<< t-top-k

    // >>> t-bfs-grid
    static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** Fewest steps from (sr,sc) to (tr,tc) through cells == 0; -1 if unreachable. */
    static int shortestPath(int[][] grid, int sr, int sc, int tr, int tc) {
        int rows = grid.length, cols = grid[0].length;
        if (grid[sr][sc] != 0 || grid[tr][tc] != 0) return -1;
        boolean[][] seen = new boolean[rows][cols];
        Deque<int[]> queue = new ArrayDeque<>();
        queue.offer(new int[]{sr, sc});
        seen[sr][sc] = true;                                                // mark on ENQUEUE
        for (int steps = 0; !queue.isEmpty(); steps++) {
            for (int n = queue.size(); n > 0; n--) {                        // one BFS level
                int[] cur = queue.poll();
                if (cur[0] == tr && cur[1] == tc) return steps;
                for (int[] d : DIRS) {
                    int r = cur[0] + d[0], c = cur[1] + d[1];
                    if (r < 0 || c < 0 || r >= rows || c >= cols || seen[r][c] || grid[r][c] != 0) continue;
                    seen[r][c] = true;
                    queue.offer(new int[]{r, c});
                }
            }
        }
        return -1;
    }
    // <<< t-bfs-grid

    // >>> t-topo-sort
    /** Kahn's algorithm. edges[i] = {before, after}. Returns an order, or empty list if a cycle exists. */
    static List<Integer> topoOrder(int n, int[][] edges) {
        List<List<Integer>> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(new ArrayList<>());
        int[] indegree = new int[n];
        for (int[] e : edges) { out.get(e[0]).add(e[1]); indegree[e[1]]++; }
        Deque<Integer> ready = new ArrayDeque<>();
        for (int i = 0; i < n; i++) if (indegree[i] == 0) ready.offer(i);
        List<Integer> order = new ArrayList<>();
        while (!ready.isEmpty()) {
            int u = ready.poll();
            order.add(u);
            for (int v : out.get(u)) if (--indegree[v] == 0) ready.offer(v);
        }
        return order.size() == n ? order : List.of();
    }
    // <<< t-topo-sort

    // >>> t-dijkstra
    /** Shortest distances from src; edges[i] = {u, v, w}, w >= 0, directed. Unreachable = Long.MAX_VALUE. */
    static long[] dijkstra(int n, int[][] edges, int src) {
        List<List<int[]>> adj = new ArrayList<>();
        for (int i = 0; i < n; i++) adj.add(new ArrayList<>());
        for (int[] e : edges) adj.get(e[0]).add(new int[]{e[1], e[2]});
        long[] dist = new long[n];
        Arrays.fill(dist, Long.MAX_VALUE);
        dist[src] = 0;
        PriorityQueue<long[]> pq = new PriorityQueue<>(Comparator.comparingLong(x -> x[0]));
        pq.offer(new long[]{0, src});
        while (!pq.isEmpty()) {
            long[] top = pq.poll();
            int u = (int) top[1];
            if (top[0] > dist[u]) continue;                                 // stale entry (lazy deletion)
            for (int[] e : adj.get(u)) {
                long nd = dist[u] + e[1];
                if (nd < dist[e[0]]) { dist[e[0]] = nd; pq.offer(new long[]{nd, e[0]}); }
            }
        }
        return dist;
    }
    // <<< t-dijkstra

    // >>> t-union-find
    static final class UnionFind {
        private final int[] parent, size;
        private int components;

        UnionFind(int n) {
            parent = new int[n];
            size = new int[n];
            components = n;
            for (int i = 0; i < n; i++) { parent[i] = i; size[i] = 1; }
        }

        int find(int x) {
            while (parent[x] != x) {
                parent[x] = parent[parent[x]];                              // path halving
                x = parent[x];
            }
            return x;
        }

        boolean union(int a, int b) {
            int ra = find(a), rb = find(b);
            if (ra == rb) return false;
            if (size[ra] < size[rb]) { int t = ra; ra = rb; rb = t; }       // union by size
            parent[rb] = ra;
            size[ra] += size[rb];
            components--;
            return true;
        }

        int components() { return components; }
    }
    // <<< t-union-find

    // >>> t-backtracking
    /** All subsets of distinct values: choose / explore / un-choose. */
    static List<List<Integer>> subsets(int[] nums) {
        List<List<Integer>> out = new ArrayList<>();
        backtrack(nums, 0, new ArrayList<>(), out);
        return out;
    }

    private static void backtrack(int[] nums, int start, List<Integer> path, List<List<Integer>> out) {
        out.add(new ArrayList<>(path));                                     // COPY the path
        for (int i = start; i < nums.length; i++) {
            path.add(nums[i]);                                              // choose
            backtrack(nums, i + 1, path, out);                              // explore
            path.remove(path.size() - 1);                                   // un-choose
        }
    }
    // <<< t-backtracking

    // >>> t-dp
    /** Min coins to make amount, or -1. State: best[a] = min coins for amount a. */
    static int coinChange(int[] coins, int amount) {
        int[] best = new int[amount + 1];
        Arrays.fill(best, Integer.MAX_VALUE);
        best[0] = 0;                                                        // base case
        for (int a = 1; a <= amount; a++) {                                 // order: small -> large
            for (int c : coins) {
                if (c <= a && best[a - c] != Integer.MAX_VALUE) best[a] = Math.min(best[a], best[a - c] + 1);
            }
        }
        return best[amount] == Integer.MAX_VALUE ? -1 : best[amount];       // answer location
    }
    // <<< t-dp

    // >>> t-floor-lookup
    /** "Value as of time t": latest write at or before t. */
    static final class Versioned<V> {
        private final Map<String, TreeMap<Long, V>> history = new HashMap<>();

        void put(String key, long time, V value) {
            history.computeIfAbsent(key, k -> new TreeMap<>()).put(time, value);
        }

        V get(String key, long time) {
            TreeMap<Long, V> versions = history.get(key);
            if (versions == null) return null;
            Map.Entry<Long, V> e = versions.floorEntry(time);
            return e == null ? null : e.getValue();
        }
    }
    // <<< t-floor-lookup

    // ------------------------------------------------------------------ tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    public static void main(String[] args) {
        Random rnd = new Random(99);

        int[] sorted = {1, 3, 3, 3, 7};
        check(firstTrue(0, 5, i -> sorted[i] >= 3) == 1, "lower bound");
        check(firstTrue(0, 5, i -> sorted[i] > 3) == 4, "upper bound");
        check(firstTrue(0, 5, i -> sorted[i] > 9) == 5, "none -> hi");
        check(firstTrue(0, 0, i -> true) == 0, "empty range");

        for (int t = 0; t < 3000; t++) {
            int n = rnd.nextInt(15);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(7) - 3;
            int k = rnd.nextInt(4);
            // brute-force sliding window
            int best = 0;
            for (int i = 0; i < n; i++) for (int j = i; j < n; j++) {
                Set<Integer> s = new HashSet<>();
                for (int x = i; x <= j; x++) s.add(a[x]);
                if (s.size() <= k) best = Math.max(best, j - i + 1);
            }
            check(longestAtMostKDistinct(a, k) == best, "sliding window");
            // brute-force prefix sums
            int target = rnd.nextInt(7) - 3, cnt = 0;
            for (int i = 0; i < n; i++) { int s = 0; for (int j = i; j < n; j++) { s += a[j]; if (s == target) cnt++; } }
            check(countSubarraysWithSum(a, target) == cnt, "prefix sum");
            // brute-force next greater
            int[] ng = nextGreater(a);
            for (int i = 0; i < n; i++) {
                int exp = -1;
                for (int j = i + 1; j < n; j++) if (a[j] > a[i]) { exp = j; break; }
                check(ng[i] == exp, "next greater");
            }
            // top k
            int kk = n == 0 ? 0 : 1 + rnd.nextInt(n);
            List<Integer> all = new ArrayList<>();
            for (int x : a) all.add(x);
            all.sort(Comparator.reverseOrder());
            check(topK(a, kk).equals(all.subList(0, kk)), "top k");
        }

        List<int[]> merged = mergeIntervals(new int[][]{{8, 10}, {1, 3}, {2, 6}, {15, 18}, {6, 7}});
        check(merged.size() == 3 && Arrays.equals(merged.get(0), new int[]{1, 7})
                && Arrays.equals(merged.get(1), new int[]{8, 10}), "merge intervals");
        check(mergeIntervals(new int[0][]).isEmpty(), "merge empty");

        int[][] grid = {{0, 0, 0}, {1, 1, 0}, {0, 0, 0}};
        check(shortestPath(grid, 0, 0, 2, 0) == 6, "grid BFS around a wall");
        check(shortestPath(grid, 0, 0, 0, 0) == 0, "start == target");
        check(shortestPath(new int[][]{{0, 1}, {1, 0}}, 0, 0, 1, 1) == -1, "unreachable");

        List<Integer> order = topoOrder(4, new int[][]{{0, 1}, {1, 2}, {0, 3}, {3, 2}});
        check(order.size() == 4 && order.get(0) == 0 && order.get(3) == 2, "topo order");
        check(topoOrder(2, new int[][]{{0, 1}, {1, 0}}).isEmpty(), "cycle");

        // Dijkstra vs Bellman-Ford
        for (int t = 0; t < 500; t++) {
            int n = 1 + rnd.nextInt(7), m = rnd.nextInt(15);
            int[][] edges = new int[m][];
            for (int i = 0; i < m; i++) edges[i] = new int[]{rnd.nextInt(n), rnd.nextInt(n), rnd.nextInt(10)};
            long[] bf = new long[n];
            Arrays.fill(bf, Long.MAX_VALUE);
            bf[0] = 0;
            for (int it = 0; it < n; it++)
                for (int[] e : edges)
                    if (bf[e[0]] != Long.MAX_VALUE && bf[e[0]] + e[2] < bf[e[1]]) bf[e[1]] = bf[e[0]] + e[2];
            check(Arrays.equals(dijkstra(n, edges, 0), bf), "dijkstra vs bellman-ford");
        }

        UnionFind uf = new UnionFind(5);
        check(uf.union(0, 1) && uf.union(3, 4) && !uf.union(1, 0), "union");
        check(uf.find(0) == uf.find(1) && uf.find(0) != uf.find(3) && uf.components() == 3, "components");

        List<List<Integer>> subs = subsets(new int[]{1, 2, 3});
        check(subs.size() == 8 && subs.contains(List.of(1, 3)) && subs.contains(List.of()), "subsets");

        check(coinChange(new int[]{1, 3, 4}, 6) == 2, "coin change 3+3 (greedy would say 3)");
        check(coinChange(new int[]{2}, 3) == -1 && coinChange(new int[]{5}, 0) == 0, "coin change edges");

        Versioned<String> plan = new Versioned<>();
        plan.put("cust1", 10, "starter");
        plan.put("cust1", 20, "pro");
        check(plan.get("cust1", 5) == null && "starter".equals(plan.get("cust1", 19))
                && "pro".equals(plan.get("cust1", 20)) && plan.get("x", 1) == null, "floor lookup");

        System.out.println("AppendixC_Templates: PASS (" + checks + " checks)");
    }
}
