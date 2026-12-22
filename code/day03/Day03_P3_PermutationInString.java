import java.util.*;

/** LC 567 Permutation in String: does some window of s2 have exactly s1's letter counts? */
public class Day03_P3_PermutationInString {

    // @begin solution
    /** Fixed window of length |s1| over s2; track how many of the 26 letters have equal counts. O(|s1| + |s2|). */
    static boolean containsPermutation(String s1, String s2) {
        int k = s1.length();
        if (k > s2.length()) {
            return false;
        }
        int[] target = new int[26], window = new int[26];
        for (int i = 0; i < k; i++) {
            target[s1.charAt(i) - 'a']++;
            window[s2.charAt(i) - 'a']++;
        }
        int matches = 0;                               // letters c with window[c] == target[c]
        for (int c = 0; c < 26; c++) {
            if (window[c] == target[c]) {
                matches++;
            }
        }
        for (int right = k; right < s2.length(); right++) {
            if (matches == 26) {
                return true;
            }
            int in = s2.charAt(right) - 'a', out = s2.charAt(right - k) - 'a';
            // Adding one copy of 'in': it may become equal, or stop being equal.
            if (window[in] == target[in]) matches--;
            window[in]++;
            if (window[in] == target[in]) matches++;
            // Removing one copy of 'out': same reasoning.
            if (window[out] == target[out]) matches--;
            window[out]--;
            if (window[out] == target[out]) matches++;
        }
        return matches == 26;                          // the final window
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static boolean brute(String s1, String s2) {
        char[] t = s1.toCharArray();
        Arrays.sort(t);
        for (int i = 0; i + s1.length() <= s2.length(); i++) {
            char[] w = s2.substring(i, i + s1.length()).toCharArray();
            Arrays.sort(w);
            if (Arrays.equals(t, w)) return true;
        }
        return false;
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Exercise 3 in the chapter: every row asserted exactly.
        check(containsPermutation("ab", "eidbaooo"), "table row 1");
        check(!containsPermutation("ab", "eidboaoo"), "table row 2");
        check(containsPermutation("adc", "dcda"), "table row 3");
        check(containsPermutation("abc", "cba"), "table row 4");
        check(!containsPermutation("abcd", "abc"), "table row 5");
        check(containsPermutation("", "abc"), "table row 6");

        check(containsPermutation("ab", "eidbaooo"), "LC ex1");
        check(!containsPermutation("ab", "eidboaoo"), "LC ex2");
        check(containsPermutation("abc", "cba"), "whole string");
        check(!containsPermutation("abcd", "abc"), "longer pattern");
        check(containsPermutation("", "abc"), "empty pattern matches the empty window");
        Random rnd = new Random(43);
        for (int iter = 0; iter < 30000; iter++) {
            StringBuilder a = new StringBuilder(), b = new StringBuilder();
            int m = rnd.nextInt(4), n = rnd.nextInt(10);
            for (int i = 0; i < m; i++) a.append((char) ('a' + rnd.nextInt(3)));
            for (int i = 0; i < n; i++) b.append((char) ('a' + rnd.nextInt(3)));
            check(containsPermutation(a.toString(), b.toString()) == brute(a.toString(), b.toString()), "random " + a + " " + b);
        }
        System.out.println("PASS Day03_P3_PermutationInString (" + checks + " checks)");
    }
}
