import java.util.*;

/** LC 340 Longest Substring with At Most K Distinct Characters, plus the same window on an int array. */
public class Day03_AtMostKDistinct {

    // @begin solution
    /** Longest contiguous subarray with at most k distinct values. O(n) expected. */
    static int longestSubarrayAtMostK(int[] nums, int k) {
        if (nums == null || k <= 0) {
            return 0;
        }
        Map<Integer, Integer> countInWindow = new HashMap<>();
        int best = 0;
        int left = 0;
        for (int right = 0; right < nums.length; right++) {
            countInWindow.merge(nums[right], 1, Integer::sum);          // expand
            while (countInWindow.size() > k) {                                  // shrink while invalid
                int out = nums[left++];
                if (countInWindow.merge(out, -1, Integer::sum) == 0) {
                    countInWindow.remove(out);          // size() must mean "distinct in window": drop zero counts
                }
            }
            best = Math.max(best, right - left + 1);                            // record
        }
        return best;
    }

    /** LC 340 exactly as posed, on a String. */
    static int lengthOfLongestSubstringKDistinct(String s, int k) {
        if (s == null || k <= 0) {
            return 0;
        }
        Map<Character, Integer> countInWindow = new HashMap<>();
        int best = 0;
        int left = 0;
        for (int right = 0; right < s.length(); right++) {
            countInWindow.merge(s.charAt(right), 1, Integer::sum);
            while (countInWindow.size() > k) {
                char out = s.charAt(left++);
                if (countInWindow.merge(out, -1, Integer::sum) == 0) {
                    countInWindow.remove(out);
                }
            }
            best = Math.max(best, right - left + 1);
        }
        return best;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static int brute(int[] a, int k) {
        int best = 0;
        for (int i = 0; i < a.length; i++) {
            Set<Integer> d = new HashSet<>();
            for (int j = i; j < a.length; j++) {
                d.add(a[j]);
                if (d.size() <= k) best = Math.max(best, j - i + 1);
            }
        }
        return best;
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Problem 4 in the chapter: every row asserted exactly.
        check(lengthOfLongestSubstringKDistinct("eceba", 2) == 3, "table row 1");
        check(lengthOfLongestSubstringKDistinct("aa", 1) == 2, "table row 2");
        check(longestSubarrayAtMostK(new int[] {7, 7, 9, 7, 3, 3, 3, 9}, 2) == 4, "table row 3");
        check(longestSubarrayAtMostK(new int[] {1, 2, 3}, 5) == 3, "table row 4");
        check(lengthOfLongestSubstringKDistinct("abc", 0) == 0, "table row 5");
        check(lengthOfLongestSubstringKDistinct("", 3) == 0, "table row 6");

        check(lengthOfLongestSubstringKDistinct("eceba", 2) == 3, "LC ex1");
        check(lengthOfLongestSubstringKDistinct("aa", 1) == 2, "LC ex2");
        check(lengthOfLongestSubstringKDistinct("abc", 0) == 0, "k=0");
        check(lengthOfLongestSubstringKDistinct("", 3) == 0, "empty");
        check(longestSubarrayAtMostK(new int[] {7, 7, 9, 7, 3, 3, 3, 9}, 2) == 4, "int array example");
        check(longestSubarrayAtMostK(new int[] {1, 2, 3}, 5) == 3, "k > distinct");
        Random rnd = new Random(35);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(14);
            int[] a = new int[n];
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) {
                a[i] = rnd.nextInt(5);
                sb.append((char) ('a' + a[i]));
            }
            int k = rnd.nextInt(5);
            int b = brute(a, k);
            check(longestSubarrayAtMostK(a, k) == b, "random ints " + Arrays.toString(a) + " k=" + k);
            check(lengthOfLongestSubstringKDistinct(sb.toString(), k) == b, "random string " + sb + " k=" + k);
        }
        System.out.println("PASS Day03_AtMostKDistinct (" + checks + " checks)");
    }
}
