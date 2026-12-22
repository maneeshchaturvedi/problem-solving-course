import java.util.*;

/** LC 15 3Sum. */
public class Day03_ThreeSum {

    // @begin solution
    /** All unique value-triples summing to 0. Sort + fix one + opposite-end pointers. O(n^2) time, O(log n)..O(n) sort space. */
    static List<List<Integer>> threeSum(int[] nums) {
        List<List<Integer>> result = new ArrayList<>();
        int[] a = nums.clone();                     // do not mutate the caller's array
        Arrays.sort(a);
        for (int i = 0; i < a.length - 2; i++) {
            if (a[i] > 0) {
                break;                              // smallest of the three is positive: no more solutions
            }
            if (i > 0 && a[i] == a[i - 1]) {
                continue;                           // same first value would repeat the same triples
            }
            int lo = i + 1, hi = a.length - 1;
            while (lo < hi) {
                long sum = (long) a[i] + a[lo] + a[hi];
                if (sum < 0) {
                    lo++;
                } else if (sum > 0) {
                    hi--;
                } else {
                    result.add(List.of(a[i], a[lo], a[hi]));
                    lo++;
                    hi--;
                    while (lo < hi && a[lo] == a[lo - 1]) {
                        lo++;                       // skip duplicate second values
                    }
                    while (lo < hi && a[hi] == a[hi + 1]) {
                        hi--;                       // skip duplicate third values (symmetry; optional for correctness)
                    }
                }
            }
        }
        return result;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static Set<List<Integer>> brute(int[] a) {
        Set<List<Integer>> out = new HashSet<>();
        for (int i = 0; i < a.length; i++)
            for (int j = i + 1; j < a.length; j++)
                for (int k = j + 1; k < a.length; k++)
                    if ((long) a[i] + a[j] + a[k] == 0) {
                        int[] t = {a[i], a[j], a[k]};
                        Arrays.sort(t);
                        out.add(List.of(t[0], t[1], t[2]));
                    }
        return out;
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Problem 2 in the chapter: every row asserted exactly.
        check(threeSum(new int[] {-1, 0, 1, 2, -1, -4}).equals(List.of(List.of(-1, -1, 2), List.of(-1, 0, 1))),
              "table row 1 (exact order produced by the code)");
        check(threeSum(new int[] {0, 1, 1}).isEmpty(), "table row 2");
        check(threeSum(new int[] {0, 0, 0, 0}).equals(List.of(List.of(0, 0, 0))), "table row 3");
        check(threeSum(new int[] {1, -1}).isEmpty(), "table row 4");
        check(threeSum(new int[] {Integer.MIN_VALUE, Integer.MIN_VALUE, 0}).isEmpty(), "table row 5");

        check(new HashSet<>(threeSum(new int[] {-1, 0, 1, 2, -1, -4}))
              .equals(Set.of(List.of(-1, -1, 2), List.of(-1, 0, 1))), "LC ex1");
        check(threeSum(new int[] {0, 1, 1}).isEmpty(), "LC ex2");
        check(threeSum(new int[] {0, 0, 0}).equals(List.of(List.of(0, 0, 0))), "LC ex3");
        check(threeSum(new int[] {0, 0, 0, 0}).equals(List.of(List.of(0, 0, 0))), "no duplicate triples");
        check(threeSum(new int[] {}).isEmpty() && threeSum(new int[] {1, -1}).isEmpty(), "too short");
        check(threeSum(new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE, 2}).isEmpty(), "large positives: loop breaks early");
        check(threeSum(new int[] {Integer.MIN_VALUE, Integer.MIN_VALUE, 0}).isEmpty(), "int sum would wrap to exactly 0");
        int[] orig = {3, -3, 0};
        threeSum(orig);
        check(Arrays.equals(orig, new int[] {3, -3, 0}), "input not mutated");

        Random rnd = new Random(32);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(10);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(11) - 5;
            List<List<Integer>> got = threeSum(a);
            check(new HashSet<>(got).size() == got.size(), "unique " + Arrays.toString(a));
            check(new HashSet<>(got).equals(brute(a)), "random " + Arrays.toString(a));
        }
        System.out.println("PASS Day03_ThreeSum (" + checks + " checks)");
    }
}
