import java.util.*;

/** LC 56 Merge Intervals. */
public class Day03_MergeIntervals {

    // @begin solution
    /**
     * Intervals are [start, end] with start <= end. Overlapping OR touching ones merge ([9,10] + [10,11] = [9,11]).
     * Sort by start, then extend the last merged interval or start a new one. O(n log n) time, O(n) output.
     */
    static int[][] merge(int[][] intervals) {
        if (intervals == null || intervals.length == 0) {
            return new int[0][];
        }
        int[][] sorted = intervals.clone();                          // shallow copy: do not reorder the caller's array
        Arrays.sort(sorted, Comparator.comparingInt(s -> s[0]));     // never (a, b) -> a[0] - b[0]: overflow
        List<int[]> merged = new ArrayList<>();
        int[] current = {sorted[0][0], sorted[0][1]};                // fresh array: never alias/mutate the input
        for (int i = 1; i < sorted.length; i++) {
            int[] next = sorted[i];
            if (next[0] <= current[1]) {                             // overlaps or touches the current block
                current[1] = Math.max(current[1], next[1]);          // max: next may be nested inside current
            } else {
                merged.add(current);
                current = new int[] {next[0], next[1]};
            }
        }
        merged.add(current);
        return merged.toArray(new int[0][]);
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    /** Fixed-point brute: merge any two overlapping intervals until none overlap; then sort. */
    static int[][] brute(int[][] in) {
        List<int[]> list = new ArrayList<>();
        for (int[] s : in) list.add(new int[] {s[0], s[1]});
        boolean changed = true;
        while (changed) {
            changed = false;
            search:
            for (int i = 0; i < list.size(); i++)
                for (int j = i + 1; j < list.size(); j++) {
                    int[] a = list.get(i), b = list.get(j);
                    if (a[0] <= b[1] && b[0] <= a[1]) {
                        a[0] = Math.min(a[0], b[0]);
                        a[1] = Math.max(a[1], b[1]);
                        list.remove(j);
                        changed = true;
                        break search;
                    }
                }
        }
        list.sort(Comparator.comparingInt(s -> s[0]));
        return list.toArray(new int[0][]);
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Problem 6 in the chapter: every row asserted exactly.
        check(Arrays.deepEquals(merge(new int[][] {{1, 3}, {2, 6}, {8, 10}, {15, 18}}),
                                new int[][] {{1, 6}, {8, 10}, {15, 18}}), "table row 1");
        check(Arrays.deepEquals(merge(new int[][] {{1, 4}, {4, 5}}), new int[][] {{1, 5}}), "table row 2");
        check(Arrays.deepEquals(merge(new int[][] {{1, 10}, {2, 3}, {4, 5}}), new int[][] {{1, 10}}), "table row 3");
        check(Arrays.deepEquals(merge(new int[][] {{5, 6}, {1, 2}}), new int[][] {{1, 2}, {5, 6}}), "table row 4");
        check(merge(new int[][] {}).length == 0, "table row 5");

        check(Arrays.deepEquals(merge(new int[][] {{1, 3}, {2, 6}, {8, 10}, {15, 18}}),
                                new int[][] {{1, 6}, {8, 10}, {15, 18}}), "LC ex1");
        check(Arrays.deepEquals(merge(new int[][] {{1, 4}, {4, 5}}), new int[][] {{1, 5}}), "LC ex2 touching");
        check(Arrays.deepEquals(merge(new int[][] {{1, 10}, {2, 3}, {4, 5}}), new int[][] {{1, 10}}), "nested");
        check(Arrays.deepEquals(merge(new int[][] {{5, 6}, {1, 2}}), new int[][] {{1, 2}, {5, 6}}), "unsorted input");
        check(merge(new int[][] {}).length == 0 && merge(null).length == 0, "empty/null");
        check(Arrays.deepEquals(merge(new int[][] {{3, 3}}), new int[][] {{3, 3}}), "single point");
        int[][] input = {{Integer.MAX_VALUE - 1, Integer.MAX_VALUE}, {Integer.MIN_VALUE, 0}};
        int[][] snapshot = {{Integer.MAX_VALUE - 1, Integer.MAX_VALUE}, {Integer.MIN_VALUE, 0}};
        check(Arrays.deepEquals(merge(input), new int[][] {{Integer.MIN_VALUE, 0}, {Integer.MAX_VALUE - 1, Integer.MAX_VALUE}}),
              "extremes");
        check(Arrays.deepEquals(input, snapshot), "input untouched");

        Random rnd = new Random(36);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(8);
            int[][] a = new int[n][];
            for (int i = 0; i < n; i++) {
                int s = rnd.nextInt(20);
                a[i] = new int[] {s, s + rnd.nextInt(5)};
            }
            check(Arrays.deepEquals(merge(a), brute(a)), "random " + Arrays.deepToString(a));
        }
        System.out.println("PASS Day03_MergeIntervals (" + checks + " checks)");
    }
}
