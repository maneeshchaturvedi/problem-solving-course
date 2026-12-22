import java.util.*;
import java.util.function.Function;

/** Day 2 techniques: counting arrays, frequency maps, grouping, prefix sums. */
public class Day02_Patterns {

    // @begin counts26
    /** Counts letters of a string known to match [a-z]*. O(n) time, O(1) space. */
    static int[] letterCounts(String s) {
        int[] counts = new int[26];
        for (int i = 0; i < s.length(); i++) {
            counts[s.charAt(i) - 'a']++;
        }
        return counts;
    }

    /** Counts characters of a string known to be 7-bit ASCII (chars 0..127). */
    static int[] asciiCounts(String s) {
        int[] counts = new int[128];
        for (int i = 0; i < s.length(); i++) {
            counts[s.charAt(i)]++;
        }
        return counts;
    }
    // @end

    // @begin freqmap
    /** Frequency map for arbitrary keys (words, ids, code points ...). */
    static <T> Map<T, Integer> frequencies(Iterable<T> items) {
        Map<T, Integer> freq = new HashMap<>();
        for (T item : items) {
            freq.merge(item, 1, Integer::sum);   // insert 1, or add 1 to the existing count
        }
        return freq;
    }
    // @end

    // @begin groupby
    /** Groups items by a derived key; each group keeps input order. */
    static <K, V> Map<K, List<V>> groupBy(List<V> items, Function<V, K> keyOf) {
        Map<K, List<V>> groups = new HashMap<>();
        for (V item : items) {
            groups.computeIfAbsent(keyOf.apply(item), k -> new ArrayList<>()).add(item);
        }
        return groups;
    }
    // @end

    // @begin prefix
    /** prefix[i] = a[0] + ... + a[i-1]; sum of a[l..r] (inclusive) = prefix[r + 1] - prefix[l]. */
    static long[] prefixSums(int[] a) {
        long[] prefix = new long[a.length + 1];
        for (int i = 0; i < a.length; i++) {
            prefix[i + 1] = prefix[i] + a[i];   // long: n * max|a[i]| may exceed int
        }
        return prefix;
    }

    static long rangeSum(long[] prefix, int l, int r) {
        return prefix[r + 1] - prefix[l];
    }
    // @end

    // @begin seenbefore
    /** "Have I seen the complement / the same state before?" -- the one-pass lookup skeleton. */
    static boolean hasPairWithDifference(int[] a, int diff) {
        Set<Long> seen = new HashSet<>();
        for (int x : a) {
            // x - y == diff or y - x == diff for some earlier y; long avoids overflow at the extremes
            if (seen.contains((long) x - diff) || seen.contains((long) x + diff)) {
                return true;
            }
            seen.add((long) x);
        }
        return false;
    }
    // @end

    // ---------------------------------------------------------------- tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        int[] c = letterCounts("banana");
        check(c[0] == 3 && c['b' - 'a'] == 1 && c['n' - 'a'] == 2, "letterCounts banana");
        check(Arrays.stream(letterCounts("")).sum() == 0, "letterCounts empty");
        int[] a = asciiCounts("A a!");
        check(a['A'] == 1 && a['a'] == 1 && a[' '] == 1 && a['!'] == 1, "asciiCounts");

        Map<String, Integer> f = frequencies(List.of("apple", "kiwi", "apple", "fig", "apple"));
        check(f.get("apple") == 3 && f.get("kiwi") == 1 && f.get("fig") == 1 && f.size() == 3, "frequencies");
        check(frequencies(List.<String>of()).isEmpty(), "frequencies empty");

        Map<Integer, List<String>> byLen = groupBy(List.of("a", "bb", "cc", "d", "eee"), String::length);
        check(byLen.get(1).equals(List.of("a", "d")) && byLen.get(2).equals(List.of("bb", "cc"))
              && byLen.get(3).equals(List.of("eee")), "groupBy");

        int[] v = {3, -1, 4, 1, 5};
        long[] p = prefixSums(v);
        check(p.length == 6 && p[0] == 0 && p[5] == 12, "prefix totals");
        check(rangeSum(p, 1, 3) == 4 && rangeSum(p, 0, 0) == 3 && rangeSum(p, 4, 4) == 5, "rangeSum");
        long[] big = prefixSums(new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE});
        check(big[2] == 2L * Integer.MAX_VALUE, "prefix overflow-safe");

        check(hasPairWithDifference(new int[] {1, 5, 9}, 4), "diff 4");
        check(!hasPairWithDifference(new int[] {1, 5, 9}, 3), "diff 3");
        check(hasPairWithDifference(new int[] {7, 7}, 0), "diff 0 duplicates");
        check(!hasPairWithDifference(new int[] {7}, 0), "diff 0 single");
        check(hasPairWithDifference(new int[] {Integer.MIN_VALUE, Integer.MAX_VALUE}, -1) == false, "extremes no false positive");

        Random rnd = new Random(2);
        for (int iter = 0; iter < 2000; iter++) {
            int n = rnd.nextInt(10);
            int[] arr = new int[n];
            for (int i = 0; i < n; i++) arr[i] = rnd.nextInt(21) - 10;
            int d = rnd.nextInt(8);
            boolean brute = false;
            for (int i = 0; i < n; i++)
                for (int j = i + 1; j < n; j++)
                    if (Math.abs(arr[i] - arr[j]) == d) brute = true;
            check(brute == hasPairWithDifference(arr, d), "random diff " + Arrays.toString(arr) + " d=" + d);
            long[] pre = prefixSums(arr);
            for (int l = 0; l < n; l++) {
                long s = 0;
                for (int r = l; r < n; r++) {
                    s += arr[r];
                    check(rangeSum(pre, l, r) == s, "random rangeSum");
                }
            }
        }
        System.out.println("PASS Day02_Patterns (" + checks + " checks)");
    }
}
