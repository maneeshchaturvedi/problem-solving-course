import java.util.*;

/**
 * 0/1 Knapsack: choose items (weight, value) to maximise value within a capacity.
 * 2-D table with reconstruction, 1-D with reverse iteration, and the forward-iteration (unbounded) variant.
 */
public class Day08_Knapsack {

    // >>> knapsack-2d
    /**
     * best[i][w] = max value using only items 0..i-1 within capacity w.
     * best[i][w] = max(best[i-1][w], best[i-1][w - weights[i-1]] + values[i-1]) when it fits.
     * Assumes weights[i] >= 0, values[i] >= 0, capacity >= 0.
     */
    static long[][] knapsackTable(int[] weights, int[] values, int capacity) {
        int n = weights.length;
        long[][] best = new long[n + 1][capacity + 1];   // row 0: no items -> 0 everywhere
        for (int i = 1; i <= n; i++) {
            int cost = weights[i - 1];
            for (int w = 0; w <= capacity; w++) {
                best[i][w] = best[i - 1][w];             // skip item i-1
                if (cost <= w) {
                    best[i][w] = Math.max(best[i][w], best[i - 1][w - cost] + values[i - 1]);
                }
            }
        }
        return best;
    }

    /** Indices of the chosen items: walk rows upward; a changed value means the item was taken. */
    static List<Integer> chooseItems(int[] weights, int[] values, int capacity) {
        long[][] best = knapsackTable(weights, values, capacity);
        List<Integer> chosen = new ArrayList<>();
        int w = capacity;
        for (int i = weights.length; i >= 1; i--) {
            if (best[i][w] != best[i - 1][w]) {         // could not have got here by skipping
                chosen.add(i - 1);
                w -= weights[i - 1];
            }
        }
        Collections.reverse(chosen);
        return chosen;
    }
    // <<< knapsack-2d

    // >>> knapsack-1d
    /** One row reused. w runs DOWNWARD so best[w - cost] still holds the previous row's value. */
    static long knapsack(int[] weights, int[] values, int capacity) {
        long[] best = new long[capacity + 1];
        for (int i = 0; i < weights.length; i++) {
            int cost = weights[i];
            for (int w = capacity; w >= cost; w--) {     // reverse: each item used at most once
                best[w] = Math.max(best[w], best[w - cost] + values[i]);
            }
        }
        return best[capacity];
    }
    // <<< knapsack-1d

    // >>> knapsack-unbounded
    /** Forward iteration reads THIS row's best[w - cost], i.e. the item may be reused: unbounded knapsack. */
    static long unboundedKnapsack(int[] weights, int[] values, int capacity) {
        long[] best = new long[capacity + 1];
        for (int i = 0; i < weights.length; i++) {
            int cost = weights[i];
            if (cost == 0) continue;                     // assume costs > 0: a free item would repeat forever
            for (int w = cost; w <= capacity; w++) {
                best[w] = Math.max(best[w], best[w - cost] + values[i]);
            }
        }
        return best[capacity];
    }
    // <<< knapsack-unbounded

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static long bruteZeroOne(int[] t, int[] r, int capacity) {
        long best = 0;
        for (int mask = 0; mask < (1 << t.length); mask++) {
            long cost = 0, value = 0;
            for (int i = 0; i < t.length; i++) {
                if ((mask & (1 << i)) != 0) {
                    cost += t[i];
                    value += r[i];
                }
            }
            if (cost <= capacity) best = Math.max(best, value);
        }
        return best;
    }

    private static long bruteUnbounded(int[] t, int[] r, int idx, int capacity) {
        if (idx == t.length) return 0;
        long best = bruteUnbounded(t, r, idx + 1, capacity);
        if (t[idx] == 0) return best;
        for (int k = 1; (long) k * t[idx] <= capacity; k++) {
            best = Math.max(best, (long) k * r[idx] + bruteUnbounded(t, r, idx + 1, capacity - k * t[idx]));
        }
        return best;
    }

