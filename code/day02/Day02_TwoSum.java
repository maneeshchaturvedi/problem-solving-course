import java.util.*;

/** Problem 1: Two Sum (LeetCode 1). */
public class Day02_TwoSum {

    // @begin brute
    /** O(n^2) baseline: try every pair. */
    static int[] twoSumBrute(int[] nums, int target) {
        for (int i = 0; i < nums.length; i++) {
            for (int j = i + 1; j < nums.length; j++) {
                if ((long) nums[i] + nums[j] == target) {
                    return new int[] {i, j};
                }
            }
        }
        return new int[0];
    }
    // @end

    // @begin solution
    /**
     * Returns {i, j} with i < j and nums[i] + nums[j] == target, or an empty array if no pair exists.
     * One pass: before recording nums[j], ask whether its complement has already been seen.
     */
    static int[] twoSum(int[] nums, int target) {
        if (nums == null) {
            return new int[0];
        }
        Map<Long, Integer> indexByValue = new HashMap<>();
        for (int j = 0; j < nums.length; j++) {
            long complement = (long) target - nums[j];   // long: no overflow at the int extremes
            Integer i = indexByValue.get(complement);
            if (i != null) {
                return new int[] {i, j};
            }
            indexByValue.put((long) nums[j], j);   // insert AFTER the lookup: never pair j with itself
        }
        return new int[0];
    }
    // @end

    // ---------------------------------------------------------------- tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static boolean validPair(int[] a, int target, int[] r) {
        return r.length == 2 && r[0] < r[1] && r[0] >= 0 && r[1] < a.length && (long) a[r[0]] + a[r[1]] == target;
    }

    public static void main(String[] args) {
        // Sample input/output of Problem 1: every row asserted exactly.
        check(Arrays.equals(twoSum(new int[] {2, 7, 11, 15}, 9), new int[] {0, 1}), "table row 1");
        check(Arrays.equals(twoSum(new int[] {3, 2, 4}, 6), new int[] {1, 2}), "table row 2");
        check(Arrays.equals(twoSum(new int[] {3, 3}, 6), new int[] {0, 1}), "table row 3");
        check(Arrays.equals(twoSum(new int[] {-3, 4, 3, 90}, 0), new int[] {0, 2}), "table row 4");
        check(twoSum(new int[] {5}, 10).length == 0, "table row 5");
        check(twoSum(new int[] {Integer.MAX_VALUE, 1}, Integer.MIN_VALUE).length == 0, "table row 6");

        check(Arrays.equals(twoSum(new int[] {2, 7, 11, 15}, 9), new int[] {0, 1}), "LC example 1");
        check(Arrays.equals(twoSum(new int[] {3, 2, 4}, 6), new int[] {1, 2}), "LC example 2 (no self pair)");
        check(Arrays.equals(twoSum(new int[] {3, 3}, 6), new int[] {0, 1}), "duplicates");
        check(twoSum(new int[] {}, 5).length == 0, "empty");
        check(twoSum(new int[] {5}, 10).length == 0, "single");
        check(twoSum(null, 1).length == 0, "null");
        check(twoSum(new int[] {1, 2, 3}, 100).length == 0, "no pair");
        check(Arrays.equals(twoSum(new int[] {-3, 4, 3, 90}, 0), new int[] {0, 2}), "negatives");
        int[] ext = {Integer.MIN_VALUE, 5, Integer.MAX_VALUE};
        check(Arrays.equals(twoSum(ext, -1), new int[] {0, 2}), "extremes");
        check(twoSum(new int[] {Integer.MAX_VALUE, 1}, Integer.MIN_VALUE).length == 0, "overflow would give false positive");

        Random rnd = new Random(1);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(12);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(41) - 20;
            int target = rnd.nextInt(61) - 30;
            int[] fast = twoSum(a, target);
            int[] slow = twoSumBrute(a, target);
            check((fast.length == 0) == (slow.length == 0), "existence agrees " + Arrays.toString(a) + " t=" + target);
            if (fast.length > 0) check(validPair(a, target, fast), "fast result valid");
        }
        System.out.println("PASS Day02_TwoSum (" + checks + " checks)");
    }
}
