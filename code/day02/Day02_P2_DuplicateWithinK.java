import java.util.*;

/** Exercise 2: Contains Duplicate II (LeetCode 219). */
public class Day02_P2_DuplicateWithinK {

    // @begin solution
    /** True if some value repeats at indices i != j with |i - j| <= k. O(n) time, O(n) space. */
    static boolean hasNearbyDuplicate(String[] items, int k) {
        Map<String, Integer> lastIndex = new HashMap<>();
        for (int i = 0; i < items.length; i++) {
            Integer prev = lastIndex.put(items[i], i);   // put returns the previous mapping (or null)
            if (prev != null && i - prev <= k) {
                return true;
            }
        }
        return false;
    }

    /** O(min(n, k)) space variant: a set holding only the last k items (a sliding window). */
    static boolean hasNearbyDuplicateWindow(String[] items, int k) {
        Set<String> window = new HashSet<>();
        for (int i = 0; i < items.length; i++) {
            if (!window.add(items[i])) {
                return true;
            }
            if (i - k >= 0) {
                window.remove(items[i - k]);    // keep only indices (i-k, i] for the next step
            }
        }
        return false;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static boolean brute(String[] a, int k) {
        for (int i = 0; i < a.length; i++)
            for (int j = i + 1; j < a.length && j - i <= k; j++)
                if (a[i].equals(a[j])) return true;
        return false;
    }

    public static void main(String[] args) {
        // Sample input/output of Exercise 2: every row asserted exactly.
        Object[][] rows = {
            {new String[] {"1", "2", "3", "1"}, 3, true},
            {new String[] {"1", "0", "1", "1"}, 1, true},
            {new String[] {"1", "2", "3", "1", "2", "3"}, 2, false},
            {new String[] {"hi", "yo", "hi"}, 1, false},
            {new String[] {"hi", "yo", "hi"}, 2, true},
            {new String[] {"a", "a"}, 0, false},
            {new String[] {}, 5, false},
        };
        for (int r = 0; r < rows.length; r++) {
            String[] msgs = (String[]) rows[r][0];
            int k = (Integer) rows[r][1];
            boolean expected = (Boolean) rows[r][2];
            check(hasNearbyDuplicate(msgs, k) == expected, "table row " + (r + 1) + " map");
            check(hasNearbyDuplicateWindow(msgs, k) == expected, "table row " + (r + 1) + " window");
        }

        check(hasNearbyDuplicate(new String[] {"1", "2", "3", "1"}, 3), "LC ex1");
        check(hasNearbyDuplicate(new String[] {"1", "0", "1", "1"}, 1), "LC ex2");
        check(!hasNearbyDuplicate(new String[] {"1", "2", "3", "1", "2", "3"}, 2), "LC ex3");
        check(!hasNearbyDuplicate(new String[] {}, 5) && !hasNearbyDuplicateWindow(new String[] {}, 5), "empty");
        check(!hasNearbyDuplicate(new String[] {"a", "a"}, 0) && !hasNearbyDuplicateWindow(new String[] {"a", "a"}, 0), "k=0");
        Random rnd = new Random(11);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(12);
            String[] a = new String[n];
            for (int i = 0; i < n; i++) a[i] = "m" + rnd.nextInt(5);
            int k = rnd.nextInt(6);
            boolean b = brute(a, k);
            check(hasNearbyDuplicate(a, k) == b, "random map " + Arrays.toString(a) + " k=" + k);
            check(hasNearbyDuplicateWindow(a, k) == b, "random window " + Arrays.toString(a) + " k=" + k);
        }
        System.out.println("PASS Day02_P2_DuplicateWithinK (" + checks + " checks)");
    }
}
