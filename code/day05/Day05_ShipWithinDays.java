import java.util.Random;
import java.util.function.LongPredicate;

public class Day05_ShipWithinDays {

    // <snippet shipWithinDays>
    /**
     * LC 1011. Packages ship in the given order, a package is never split, and a day's total weight
     * may not exceed the capacity. Returns the minimum capacity that ships everything within `days`.
     */
    static int shipWithinDays(int[] weights, int days) {
        if (weights.length == 0) return 0;
        if (days <= 0) throw new IllegalArgumentException("days must be positive");
        long largest = 0;
        long total = 0;
        for (int w : weights) {
            largest = Math.max(largest, w);
            total += w;
        }
        // capacity < largest never works; capacity == total works in 1 day. feasible(c) is monotone.
        return (int) firstTrueLong(largest, total + 1, c -> daysNeeded(weights, c) <= days);
    }

    /** Greedy: fill each day as much as possible. Optimal for a fixed capacity (exchange argument). */
    private static int daysNeeded(int[] weights, long capacity) {
        int daysUsed = 1;
        long load = 0;
        for (int w : weights) {
            if (load + w > capacity) {  // w does not fit today: start a new day with it
                daysUsed++;
                load = 0;
            }
            load += w;
        }
        return daysUsed;
    }

    private static long firstTrueLong(long lo, long hi, LongPredicate pred) {
        while (lo < hi) {
            long mid = lo + (hi - lo) / 2;
            if (pred.test(mid)) hi = mid;
            else lo = mid + 1;
        }
        return lo;
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    static int brute(int[] w, int days) {
        if (w.length == 0) return 0;
        for (int cap = 1; ; cap++) {
            boolean fits = true;
            for (int x : w) if (x > cap) fits = false;
            if (fits && daysNeeded(w, cap) <= days) return cap;
        }
    }

    public static void main(String[] args) {
        check(shipWithinDays(new int[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10}, 5) == 15, "LC ex1");
        check(shipWithinDays(new int[] {3, 2, 2, 4, 1, 4}, 3) == 6, "LC ex2");
        check(shipWithinDays(new int[] {1, 2, 3, 1, 1}, 4) == 3, "LC ex3");
        check(shipWithinDays(new int[] {7}, 1) == 7, "single");
        check(shipWithinDays(new int[] {7, 1, 1}, 10) == 7, "more days than packages");
        check(shipWithinDays(new int[] {}, 3) == 0, "empty");
        check(shipWithinDays(new int[] {5, 5, 5}, 1) == 15, "one day");
        Random rnd = new Random(1011);
        for (int t = 0; t < 10_000; t++) {
            int n = 1 + rnd.nextInt(12);
            int[] w = new int[n];
            for (int i = 0; i < n; i++) w[i] = 1 + rnd.nextInt(20);
            int days = 1 + rnd.nextInt(n + 2);
            check(shipWithinDays(w, days) == brute(w, days), "random");
        }
        System.out.println("Day05_ShipWithinDays: all " + checks + " checks passed");
    }
}
