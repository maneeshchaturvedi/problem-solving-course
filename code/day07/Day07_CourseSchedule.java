import java.util.*;

public class Day07_CourseSchedule {

    // @@begin lc
    /**
     * LC 210. prerequisites[i] = {a, b} means b must run before a (edge b -> a).
     * Returns any valid order, or an empty array if a cycle makes it impossible. O(V + E).
     */
    static int[] findOrder(int numCourses, int[][] prerequisites) {
        List<List<Integer>> next = new ArrayList<>(numCourses);
        for (int i = 0; i < numCourses; i++) next.add(new ArrayList<>());
        int[] indegree = new int[numCourses];
        for (int[] p : prerequisites) {
            next.get(p[1]).add(p[0]);
            indegree[p[0]]++;
        }
        Deque<Integer> ready = new ArrayDeque<>();
        for (int i = 0; i < numCourses; i++) if (indegree[i] == 0) ready.offer(i);
        int[] order = new int[numCourses];
        int done = 0;
        while (!ready.isEmpty()) {
            int u = ready.poll();
            order[done++] = u;
            for (int v : next.get(u)) {
                if (--indegree[v] == 0) ready.offer(v);
            }
        }
        return done == numCourses ? order : new int[0];
    }
    // @@end lc

    // @@begin cycle
    /** Either a full order or one concrete cycle, e.g. [3, 4, 5, 3]. */
    record OrderOrCycle(List<Integer> order, List<Integer> cycle) {
        boolean ok() { return cycle.isEmpty(); }
    }

