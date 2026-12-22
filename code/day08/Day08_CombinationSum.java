import java.util.*;

/** LC 39 Combination Sum (unlimited reuse) and LC 40 Combination Sum II (each item once, duplicates in input). */
public class Day08_CombinationSum {

    // >>> combination-sum
    /**
     * LC 39: all multisets of candidates (reuse allowed) summing to target.
     * Assumes candidates are DISTINCT and POSITIVE (a zero would allow infinite depth).
     */
    static List<List<Integer>> combinationSum(int[] candidates, int target) {
        List<List<Integer>> out = new ArrayList<>();
        if (candidates == null || target < 0) return out;
        int[] c = candidates.clone();
        Arrays.sort(c);                                  // enables the "break" prune below
        search(c, 0, target, new ArrayList<>(), out);
        return out;
    }

    private static void search(int[] c, int start, int remaining, List<Integer> path, List<List<Integer>> out) {
        if (remaining == 0) {
            out.add(new ArrayList<>(path));
            return;
        }
        for (int i = start; i < c.length; i++) {
            if (c[i] > remaining) break;                 // sorted: every later candidate overshoots too
            path.add(c[i]);
            search(c, i, remaining - c[i], path, out);   // i (not i + 1): the same candidate may repeat
            path.remove(path.size() - 1);
        }
    }
    // <<< combination-sum

    // >>> combination-sum-ii
    /** LC 40: each array slot used at most once; the input may contain duplicate values. */
    static List<List<Integer>> combinationSum2(int[] candidates, int target) {
        List<List<Integer>> out = new ArrayList<>();
        if (candidates == null || target < 0) return out;
        int[] c = candidates.clone();
        Arrays.sort(c);
        searchOnce(c, 0, target, new ArrayList<>(), out);
        return out;
    }

    private static void searchOnce(int[] c, int start, int remaining, List<Integer> path, List<List<Integer>> out) {
        if (remaining == 0) {
            out.add(new ArrayList<>(path));
            return;
        }
        for (int i = start; i < c.length; i++) {
            if (i > start && c[i] == c[i - 1]) continue; // same value at same depth = duplicate branch
            if (c[i] > remaining) break;
            path.add(c[i]);
            searchOnce(c, i + 1, remaining - c[i], path, out);   // i + 1: each slot once
            path.remove(path.size() - 1);
        }
    }
    // <<< combination-sum-ii

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    /** Brute force for LC 39: choose a count for each distinct candidate independently. */
    private static void byCounts(int[] c, int idx, int remaining, List<Integer> path, Set<List<Integer>> out) {
        if (idx == c.length) {
            if (remaining == 0) {
                List<Integer> sorted = new ArrayList<>(path);
                Collections.sort(sorted);
                out.add(sorted);
            }
            return;
        }
        int added = 0;
        byCounts(c, idx + 1, remaining, path, out);      // zero copies
        while (remaining - c[idx] * (added + 1) >= 0) {
            path.add(c[idx]);
            added++;
            byCounts(c, idx + 1, remaining - c[idx] * added, path, out);
        }
        for (int k = 0; k < added; k++) path.remove(path.size() - 1);
    }

    /** Brute force for LC 40: every subset of slots via bitmask, deduplicated as sorted lists. */
    private static Set<List<Integer>> bySubsets(int[] c, int target) {
        Set<List<Integer>> out = new HashSet<>();
        for (int mask = 0; mask < (1 << c.length); mask++) {
            int sum = 0;
            List<Integer> pick = new ArrayList<>();
            for (int i = 0; i < c.length; i++) {
                if ((mask & (1 << i)) != 0) {
                    sum += c[i];
                    pick.add(c[i]);
                }
            }
            if (sum == target) {
                Collections.sort(pick);
                out.add(pick);
            }
        }
        return out;
    }

    public static void main(String[] args) {
        check(combinationSum(new int[]{2, 3, 6, 7}, 7).toString().equals("[[2, 2, 3], [7]]"), "LC 39 ex 1");
        check(combinationSum(new int[]{2, 3, 5}, 8).toString().equals("[[2, 2, 2, 2], [2, 3, 3], [3, 5]]"), "LC 39 ex 2");
        check(combinationSum(new int[]{2}, 1).isEmpty(), "LC 39 impossible");
        check(combinationSum(new int[]{5, 1}, 0).toString().equals("[[]]"), "target 0 -> empty combination");
        check(combinationSum(new int[]{3}, -1).isEmpty(), "negative target");
        check(combinationSum2(new int[]{10, 1, 2, 7, 6, 1, 5}, 8).toString()
                .equals("[[1, 1, 6], [1, 2, 5], [1, 7], [2, 6]]"), "LC 40 ex 1");
        check(combinationSum2(new int[]{2, 5, 2, 1, 2}, 5).toString().equals("[[1, 2, 2], [5]]"), "LC 40 ex 2");

        Random rnd = new Random(39);
        for (int trial = 0; trial < 1500; trial++) {
            int n = 1 + rnd.nextInt(5);
            int[] distinct = rnd.ints(1, 12).distinct().limit(n).toArray();
            int target = rnd.nextInt(25);
            List<List<Integer>> got = combinationSum(distinct, target);
            Set<List<Integer>> expect = new HashSet<>();
            byCounts(distinct, 0, target, new ArrayList<>(), expect);
            check(got.size() == expect.size() && new HashSet<>(got).equals(expect), "LC 39 vs brute");

            int m = rnd.nextInt(11);
            int[] multi = new int[m];
            for (int i = 0; i < m; i++) multi[i] = 1 + rnd.nextInt(5);
            int t2 = rnd.nextInt(15);
            List<List<Integer>> got2 = combinationSum2(multi, t2);
            Set<List<Integer>> expect2 = bySubsets(multi, t2);
            check(got2.size() == expect2.size() && new HashSet<>(got2).equals(expect2), "LC 40 vs brute");
        }
        System.out.println("Day08_CombinationSum: all tests passed");
    }
}
