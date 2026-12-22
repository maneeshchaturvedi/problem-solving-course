import java.util.*;

/**
 * The DP framework demo: LC 70 Climbing Stairs, then LC 198 House Robber in four versions
 * (plain recursion -> memoization -> tabulation -> O(1) space), plus reconstruction of the chosen houses.
 */
public class Day08_HouseRobber {

    // >>> climbing-stairs
    /** LC 70: ways to climb n steps taking 1 or 2 at a time. ways(n) = ways(n-1) + ways(n-2). */
    static long climbStairs(int n) {
        if (n < 0) return 0;
        long prev2 = 1, prev1 = 1;                       // ways(0) = 1 (empty climb), ways(1) = 1
        for (int i = 2; i <= n; i++) {
            long cur = prev1 + prev2;
            prev2 = prev1;
            prev1 = cur;
        }
        return prev1;                                    // overflows long past n = 91
    }
    // <<< climbing-stairs

    // >>> robber-recursive
    /** Step 1: the recurrence as plain recursion. best(i) = max value using houses i..n-1. O(phi^n). */
    static long robRecursive(int[] v) {
        return best(v, 0);
    }

    private static long best(int[] v, int i) {
        if (i >= v.length) return 0;                     // base: no houses left
        long skip = best(v, i + 1);
        long take = v[i] + best(v, i + 2);               // taking house i forbids house i + 1
        return Math.max(skip, take);
    }
    // <<< robber-recursive

    // >>> robber-memo
    /** Step 2: same recursion, each state computed once. O(n) time, O(n) memo + O(n) stack. */
    static long robMemo(int[] v) {
        long[] memo = new long[v.length];
        Arrays.fill(memo, -1L);
        return bestMemo(v, 0, memo);
    }

    private static long bestMemo(int[] v, int i, long[] memo) {
        if (i >= v.length) return 0;
        if (memo[i] != -1L) return memo[i];
        long result = Math.max(bestMemo(v, i + 1, memo), v[i] + bestMemo(v, i + 2, memo));
        memo[i] = result;
        return result;
    }
    // <<< robber-memo

    // >>> robber-tab
    /** Step 3: bottom-up. dp[i] = best using houses i..n-1; fill right to left; answer dp[0]. */
    static long robTab(int[] v) {
        int n = v.length;
        long[] dp = new long[n + 2];                     // dp[n] = dp[n + 1] = 0 are the base cases
        for (int i = n - 1; i >= 0; i--) {
            dp[i] = Math.max(dp[i + 1], v[i] + dp[i + 2]);
        }
        return dp[0];
    }
    // <<< robber-tab

    // >>> robber-o1
    /** Step 4: dp[i] reads only dp[i+1], dp[i+2] -> keep two scalars. O(n) time, O(1) space. */
    static long rob(int[] v) {
        if (v == null) return 0;
        long next1 = 0, next2 = 0;                       // dp[i+1], dp[i+2]
        for (int i = v.length - 1; i >= 0; i--) {
            long cur = Math.max(next1, v[i] + next2);
            next2 = next1;
            next1 = cur;
        }
        return next1;
    }
    // <<< robber-o1

    // >>> robber-reconstruct
    /** Which houses to rob: walk the full table forward, re-making each decision. */
    static List<Integer> chosenHouses(int[] v) {
        int n = v.length;
        long[] dp = new long[n + 2];
        for (int i = n - 1; i >= 0; i--) dp[i] = Math.max(dp[i + 1], v[i] + dp[i + 2]);
        List<Integer> houses = new ArrayList<>();
        int i = 0;
        while (i < n) {
            if (v[i] + dp[i + 2] > dp[i + 1]) {          // taking house i is strictly better
                houses.add(i);
                i += 2;
            } else {
                i += 1;
            }
        }
        return houses;
    }
    // <<< robber-reconstruct

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    /** Exhaustive: every subset of houses with no two adjacent. */
    private static long bruteSubsets(int[] v) {
        long bestValue = 0;
        for (int mask = 0; mask < (1 << v.length); mask++) {
            if ((mask & (mask >> 1)) != 0) continue;     // two adjacent houses chosen
            long sum = 0;
            for (int i = 0; i < v.length; i++) if ((mask & (1 << i)) != 0) sum += v[i];
            bestValue = Math.max(bestValue, sum);
        }
        return bestValue;
    }

    public static void main(String[] args) {
        check(climbStairs(0) == 1 && climbStairs(1) == 1 && climbStairs(2) == 2 && climbStairs(3) == 3
                && climbStairs(5) == 8, "climb small");
        check(climbStairs(45) == 1836311903L, "climb 45");
        check(climbStairs(-1) == 0, "climb negative");

        int[][] examples = {{1, 2, 3, 1}, {2, 7, 9, 3, 1}, {}, {5}, {2, 1}, {0, 0, 0}, {2, 1, 1, 2}};
        long[] expected = {4, 12, 0, 5, 2, 0, 4};
        for (int e = 0; e < examples.length; e++) {
            int[] v = examples[e];
            check(robRecursive(v) == expected[e] && robMemo(v) == expected[e]
                    && robTab(v) == expected[e] && rob(v) == expected[e], "example " + Arrays.toString(v));
        }
        check(rob(null) == 0, "null");
        check(chosenHouses(new int[]{2, 7, 9, 3, 1}).equals(List.of(0, 2, 4)), "reconstruct 2,7,9,3,1");
        check(chosenHouses(new int[]{2, 1, 1, 2}).equals(List.of(0, 3)), "reconstruct 2,1,1,2");
        check(chosenHouses(new int[]{1, 2, 3, 1}).equals(List.of(0, 2)), "reconstruct 1,2,3,1");

        int[] big = new int[100_000];
        Arrays.fill(big, Integer.MAX_VALUE);
        check(rob(big) == 50_000L * Integer.MAX_VALUE, "no int overflow with long accumulators");
        check(robTab(big) == rob(big), "tab on big input");

        Random rnd = new Random(198);
        for (int trial = 0; trial < 3000; trial++) {
            int n = rnd.nextInt(16);
            int[] v = new int[n];
            for (int i = 0; i < n; i++) v[i] = rnd.nextInt(20);
            long expect = bruteSubsets(v);
            check(robRecursive(v) == expect, "recursive vs brute");
            check(robMemo(v) == expect, "memo vs brute");
            check(robTab(v) == expect, "tab vs brute");
            check(rob(v) == expect, "o1 vs brute");
            List<Integer> houses = chosenHouses(v);
            long sum = 0;
            for (int k = 0; k < houses.size(); k++) {
                sum += v[houses.get(k)];
                if (k > 0) check(houses.get(k) - houses.get(k - 1) >= 2, "no adjacent houses");
            }
            check(sum == expect, "reconstruction achieves optimum");
        }
        System.out.println("Day08_HouseRobber: all tests passed");
    }
}
