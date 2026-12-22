import java.util.Arrays;
import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.Random;

public class Day05_KClosest {

    // <snippet kClosest>
    /** k points nearest the origin (any order; ties broken arbitrarily). O(n log k) time, O(k) space. */
    static int[][] kClosest(int[][] points, int k) {
        if (k <= 0) return new int[0][];
        // Max-heap by distance: the root is the farthest of the current best k, i.e. the one to evict.
        PriorityQueue<int[]> farthestFirst = new PriorityQueue<>(
            Comparator.comparingLong((int[] p) -> squaredDistance(p)).reversed());
        for (int[] p : points) {
            farthestFirst.offer(p);
            if (farthestFirst.size() > k) farthestFirst.poll();
        }
        return farthestFirst.toArray(new int[0][]);
    }

    private static long squaredDistance(int[] p) {
        return (long) p[0] * p[0] + (long) p[1] * p[1];   // no sqrt needed; long avoids overflow
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    static long[] sortedDistances(int[][] pts) {
        long[] d = new long[pts.length];
        for (int i = 0; i < pts.length; i++) d[i] = squaredDistance(pts[i]);
        Arrays.sort(d);
        return d;
    }

    public static void main(String[] args) {
        int[][] r = kClosest(new int[][] {{1, 3}, {-2, 2}}, 1);
        check(r.length == 1 && r[0][0] == -2 && r[0][1] == 2, "LC ex1");
        r = kClosest(new int[][] {{3, 3}, {5, -1}, {-2, 4}}, 2);
        check(Arrays.equals(sortedDistances(r), new long[] {18, 20}), "LC ex2");
        check(kClosest(new int[][] {{1, 1}}, 0).length == 0, "k = 0");
        check(kClosest(new int[][] {{1, 1}}, 3).length == 1, "k > n");
        check(Arrays.equals(kClosest(new int[][] {{1, 1}}, 3)[0], new int[] {1, 1}), "k > n returns every point");
        r = kClosest(new int[][] {{46340, 46340}, {-46341, 46341}, {0, 0}}, 2);
        check(Arrays.equals(sortedDistances(r), new long[] {0, 2L * 46340 * 46340}), "overflow-prone coordinates");
        Random rnd = new Random(973);
        for (int t = 0; t < 10_000; t++) {
            int n = 1 + rnd.nextInt(30);
            int[][] pts = new int[n][];
            for (int i = 0; i < n; i++) pts[i] = new int[] {rnd.nextInt(11) - 5, rnd.nextInt(11) - 5};
            int k = 1 + rnd.nextInt(n);
            long[] all = sortedDistances(pts);
            long[] got = sortedDistances(kClosest(pts, k));
            check(Arrays.equals(got, Arrays.copyOf(all, k)), "random distances");
        }
        System.out.println("Day05_KClosest: all " + checks + " checks passed");
    }
}
