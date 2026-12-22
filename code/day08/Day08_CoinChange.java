import java.util.*;

/** LC 322 Coin Change (minimum coins, with reconstruction), greedy counterexample, LC 518 Coin Change II. */
public class Day08_CoinChange {

    // >>> coin-greedy
    /** Greedy: always take the largest coin that fits. Optimal for "canonical" systems only. */
    static int greedyCoins(int[] coins, int amount) {
        int[] c = coins.clone();
        Arrays.sort(c);
        int count = 0;
        for (int i = c.length - 1; i >= 0 && amount > 0; i--) {
            count += amount / c[i];
            amount %= c[i];
        }
        return amount == 0 ? count : -1;                 // -1 can be WRONG: greedy may miss a solution
    }
    // <<< coin-greedy

    // >>> coin-change
    /**
     * LC 322: fewest coins summing exactly to amount, or -1. Denominations positive.
     * dp[a] = min over coins c <= a of dp[a - c] + 1; dp[0] = 0.
     */
    static int minCoins(int[] coins, int amount) {
        if (coins == null || amount < 0) return -1;
        final int INF = amount + 1;                      // more than any real answer, and no overflow on +1
        int[] dp = new int[amount + 1];
        Arrays.fill(dp, INF);
        dp[0] = 0;
        for (int a = 1; a <= amount; a++) {
            for (int c : coins) {
                if (c <= a && dp[a - c] + 1 < dp[a]) dp[a] = dp[a - c] + 1;
            }
        }
        return dp[amount] >= INF ? -1 : dp[amount];
    }
    // <<< coin-change

    // >>> coin-change-reconstruct
    /** Same DP, remembering which coin achieved each dp[a]; returns the coins, or empty if impossible. */
    static Optional<List<Integer>> minCoinsBreakdown(int[] coins, int amount) {
        if (coins == null || amount < 0) return Optional.empty();
        final int INF = amount + 1;
        int[] dp = new int[amount + 1];
        int[] lastCoin = new int[amount + 1];
        Arrays.fill(dp, INF);
        dp[0] = 0;
        for (int a = 1; a <= amount; a++) {
            for (int c : coins) {
                if (c <= a && dp[a - c] + 1 < dp[a]) {
                    dp[a] = dp[a - c] + 1;
                    lastCoin[a] = c;
                }
            }
        }
        if (dp[amount] >= INF) return Optional.empty();
        List<Integer> used = new ArrayList<>();
        for (int a = amount; a > 0; a -= lastCoin[a]) used.add(lastCoin[a]);
        return Optional.of(used);
    }
    // <<< coin-change-reconstruct

    // >>> coin-change-ways
    /**
     * LC 518: number of COMBINATIONS (order ignored) of coins summing to amount.
     * Coins in the OUTER loop: each multiset is built in one canonical coin order.
     */
    static long countCombinations(int[] coins, int amount) {
        long[] ways = new long[amount + 1];
        ways[0] = 1;
        for (int c : coins) {
            for (int a = c; a <= amount; a++) ways[a] += ways[a - c];   // forward: coin c reusable
        }
        return ways[amount];
    }

    /** Swapping the loops counts ORDERED sequences (compositions) instead: 1+2 and 2+1 differ. */
    static long countSequences(int[] coins, int amount) {
        long[] ways = new long[amount + 1];
        ways[0] = 1;
        for (int a = 1; a <= amount; a++) {
            for (int c : coins) if (c <= a) ways[a] += ways[a - c];
        }
        return ways[amount];
    }
    // <<< coin-change-ways

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    /** Exhaustive recursion (exponential), no memo. */
    private static int bruteMin(int[] coins, int amount) {
        if (amount == 0) return 0;
        int best = Integer.MAX_VALUE;
        for (int c : coins) {
            if (c <= amount) {
                int sub = bruteMin(coins, amount - c);
                if (sub != -1) best = Math.min(best, sub + 1);
            }
        }
        return best == Integer.MAX_VALUE ? -1 : best;
    }

    private static long bruteCombinations(int[] coins, int idx, int amount) {
        if (amount == 0) return 1;
        if (idx == coins.length) return 0;
        long total = 0;
        for (int k = 0; k * coins[idx] <= amount; k++) total += bruteCombinations(coins, idx + 1, amount - k * coins[idx]);
        return total;
    }

