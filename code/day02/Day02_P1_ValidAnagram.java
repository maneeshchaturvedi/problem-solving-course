import java.util.*;

/** Exercise 1: Valid Anagram (LeetCode 242). */
public class Day02_P1_ValidAnagram {

    // @begin solution
    /** Assumes [a-z]*: one counting array, +1 for s, -1 for t, all zeros at the end. O(n) time, O(1) space. */
    static boolean isAnagram(String s, String t) {
        if (s.length() != t.length()) {
            return false;
        }
        int[] balance = new int[26];
        for (int i = 0; i < s.length(); i++) {
            balance[s.charAt(i) - 'a']++;
            balance[t.charAt(i) - 'a']--;
        }
        for (int b : balance) {
            if (b != 0) {
                return false;
            }
        }
        return true;
    }

    /** Unicode follow-up: count code points (not chars, which split surrogate pairs) in a HashMap. */
    static boolean isAnagramUnicode(String s, String t) {
        Map<Integer, Integer> balance = new HashMap<>();
        s.codePoints().forEach(cp -> balance.merge(cp, 1, Integer::sum));
        t.codePoints().forEach(cp -> balance.merge(cp, -1, Integer::sum));
        for (int b : balance.values()) {
            if (b != 0) {
                return false;
            }
        }
        return true;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static boolean brute(String s, String t) {
        int[] a = s.codePoints().sorted().toArray();
        int[] b = t.codePoints().sorted().toArray();
        return Arrays.equals(a, b);
    }

    public static void main(String[] args) {
        // Sample input/output of Exercise 1: every row asserted exactly.
        check(isAnagram("anagram", "nagaram"), "table row 1");
        check(!isAnagram("rat", "car"), "table row 2");
        check(!isAnagram("aab", "abb"), "table row 3");
        check(!isAnagram("a", "ab"), "table row 4");
        check(isAnagram("", ""), "table row 5");
        check(isAnagramUnicode("café😀", "😀éfac"), "table row 6");

        check(isAnagram("anagram", "nagaram"), "LC ex1");
        check(!isAnagram("rat", "car"), "LC ex2");
        check(isAnagram("", ""), "empty");
        check(!isAnagram("a", "ab"), "length differs");
        check(!isAnagram("aab", "abb"), "same letters, different counts");
        check(isAnagramUnicode("café😀", "😀éfac"), "unicode with emoji");
        check(!isAnagramUnicode("😀", "\uDE00\uD83D"), "swapped surrogates are not the same code point");
        Random rnd = new Random(10);
        for (int iter = 0; iter < 20000; iter++) {
            String s = randomWord(rnd), t = rnd.nextBoolean() ? shuffle(s, rnd) : randomWord(rnd);
            check(isAnagram(s, t) == brute(s, t), "random " + s + " " + t);
            check(isAnagramUnicode(s, t) == brute(s, t), "random unicode " + s + " " + t);
        }
        System.out.println("PASS Day02_P1_ValidAnagram (" + checks + " checks)");
    }

    static String randomWord(Random rnd) {
        StringBuilder sb = new StringBuilder();
        int n = rnd.nextInt(6);
        for (int i = 0; i < n; i++) sb.append((char) ('a' + rnd.nextInt(3)));
        return sb.toString();
    }

    static String shuffle(String s, Random rnd) {
        List<Character> cs = new ArrayList<>();
        for (char c : s.toCharArray()) cs.add(c);
        Collections.shuffle(cs, rnd);
        StringBuilder sb = new StringBuilder();
        for (char c : cs) sb.append(c);
        return sb.toString();
    }
}
