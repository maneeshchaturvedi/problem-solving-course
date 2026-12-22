import java.util.Random;
import java.util.function.LongPredicate;

public class Day05_Koko {

    // <snippet minEatingSpeed>
    /** LC 875: minimum integer speed k so that sum(ceil(pile / k)) <= hours. Requires hours >= piles.length. */
    static int minEatingSpeed(int[] piles, int hours) {
        if (piles.length == 0) return 1;
        if (hours < piles.length) throw new IllegalArgumentException("impossible: fewer hours than piles");
        int maxPile = 0;
        for (int p : piles) maxPile = Math.max(maxPile, p);
        // speed maxPile always works (one hour per pile); predicate "fits in hours" is monotone in speed.
        return (int) firstTrueLong(1, maxPile, speed -> hoursNeeded(piles, speed) <= hours);
    }

    private static long hoursNeeded(int[] piles, long speed) {
        long total = 0;                                // n * 1e9 overflows int
        for (int p : piles) total += (p + speed - 1) / speed;   // ceil without floating point; long math
        return total;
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

    static int brute(int[] piles, int h) {
        for (int k = 1; ; k++) if (hoursNeeded(piles, k) <= h) return k;
    }

    public static void main(String[] args) {
        check(minEatingSpeed(new int[] {3, 6, 7, 11}, 8) == 4, "LC ex1");
        check(minEatingSpeed(new int[] {30, 11, 23, 4, 20}, 5) == 30, "LC ex2");
        check(minEatingSpeed(new int[] {30, 11, 23, 4, 20}, 6) == 23, "LC ex3");
        check(minEatingSpeed(new int[] {1_000_000_000}, 2) == 500_000_000, "large pile");
        check(minEatingSpeed(new int[] {1_000_000_000, 1_000_000_000}, 3) == 1_000_000_000, "ceil near MAX");
        // p + speed - 1 exceeds int only for piles near Integer.MAX_VALUE (at 1e9 it peaks at 2e9 - 1, which fits).
        check(minEatingSpeed(new int[] {Integer.MAX_VALUE}, 2) == 1_073_741_824, "ceil numerator beyond int range");
        int[] many = new int[10_000];
        java.util.Arrays.fill(many, 1_000_000_000);
        check(minEatingSpeed(many, 1_000_000_000) == 10_000, "sum of hours exceeds int range");
        Random rnd = new Random(875);
        for (int t = 0; t < 10_000; t++) {
            int[] p = new int[1 + rnd.nextInt(8)];
            for (int i = 0; i < p.length; i++) p[i] = 1 + rnd.nextInt(40);
            int h = p.length + rnd.nextInt(30);
            check(minEatingSpeed(p, h) == brute(p, h), "random");
        }
        System.out.println("Day05_Koko: all " + checks + " checks passed");
    }
}