    private static long bruteSequences(int[] coins, int amount) {
        if (amount == 0) return 1;
        long total = 0;
        for (int c : coins) if (c <= amount) total += bruteSequences(coins, amount - c);
        return total;
    }

    public static void main(String[] args) {
        int[] tricky = {1, 3, 4};
        check(greedyCoins(tricky, 6) == 3, "greedy picks 4+1+1");
        check(minCoins(tricky, 6) == 2, "optimal is 3+3");
        List<Integer> breakdown = minCoinsBreakdown(tricky, 6).orElseThrow();
        Collections.sort(breakdown);
        check(breakdown.equals(List.of(3, 3)), "breakdown 3+3");
        check(greedyCoins(new int[]{3, 5}, 9) == -1 && minCoins(new int[]{3, 5}, 9) == 3,
                "greedy reports impossible (5 then stuck at 4) but 3+3+3 works");
        check(greedyCoins(new int[]{1, 5, 10, 25}, 63) == minCoins(new int[]{1, 5, 10, 25}, 63), "US coins canonical");

        check(minCoins(new int[]{1, 2, 5}, 11) == 3, "LC 322 ex 1");
        List<Integer> elevenParts = minCoinsBreakdown(new int[]{1, 2, 5}, 11).orElseThrow();
        Collections.sort(elevenParts);
        check(elevenParts.equals(List.of(1, 5, 5)), "LC 322 ex 1 breakdown 5+5+1");
        check(greedyCoins(new int[]{1, 2, 5}, 11) == 3, "greedy agrees on {1,2,5}, 11");
        check(minCoins(new int[]{2}, 3) == -1, "LC 322 ex 2");
        check(minCoins(new int[]{1}, 0) == 0, "LC 322 ex 3");
        check(minCoins(new int[]{}, 0) == 0 && minCoins(new int[]{}, 5) == -1, "no coins");
        check(minCoins(new int[]{Integer.MAX_VALUE}, 10) == -1, "huge coin, no overflow");
        check(minCoins(new int[]{186, 419, 83, 408}, 6249) == 20, "LC 322 known case");
        check(minCoinsBreakdown(new int[]{2}, 3).isEmpty(), "breakdown impossible");
        check(minCoinsBreakdown(new int[]{7}, 0).orElseThrow().isEmpty(), "breakdown of 0");
        check(countCombinations(new int[]{1, 2, 5}, 5) == 4, "LC 518 ex 1");
        check(countCombinations(new int[]{2}, 3) == 0, "LC 518 ex 2");
        check(countCombinations(new int[]{10}, 10) == 1, "LC 518 ex 3");
        check(countSequences(new int[]{1, 2, 3}, 4) == 7, "LC 377 example");

        Random rnd = new Random(322);
        int greedyWrong = 0;
        for (int trial = 0; trial < 3000; trial++) {
            int n = 1 + rnd.nextInt(4);
            int[] coins = rnd.ints(1, 10).distinct().limit(n).toArray();
            int amount = rnd.nextInt(26);
            int expect = bruteMin(coins, amount);
            check(minCoins(coins, amount) == expect, "minCoins vs brute " + Arrays.toString(coins) + " " + amount);
            Optional<List<Integer>> parts = minCoinsBreakdown(coins, amount);
            check(parts.isPresent() == (expect != -1), "breakdown presence");
            if (parts.isPresent()) {
                int sum = 0;
                for (int c : parts.get()) sum += c;
                check(sum == amount && parts.get().size() == expect, "breakdown sums and is minimal");
            }
            int g = greedyCoins(coins, amount);
            if (g != expect) greedyWrong++;
            check(g == -1 || g >= expect, "greedy never beats DP");
            check(countCombinations(coins, amount) == bruteCombinations(coins, 0, amount), "LC 518 vs brute");
            check(countSequences(coins, amount) == bruteSequences(coins, amount), "sequences vs brute");
        }
        check(greedyWrong > 0, "random trials found greedy failures");
        System.out.println("  (note) greedy was wrong in " + greedyWrong + " of 3000 random trials");
        System.out.println("Day08_CoinChange: all tests passed");
    }
}