    static OrderOrCycle findOrderOrCycle(int n, int[][] prerequisites) {
        List<List<Integer>> next = new ArrayList<>(n);
        List<List<Integer>> prev = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            next.add(new ArrayList<>());
            prev.add(new ArrayList<>());
        }
        int[] indegree = new int[n];
        for (int[] d : prerequisites) {                  // {a, b}: a depends on b  =>  b -> a
            next.get(d[1]).add(d[0]);
            prev.get(d[0]).add(d[1]);
            indegree[d[0]]++;
        }
        Deque<Integer> ready = new ArrayDeque<>();
        for (int i = 0; i < n; i++) if (indegree[i] == 0) ready.offer(i);
        List<Integer> order = new ArrayList<>(n);
        boolean[] scheduled = new boolean[n];
        while (!ready.isEmpty()) {
            int u = ready.poll();
            order.add(u);
            scheduled[u] = true;
            for (int v : next.get(u)) {
                if (--indegree[v] == 0) ready.offer(v);
            }
        }
        if (order.size() == n) return new OrderOrCycle(order, List.of());
        return new OrderOrCycle(order, findCycle(n, prev, scheduled));
    }

    /**
     * Every unscheduled node still has an unscheduled predecessor (otherwise its indegree would have
     * hit 0). So walking backwards along unscheduled predecessors never gets stuck and, with finitely
     * many nodes, must revisit one: that loop is a cycle. O(V + E).
     */
    private static List<Integer> findCycle(int n, List<List<Integer>> prev, boolean[] scheduled) {
        int start = 0;
        while (scheduled[start]) start++;
        int[] stepSeen = new int[n];
        Arrays.fill(stepSeen, -1);
        List<Integer> walk = new ArrayList<>();
        int cur = start;
        while (stepSeen[cur] == -1) {
            stepSeen[cur] = walk.size();
            walk.add(cur);
            int pred = -1;
            for (int p : prev.get(cur)) {
                if (!scheduled[p]) {
                    pred = p;
                    break;
                }
            }
            cur = pred;                              // guaranteed != -1 by the argument above
        }
        // walk[stepSeen[cur]..] is the loop, traversed against edge direction; reverse it.
        List<Integer> cycle = new ArrayList<>(walk.subList(stepSeen[cur], walk.size()));
        Collections.reverse(cycle);
        cycle.add(cycle.get(0));                     // close it: [x, y, z, x] means x -> y -> z -> x
        return cycle;
    }
    // @@end cycle

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static boolean validOrder(int n, int[][] deps, List<Integer> order) {
        if (order.size() != n) return false;
        int[] pos = new int[n];
        Arrays.fill(pos, -1);
        for (int i = 0; i < n; i++) {
            if (pos[order.get(i)] != -1) return false;
            pos[order.get(i)] = i;
        }
        for (int[] d : deps) if (pos[d[1]] >= pos[d[0]]) return false;
        return true;
    }

    static boolean validCycle(int[][] deps, List<Integer> cycle) {
        if (cycle.size() < 2 || !cycle.get(0).equals(cycle.get(cycle.size() - 1))) return false;
        Set<Long> edges = new HashSet<>();
        for (int[] d : deps) edges.add(((long) d[1] << 32) | d[0]);          // b -> a
        for (int i = 0; i + 1 < cycle.size(); i++) {
            if (!edges.contains(((long) cycle.get(i) << 32) | cycle.get(i + 1))) return false;
        }
        return new HashSet<>(cycle.subList(0, cycle.size() - 1)).size() == cycle.size() - 1;   // simple
    }

    static boolean bruteHasCycle(int n, int[][] deps) {
        boolean[][] reach = new boolean[n][n];
        for (int[] d : deps) reach[d[1]][d[0]] = true;
        for (int k = 0; k < n; k++) for (int i = 0; i < n; i++) for (int j = 0; j < n; j++)
            if (reach[i][k] && reach[k][j]) reach[i][j] = true;
        for (int i = 0; i < n; i++) if (reach[i][i]) return true;
        return false;
    }

    public static void main(String[] args) {
        int[][] ex2 = {{1, 0}, {2, 0}, {3, 1}, {3, 2}};
        int[] o = findOrder(4, ex2);
        check(validOrder(4, ex2, Arrays.stream(o).boxed().toList()), "LC ex2");
        check(Arrays.equals(findOrder(2, new int[][] {{1, 0}}), new int[] {0, 1}), "LC ex1");
        check(Arrays.equals(findOrder(1, new int[0][]), new int[] {0}), "LC ex3");
        check(findOrder(2, new int[][] {{1, 0}, {0, 1}}).length == 0, "2-cycle");
        check(Arrays.equals(o, new int[] {0, 1, 2, 3}), "LC ex2 exact FIFO order: " + Arrays.toString(o));

        int[][] ex5 = {{1, 0}, {2, 1}, {3, 2}, {4, 3}, {5, 4}, {3, 5}};   // 3 -> 4 -> 5 -> 3
        OrderOrCycle res = findOrderOrCycle(6, ex5);
        check(!res.ok() && res.order().equals(List.of(0, 1, 2)), "partial order before the cycle");
        check(res.cycle().equals(List.of(3, 4, 5, 3)) || res.cycle().equals(List.of(4, 5, 3, 4))
                || res.cycle().equals(List.of(5, 3, 4, 5)), "cycle reported " + res.cycle());
        check(validCycle(ex5, res.cycle()), "cycle edges exist");
        check(res.cycle().equals(List.of(4, 5, 3, 4)), "exact cycle from the predecessor walk: " + res.cycle());
        check(findOrderOrCycle(2, new int[][] {{1, 0}}).order().equals(List.of(0, 1))
                && findOrderOrCycle(2, new int[][] {{1, 0}}).ok(), "findOrderOrCycle on LC ex1");
        check(findOrderOrCycle(1, new int[][] {{0, 0}}).order().isEmpty(), "self-dependency schedules nothing");
        check(findOrderOrCycle(1, new int[][] {{0, 0}}).cycle().equals(List.of(0, 0)), "self-dependency");
        check(findOrderOrCycle(0, new int[0][]).ok(), "n = 0");
        // A node downstream of a cycle is unscheduled but NOT on the cycle; cycle must exclude it.
        OrderOrCycle p2 = findOrderOrCycle(3, new int[][] {{1, 0}, {0, 1}, {2, 1}});
        check(validCycle(new int[][] {{1, 0}, {0, 1}, {2, 1}}, p2.cycle()) && !p2.cycle().contains(2), "downstream excluded");

        Random rnd = new Random(210);
        for (int iter = 0; iter < 5000; iter++) {
            int n = 1 + rnd.nextInt(10);
            int m = rnd.nextInt(2 * n);
            int[][] deps = new int[m][];
            boolean dagOnly = rnd.nextBoolean();
            for (int i = 0; i < m; i++) {
                int a = rnd.nextInt(n), b = rnd.nextInt(n);
                if (dagOnly && a <= b) { if (a == b) continue; int t = a; a = b; b = t; }  // b < a: acyclic
                deps[i] = new int[] {a, b};
            }
            deps = Arrays.stream(deps).filter(Objects::nonNull).toArray(int[][]::new);
            boolean cyc = bruteHasCycle(n, deps);
            int[] lc = findOrder(n, deps);
            OrderOrCycle pl = findOrderOrCycle(n, deps);
            check((lc.length == 0) == cyc && pl.ok() == !cyc, "cycle agreement");
            if (!cyc) {
                check(validOrder(n, deps, Arrays.stream(lc).boxed().toList()), "lc order valid");
                check(validOrder(n, deps, pl.order()), "findOrderOrCycle order valid");
            } else {
                check(validCycle(deps, pl.cycle()), "reported cycle is real: " + pl.cycle());
            }
        }
        System.out.println("Day07_CourseSchedule: ALL TESTS PASSED");
    }
}
