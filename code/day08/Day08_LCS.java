import java.util.*;

/** Practice P6: LC 1143 Longest Common Subsequence, with reconstruction of one LCS. */
public class Day08_LCS {

    // >>> lcs
    /** dp[i][j] = LCS length of a[0..i) and b[0..j). */
    static int[][] lcsTable(String a, String b) {
        int m = a.length(), n = b.length();
        int[][] dp = new int[m + 1][n + 1];              // row 0 / column 0: empty prefix -> 0
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                dp[i][j] = a.charAt(i - 1) == b.charAt(j - 1)
                        ? dp[i - 1][j - 1] + 1           // extend a common subsequence
                        : Math.max(dp[i - 1][j], dp[i][j - 1]);   // drop one side's last char
            }
        }
        return dp;
    }

    static int lcsLength(String a, String b) {
        return lcsTable(a, b)[a.length()][b.length()];
    }

    static String lcsString(String a, String b) {
        int[][] dp = lcsTable(a, b);
        StringBuilder sb = new StringBuilder();
        int i = a.length(), j = b.length();
        while (i > 0 && j > 0) {
            if (a.charAt(i - 1) == b.charAt(j - 1)) {
                sb.append(a.charAt(i - 1));
                i--;
                j--;
            } else if (dp[i - 1][j] >= dp[i][j - 1]) {
                i--;
            } else {
                j--;
            }
        }
        return sb.reverse().toString();
    }
    // <<< lcs

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static int brute(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) return 0;
        if (a.charAt(0) == b.charAt(0)) return 1 + brute(a.substring(1), b.substring(1));
        return Math.max(brute(a.substring(1), b), brute(a, b.substring(1)));
    }

    private static boolean isSubsequence(String s, String t) {
        int i = 0;
        for (int j = 0; j < t.length() && i < s.length(); j++) if (s.charAt(i) == t.charAt(j)) i++;
        return i == s.length();
    }

    public static void main(String[] args) {
        check(lcsLength("abcde", "ace") == 3 && lcsString("abcde", "ace").equals("ace"), "LC ex 1");
        check(lcsLength("abc", "abc") == 3, "LC ex 2");
        check(lcsString("abc", "abc").equals("abc"), "LC ex 2 string");
        check(Arrays.deepEquals(lcsTable("abcde", "ace"), new int[][]{
                {0, 0, 0, 0}, {0, 1, 1, 1}, {0, 1, 1, 1}, {0, 1, 2, 2}, {0, 1, 2, 2}, {0, 1, 2, 3}}), "abcde/ace table");
        check(lcsLength("abc", "def") == 0 && lcsString("abc", "def").isEmpty(), "LC ex 3");
        check(lcsLength("", "abc") == 0 && lcsString("", "").isEmpty(), "empty");
        Random rnd = new Random(1143);
        for (int trial = 0; trial < 3000; trial++) {
            StringBuilder x = new StringBuilder(), y = new StringBuilder();
            int m = rnd.nextInt(9), n = rnd.nextInt(9);
            for (int i = 0; i < m; i++) x.append((char) ('a' + rnd.nextInt(3)));
            for (int i = 0; i < n; i++) y.append((char) ('a' + rnd.nextInt(3)));
            String a = x.toString(), b = y.toString();
            int expect = brute(a, b);
            check(lcsLength(a, b) == expect, "length vs brute");
            String s = lcsString(a, b);
            check(s.length() == expect && isSubsequence(s, a) && isSubsequence(s, b), "reconstruction valid");
        }
        System.out.println("Day08_LCS: all tests passed");
    }
}
