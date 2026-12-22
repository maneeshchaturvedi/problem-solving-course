import java.util.*;

/** LC 986 Interval List Intersections. */
public class Day03_IntervalIntersections {

    // @begin solution
    /**
     * Each list is sorted and internally disjoint; intervals are CLOSED [start, end] (LC semantics), so
     * [1,2] and [2,3] share the instant [2,2]. Two pointers; advance whichever interval ends first. O(m + n).
     */
    static int[][] intervalIntersection(int[][] a, int[][] b) {
        List<int[]> result = new ArrayList<>();
        int i = 0, j = 0;
        while (i < a.length && j < b.length) {
            int lo = Math.max(a[i][0], b[j][0]);
            int hi = Math.min(a[i][1], b[j][1]);
            if (lo <= hi) {
                result.add(new int[] {lo, hi});
            }
            // The interval that ends first cannot intersect anything further in the other list.
            if (a[i][1] < b[j][1]) {
                i++;
            } else {
                j++;
            }
        }
        return result.toArray(new int[0][]);
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static int[][] brute(int[][] a, int[][] b) {
        List<int[]> out = new ArrayList<>();
        for (int[] x : a)
            for (int[] y : b) {
                int lo = Math.max(x[0], y[0]), hi = Math.min(x[1], y[1]);
                if (lo <= hi) out.add(new int[] {lo, hi});
            }
        out.sort(Comparator.<int[]>comparingInt(p -> p[0]).thenComparingInt(p -> p[1]));
        return out.toArray(new int[0][]);
    }

    /** Random sorted, pairwise-disjoint closed intervals (gap >= 1 between consecutive ones). */
    static int[][] randomList(Random rnd) {
        int n = rnd.nextInt(6);
        int[][] out = new int[n][];
        int t = rnd.nextInt(3);
        for (int i = 0; i < n; i++) {
            int s = t, e = s + rnd.nextInt(4);
            out[i] = new int[] {s, e};
            t = e + 1 + rnd.nextInt(3);
        }
        return out;
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Problem 8 in the chapter: every row asserted exactly.
        check(Arrays.deepEquals(intervalIntersection(new int[][] {{0, 2}, {5, 10}, {13, 23}, {24, 25}},
                                                   new int[][] {{1, 5}, {8, 12}, {15, 24}, {25, 26}}),
                                new int[][] {{1, 2}, {5, 5}, {8, 10}, {15, 23}, {24, 24}, {25, 25}}), "table row 1");
        check(Arrays.deepEquals(intervalIntersection(new int[][] {{1, 10}}, new int[][] {{2, 3}, {5, 6}}),
                                new int[][] {{2, 3}, {5, 6}}), "table row 2");
        check(Arrays.deepEquals(intervalIntersection(new int[][] {{1, 2}}, new int[][] {{2, 3}}), new int[][] {{2, 2}}),
              "table row 3");
        check(intervalIntersection(new int[][] {{1, 2}}, new int[][] {{3, 4}}).length == 0, "table row 4");
        check(intervalIntersection(new int[][] {{1, 3}, {5, 9}}, new int[][] {}).length == 0, "table row 5");

        int[][] a = {{0, 2}, {5, 10}, {13, 23}, {24, 25}};
        int[][] b = {{1, 5}, {8, 12}, {15, 24}, {25, 26}};
        check(Arrays.deepEquals(intervalIntersection(a, b),
              new int[][] {{1, 2}, {5, 5}, {8, 10}, {15, 23}, {24, 24}, {25, 25}}), "LC ex1");
        check(intervalIntersection(new int[][] {{1, 3}, {5, 9}}, new int[][] {}).length == 0, "LC ex2 empty side");
        check(Arrays.deepEquals(intervalIntersection(new int[][] {{1, 10}}, new int[][] {{2, 3}, {5, 6}}),
                                new int[][] {{2, 3}, {5, 6}}), "one long interval");
        Random rnd = new Random(38);
        for (int iter = 0; iter < 20000; iter++) {
            int[][] x = randomList(rnd), y = randomList(rnd);
            check(Arrays.deepEquals(intervalIntersection(x, y), brute(x, y)),
                  "random " + Arrays.deepToString(x) + " " + Arrays.deepToString(y));
        }
        System.out.println("PASS Day03_IntervalIntersections (" + checks + " checks)");
    }
}
