import java.util.*;

/** Practice P3: LC 91 Decode Ways ('A' = 1 ... 'Z' = 26). */
public class Day08_DecodeWays {

    // >>> decode-ways
    /** ways(i) = decodings of s[i..]. ways(i) = [s[i] != '0'] * ways(i+1) + [10 <= s[i..i+1] <= 26] * ways(i+2). */
    static long numDecodings(String s) {
        if (s == null || s.isEmpty()) return 0;          // LC: the empty message has no decoding
        int n = s.length();
        long next1 = 1, next2 = 0;                       // ways(n) = 1 (finished), ways(n + 1) unused -> 0
        for (int i = n - 1; i >= 0; i--) {
            long cur = 0;
            char c = s.charAt(i);
            if (c != '0') {                              // '0' can never start a letter
                cur = next1;
                if (i + 1 < n) {
                    int two = (c - '0') * 10 + (s.charAt(i + 1) - '0');
                    if (two <= 26) cur += next2;         // c != '0' already guarantees two >= 10
                }
            }
            next2 = next1;
            next1 = cur;
        }
        return next1;
    }
    // <<< decode-ways

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static long brute(String s, int i) {
        if (i == s.length()) return 1;
        if (s.charAt(i) == '0') return 0;
        long total = brute(s, i + 1);
        if (i + 1 < s.length() && Integer.parseInt(s.substring(i, i + 2)) <= 26) total += brute(s, i + 2);
        return total;
    }

    public static void main(String[] args) {
        check(numDecodings("12") == 2, "LC ex 1");
        check(numDecodings("226") == 3, "LC ex 2");
        check(numDecodings("06") == 0, "LC ex 3 leading zero");
        check(numDecodings("10") == 1 && numDecodings("20") == 1 && numDecodings("30") == 0, "zeros");
        check(numDecodings("100") == 0 && numDecodings("101") == 1 && numDecodings("27") == 1, "more zeros");
        check(numDecodings("") == 0 && numDecodings(null) == 0, "empty/null");
        check(numDecodings("1".repeat(60)) == 2504730781961L, "Fibonacci growth (F(61))");
        Random rnd = new Random(91);
        for (int trial = 0; trial < 5000; trial++) {
            int n = 1 + rnd.nextInt(16);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) sb.append((char) ('0' + (rnd.nextInt(4) == 0 ? rnd.nextInt(10) : rnd.nextInt(3))));
            String s = sb.toString();
            check(numDecodings(s) == brute(s, 0), "vs brute: " + s);
        }
        System.out.println("Day08_DecodeWays: all tests passed");
    }
}
