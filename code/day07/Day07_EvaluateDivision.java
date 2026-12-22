import java.util.*;

public class Day07_EvaluateDivision {

    // @@begin solution
    private record Edge(String to, double factor) {}

    /**
     * LC 399. equations[i] = [A, B] with values[i] = A / B.
     * Each query [C, D] asks C / D: product of factors along any path C -> D; -1.0 if unknown.
     * Build a weighted graph with both directions (A->B: v, B->A: 1/v), BFS per query.
     * O(Q * (V + E)).
     */
    static double[] calcEquation(List<List<String>> equations, double[] values, List<List<String>> queries) {
        Map<String, List<Edge>> graph = new HashMap<>();
        for (int i = 0; i < equations.size(); i++) {
            String a = equations.get(i).get(0), b = equations.get(i).get(1);
            graph.computeIfAbsent(a, k -> new ArrayList<>()).add(new Edge(b, values[i]));
            graph.computeIfAbsent(b, k -> new ArrayList<>()).add(new Edge(a, 1.0 / values[i]));
        }
        double[] answers = new double[queries.size()];
        for (int q = 0; q < queries.size(); q++) {
            answers[q] = evaluate(graph, queries.get(q).get(0), queries.get(q).get(1));
        }
        return answers;
    }

    private static double evaluate(Map<String, List<Edge>> graph, String from, String to) {
        if (!graph.containsKey(from) || !graph.containsKey(to)) return -1.0;   // unknown symbol, even x/x
        if (from.equals(to)) return 1.0;
        Map<String, Double> ratio = new HashMap<>();        // ratio.get(x) = from / x
        Deque<String> queue = new ArrayDeque<>();
        ratio.put(from, 1.0);
        queue.offer(from);
        while (!queue.isEmpty()) {
            String cur = queue.poll();
            for (Edge r : graph.get(cur)) {
                if (ratio.containsKey(r.to())) continue;
                double value = ratio.get(cur) * r.factor();
                if (r.to().equals(to)) return value;
                ratio.put(r.to(), value);
                queue.offer(r.to());
            }
        }
        return -1.0;                                         // different components
    }
    // @@end solution

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static boolean close(double a, double b) {
        return Math.abs(a - b) <= 1e-9 * Math.max(1.0, Math.abs(b));
    }

    public static void main(String[] args) {
        List<List<String>> eq = List.of(List.of("a", "b"), List.of("b", "c"));
        double[] vals = {2.0, 3.0};
        List<List<String>> qs = List.of(List.of("a", "c"), List.of("b", "a"), List.of("a", "e"),
                List.of("a", "a"), List.of("x", "x"));
        double[] want = {6.0, 0.5, -1.0, 1.0, -1.0};
        double[] got = calcEquation(eq, vals, qs);
        for (int i = 0; i < want.length; i++) check(close(got[i], want[i]), "LC ex1 #" + i);

        List<List<String>> chain = List.of(List.of("EUR", "USD"), List.of("USD", "JPY"), List.of("GBP", "EUR"),
                List.of("CHF", "SEK"));
        double[] chainValues = {1.10, 150.0, 1.17, 12.0};
        double[] chainGot = calcEquation(chain, chainValues, List.of(List.of("GBP", "JPY"), List.of("JPY", "EUR"),
                List.of("USD", "SEK")));
        check(close(chainGot[0], 1.17 * 1.10 * 150.0), "GBP->JPY");
        check(close(chainGot[1], 1 / (1.10 * 150.0)), "JPY->EUR");
        check(chainGot[2] == -1.0, "disconnected components");
        check(chainGot[0] == 193.04999999999998, "GBP->JPY exact double as printed in the markdown: " + chainGot[0]);
        check(Math.abs(chainGot[1] - 1.0 / 165.0) < 1e-15, "JPY->EUR = 1/165");

        // Random: assign hidden true values; equations are exact ratios; queries must match or be -1.
        Random rnd = new Random(399);
        for (int iter = 0; iter < 3000; iter++) {
            int n = 1 + rnd.nextInt(8);
            double[] hidden = new double[n];
            for (int i = 0; i < n; i++) hidden[i] = 0.5 + rnd.nextDouble() * 10;
            int m = rnd.nextInt(n + 2);
            List<List<String>> eqs = new ArrayList<>();
            double[] v = new double[m];
            int[] parent = new int[n];
            for (int i = 0; i < n; i++) parent[i] = i;
            for (int i = 0; i < m; i++) {
                int a = rnd.nextInt(n), b = rnd.nextInt(n);
                eqs.add(List.of("v" + a, "v" + b));
                v[i] = hidden[a] / hidden[b];
                parent[root(parent, a)] = root(parent, b);
            }
            Set<Integer> mentioned = new HashSet<>();
            for (List<String> e : eqs) for (String s : e) mentioned.add(Integer.parseInt(s.substring(1)));
            List<List<String>> queries = new ArrayList<>();
            for (int i = 0; i < 6; i++) queries.add(List.of("v" + rnd.nextInt(n + 1), "v" + rnd.nextInt(n + 1)));
            double[] ans = calcEquation(eqs, v, queries);
            for (int i = 0; i < queries.size(); i++) {
                int c = Integer.parseInt(queries.get(i).get(0).substring(1));
                int d = Integer.parseInt(queries.get(i).get(1).substring(1));
                boolean known = mentioned.contains(c) && mentioned.contains(d) && root(parent, c) == root(parent, d);
                double expected = known ? hidden[c] / hidden[d] : -1.0;
                check(close(ans[i], expected), "random query " + queries.get(i) + " got " + ans[i] + " want " + expected);
            }
        }
        System.out.println("Day07_EvaluateDivision: ALL TESTS PASSED");
    }

    static int root(int[] p, int x) {
        while (p[x] != x) x = p[x];
        return x;
    }
}
