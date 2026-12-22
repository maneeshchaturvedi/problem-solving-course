import java.util.*;

/** Exercise 3: Isomorphic Strings (LeetCode 205). */
public class Day02_P3_Isomorphic {

    // @begin solution
    /**
     * s and t are isomorphic iff at every position the two characters were last seen at the same position
     * (a bijection check in one pass). Assumes chars < 256; use two HashMaps for arbitrary chars.
     */
    static boolean isIsomorphic(String s, String t) {
        if (s.length() != t.length()) {
            return false;
        }
        int[] lastSeenS = new int[256];   // 0 = never seen; otherwise (index + 1) of the last occurrence
        int[] lastSeenT = new int[256];
        for (int i = 0; i < s.length(); i++) {
            char a = s.charAt(i), b = t.charAt(i);
            if (lastSeenS[a] != lastSeenT[b]) {
                return false;
            }
            lastSeenS[a] = i + 1;
            lastSeenT[b] = i + 1;
        }
        return true;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    /** Definition: s[i]==s[j] iff t[i]==t[j] for all i, j. */
    static boolean brute(String s, String t) {
        if (s.length() != t.length()) return false;
        for (int i = 0; i < s.length(); i++)
            for (int j = 0; j < s.length(); j++)
                if ((s.charAt(i) == s.charAt(j)) != (t.charAt(i) == t.charAt(j))) return false;
        return true;
    }

    public static void main(String[] args) {
        // Sample input/output of Exercise 3: every row asserted exactly.
        check(isIsomorphic("egg", "add"), "table row 1");
        check(!isIsomorphic("foo", "bar"), "table row 2");
        check(isIsomorphic("paper", "title"), "table row 3");
        check(!isIsomorphic("badc", "baba"), "table row 4");
        check(isIsomorphic("", ""), "table row 5");
        check(!isIsomorphic("ab", "a"), "table row 6");

        check(isIsomorphic("egg", "add"), "LC ex1");
        check(!isIsomorphic("foo", "bar"), "LC ex2");
        check(isIsomorphic("paper", "title"), "LC ex3");
        check(!isIsomorphic("badc", "baba"), "not injective in reverse direction");
        check(isIsomorphic("", ""), "empty");
        check(!isIsomorphic("ab", "a"), "length");
        Random rnd = new Random(12);
        for (int iter = 0; iter < 30000; iter++) {
            int n = rnd.nextInt(7);
            StringBuilder a = new StringBuilder(), b = new StringBuilder();
            for (int i = 0; i < n; i++) {
                a.append((char) ('a' + rnd.nextInt(3)));
                b.append((char) ('x' + rnd.nextInt(3)));
            }
            check(isIsomorphic(a.toString(), b.toString()) == brute(a.toString(), b.toString()), "random " + a + " " + b);
        }
        System.out.println("PASS Day02_P3_Isomorphic (" + checks + " checks)");
    }
}