    public static void main(String[] args) {
        int[] weights = {1200, 800, 1500, 400, 700};
        int[] values = {60, 45, 70, 15, 40};
        int capacity = 2500;
        check(knapsack(weights, values, capacity) == 120, "items 0,1,3 -> 120");
        check(knapsackTable(weights, values, capacity)[5][2500] == 120, "2-D agrees");
        check(chooseItems(weights, values, capacity).equals(List.of(0, 1, 3)), "chosen 0,1,3");

        int[] t = {1, 3, 4, 5}, r = {1, 4, 5, 7};
        check(knapsack(t, r, 7) == 9, "classic 0/1: items 3+4 -> 4+5");
        check(Arrays.deepEquals(knapsackTable(t, r, 7), new long[][]{
                {0, 0, 0, 0, 0, 0, 0, 0}, {0, 1, 1, 1, 1, 1, 1, 1}, {0, 1, 1, 4, 5, 5, 5, 5},
                {0, 1, 1, 4, 5, 6, 6, 9}, {0, 1, 1, 4, 5, 7, 8, 9}}), "classic table");
        check(chooseItems(t, r, 7).equals(List.of(1, 2)), "classic: items 1 and 2 (weights 3 + 4)");
        long[][] table = knapsackTable(weights, values, capacity);
        check(table[5][2500] == 120 && table[4][2500] == 120 && table[3][2500] == 115
                && table[3][2100] == 105 && table[2][2100] == 105 && table[1][2100] == 60
                && table[1][1300] == 60 && table[0][1300] == 0, "reconstruction walk values");
        check(unboundedKnapsack(t, r, 7) == 9, "unbounded best is also 9 here (3+4 or 1+1+5)");
        check(knapsack(new int[]{2}, new int[]{3}, 4) == 3, "0/1: single item once");
        check(unboundedKnapsack(new int[]{2}, new int[]{3}, 4) == 6, "forward iteration reuses the item");
        check(knapsack(new int[]{}, new int[]{}, 10) == 0, "no items");
        check(knapsack(new int[]{5}, new int[]{9}, 0) == 0, "zero capacity");
        check(knapsack(new int[]{0, 0}, new int[]{3, 4}, 0) == 7, "free items all taken");
        check(chooseItems(new int[]{0, 0}, new int[]{3, 4}, 0).equals(List.of(0, 1)), "free items chosen");
        check(knapsack(new int[]{10}, new int[]{9}, 9) == 0, "does not fit");

        Random rnd = new Random(416);
        for (int trial = 0; trial < 3000; trial++) {
            int n = rnd.nextInt(11);
            int[] tt = new int[n], rr = new int[n];
            for (int i = 0; i < n; i++) {
                tt[i] = rnd.nextInt(10);                 // includes zero-cost items
                rr[i] = rnd.nextInt(20);
            }
            int b = rnd.nextInt(30);
            long expect = bruteZeroOne(tt, rr, b);
            check(knapsack(tt, rr, b) == expect, "1-D vs brute");
            check(knapsackTable(tt, rr, b)[n][b] == expect, "2-D vs brute");
            List<Integer> chosen = chooseItems(tt, rr, b);
            long cost = 0, value = 0;
            for (int i : chosen) {
                cost += tt[i];
                value += rr[i];
            }
            check(cost <= b && value == expect && new HashSet<>(chosen).size() == chosen.size(),
                    "reconstruction is feasible, optimal, no repeats");
            if (n <= 6) {
                check(unboundedKnapsack(tt, rr, b) == bruteUnbounded(tt, rr, 0, b), "unbounded vs brute");
            }
        }
        int[] bigR = new int[40];
        int[] bigT = new int[40];
        Arrays.fill(bigR, Integer.MAX_VALUE);
        Arrays.fill(bigT, 1);
        check(knapsack(bigT, bigR, 40) == 40L * Integer.MAX_VALUE, "long accumulator avoids overflow");
        System.out.println("Day08_Knapsack: all tests passed");
    }
}
