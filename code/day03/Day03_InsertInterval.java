import java.util.*;

/** LC 57 Insert Interval: insert into a sorted, non-overlapping list and merge. */
public class Day03_InsertInterval {

    // @begin solution
    /**
     * intervals: sorted by start, non-overlapping (closed; touching counts as overlapping, as in LC 56/57).
     * Three phases: copy intervals entirely before, absorb overlapping ones, copy the rest. O(n).
     */
    static int[][] insert(int[][] intervals, int[] newInterval) {
        List<int[]> result = new ArrayList<>();
        int i = 0, n = intervals.length;
        int start = newInterval[0], end = newInterval[1];
        while (i < n && intervals[i][1] < start) {      // ends before the new interval begins
            result.add(intervals[i++]);
        }
        while (i < n && intervals[i][0] <= end) {       // overlaps (or touches) the growing new interval
            start = Math.min(start, intervals[i][0]);
            end = Math.max(end, intervals[i][1]);
            i++;
        }
        result.add(new int[] {start, end});
        while (i < n) {                                 // starts after the merged interval ends
            result.add(intervals[i++]);
        }
        return result.toArray(new int[0][]);
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Problem 7 in the chapter: every row asserted exactly.
        check(Arrays.deepEquals(insert(new int[][] {{1, 3}, {6, 9}}, new int[] {2, 5}),
                                new int[][] {{1, 5}, {6, 9}}), "table row 1");
        check(Arrays.deepEquals(insert(new int[][] {{1, 2}, {3, 5}, {6, 7}, {8, 10}, {12, 16}}, new int[] {4, 8}),
                                new int[][] {{1, 2}, {3, 10}, {12, 16}}), "table row 2");
        check(Arrays.deepEquals(insert(new int[][] {{1, 5}}, new int[] {5, 7}), new int[][] {{1, 7}}), "table row 3");
        check(Arrays.deepEquals(insert(new int[][] {{1, 5}}, new int[] {2, 3}), new int[][] {{1, 5}}), "table row 4");
        check(Arrays.deepEquals(insert(new int[][] {{1, 5}}, new int[] {6, 8}), new int[][] {{1, 5}, {6, 8}}), "table row 5");
        check(Arrays.deepEquals(insert(new int[][] {}, new int[] {5, 7}), new int[][] {{5, 7}}), "table row 6");

        check(Arrays.deepEquals(insert(new int[][] {{1, 3}, {6, 9}}, new int[] {2, 5}),
                                new int[][] {{1, 5}, {6, 9}}), "LC ex1");
        check(Arrays.deepEquals(insert(new int[][] {{1, 2}, {3, 5}, {6, 7}, {8, 10}, {12, 16}}, new int[] {4, 8}),
                                new int[][] {{1, 2}, {3, 10}, {12, 16}}), "LC ex2");
        check(Arrays.deepEquals(insert(new int[][] {}, new int[] {5, 7}), new int[][] {{5, 7}}), "empty");
        check(Arrays.deepEquals(insert(new int[][] {{1, 5}}, new int[] {6, 8}), new int[][] {{1, 5}, {6, 8}}), "after");
        check(Arrays.deepEquals(insert(new int[][] {{6, 8}}, new int[] {1, 5}), new int[][] {{1, 5}, {6, 8}}), "before");
        check(Arrays.deepEquals(insert(new int[][] {{1, 5}}, new int[] {5, 7}), new int[][] {{1, 7}}), "touching");
        check(Arrays.deepEquals(insert(new int[][] {{1, 5}}, new int[] {2, 3}), new int[][] {{1, 5}}), "contained");
        Random rnd = new Random(39);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(7);
            int[][] raw = new int[n][];
            for (int i = 0; i < n; i++) {
                int s = rnd.nextInt(25);
                raw[i] = new int[] {s, s + rnd.nextInt(4)};
            }
            int[][] slots = Day03_MergeIntervals.merge(raw);
            int s = rnd.nextInt(25);
            int[] ns = {s, s + rnd.nextInt(6)};
            int[][] withNew = Arrays.copyOf(slots, slots.length + 1);
            withNew[slots.length] = ns;
            check(Arrays.deepEquals(insert(slots, ns), Day03_MergeIntervals.merge(withNew)),
                  "random vs merge " + Arrays.deepToString(slots) + " + " + Arrays.toString(ns));
        }
        System.out.println("PASS Day03_InsertInterval (" + checks + " checks)");
    }
}
