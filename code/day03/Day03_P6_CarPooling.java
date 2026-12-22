import java.util.*;

/** LC 1094 Car Pooling: does the load ever exceed the capacity? */
public class Day03_P6_CarPooling {

    // @begin solution
    /**
     * trips[i] = {load, from, to}: the load is held on [from, to) (released at 'to' before new pickups there).
     * Bounded coordinates (LC: 0 <= from < to <= 1000): difference array + prefix sum. O(n + maxCoord).
     */
    static boolean carPooling(int[][] trips, int capacity) {
        int maxCoord = 0;
        for (int[] t : trips) {
            maxCoord = Math.max(maxCoord, t[2]);
        }
        int[] delta = new int[maxCoord + 1];
        for (int[] t : trips) {
            delta[t[1]] += t[0];
            delta[t[2]] -= t[0];
        }
        int load = 0;
        for (int d : delta) {
            load += d;
            if (load > capacity) {
                return false;
            }
        }
        return true;
    }

    /** Unbounded / sparse coordinates: the same sweep over a TreeMap of deltas. O(n log n). */
    static boolean carPoolingSparse(int[][] trips, int capacity) {
        TreeMap<Integer, Integer> delta = new TreeMap<>();
        for (int[] t : trips) {
            delta.merge(t[1], t[0], Integer::sum);
            delta.merge(t[2], -t[0], Integer::sum);   // same key: drop-off and pickup net out, i.e. drop-off first
        }
        int load = 0;
        for (int d : delta.values()) {
            load += d;
            if (load > capacity) {
                return false;
            }
        }
        return true;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static boolean brute(int[][] trips, int capacity) {
        for (int x = 0; x <= 1000; x++) {
            int load = 0;
            for (int[] t : trips) if (t[1] <= x && x < t[2]) load += t[0];
            if (load > capacity) return false;
        }
        return true;
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Exercise 6 in the chapter: every row asserted exactly.
        int[][] lc = {{2, 1, 5}, {3, 3, 7}};
        check(!carPooling(lc, 4) && !carPoolingSparse(lc, 4), "table row 1");
        check(carPooling(lc, 5) && carPoolingSparse(lc, 5), "table row 2");
        int[][] sameStop = {{3, 2, 5}, {3, 5, 8}};
        check(carPooling(sameStop, 3) && carPoolingSparse(sameStop, 3), "table row 3");
        check(carPooling(new int[][] {}, 0) && carPoolingSparse(new int[][] {}, 0), "table row 4");
        check(carPoolingSparse(new int[][] {{1, -1_000_000_000, 1_000_000_000}}, 1), "table row 5");

        check(!carPooling(new int[][] {{2, 1, 5}, {3, 3, 7}}, 4), "LC ex1");
        check(carPooling(new int[][] {{2, 1, 5}, {3, 3, 7}}, 5), "LC ex2");
        check(carPooling(new int[][] {{3, 2, 5}, {3, 5, 8}}, 3), "drop-off before pickup at same point");
        check(carPooling(new int[][] {}, 0) && carPoolingSparse(new int[][] {}, 0), "empty");
        check(!carPoolingSparse(new int[][] {{2, 1, 5}, {3, 3, 7}}, 4), "sparse LC ex1");
        check(carPoolingSparse(new int[][] {{1, -1_000_000_000, 1_000_000_000}}, 1), "sparse huge coordinates");
        Random rnd = new Random(46);
        for (int iter = 0; iter < 5000; iter++) {
            int n = rnd.nextInt(7);
            int[][] trips = new int[n][];
            for (int i = 0; i < n; i++) {
                int from = rnd.nextInt(20);
                trips[i] = new int[] {1 + rnd.nextInt(5), from, from + 1 + rnd.nextInt(8)};
            }
            int cap = rnd.nextInt(15);
            boolean b = brute(trips, cap);
            check(carPooling(trips, cap) == b, "random dense " + Arrays.deepToString(trips) + " cap=" + cap);
            check(carPoolingSparse(trips, cap) == b, "random sparse");
        }
        System.out.println("PASS Day03_P6_CarPooling (" + checks + " checks)");
    }
}
