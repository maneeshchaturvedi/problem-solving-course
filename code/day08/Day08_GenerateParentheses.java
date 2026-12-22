import java.util.*;

/** LC 22 Generate Parentheses. */
public class Day08_GenerateParentheses {

    // >>> generate-parentheses
    /** All balanced strings with n pairs, in lexicographic order ('(' < ')'). */
    static List<String> generateParenthesis(int n) {
        List<String> out = new ArrayList<>();
        if (n < 0) return out;
        build(n, 0, 0, new StringBuilder(2 * n), out);
        return out;
    }

    private static void build(int n, int open, int close, StringBuilder sb, List<String> out) {
        if (sb.length() == 2 * n) {
            out.add(sb.toString());                      // String is immutable: the copy is implicit
            return;
        }
        if (open < n) {                                  // may open while pairs remain
            sb.append('(');
            build(n, open + 1, close, sb, out);
            sb.deleteCharAt(sb.length() - 1);
        }
        if (close < open) {                              // may close only an unmatched open
            sb.append(')');
            build(n, open, close + 1, sb, out);
            sb.deleteCharAt(sb.length() - 1);
        }
    }
    // <<< generate-parentheses

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static boolean balanced(String s) {
        int depth = 0;
        for (char ch : s.toCharArray()) {
            depth += ch == '(' ? 1 : -1;
            if (depth < 0) return false;
        }
        return depth == 0;
    }

    /** Brute force: all 2^(2n) strings, filtered; generated in lexicographic order. */
    private static List<String> brute(int n) {
        List<String> out = new ArrayList<>();
        int len = 2 * n;
        for (int mask = 0; mask < (1 << len); mask++) {
            StringBuilder sb = new StringBuilder();
            for (int i = len - 1; i >= 0; i--) sb.append((mask & (1 << i)) == 0 ? '(' : ')');
            if (balanced(sb.toString())) out.add(sb.toString());
        }
        return out;
    }

    public static void main(String[] args) {
        check(generateParenthesis(3).toString().equals("[((())), (()()), (())(), ()(()), ()()()]"), "n=3");
        check(generateParenthesis(1).toString().equals("[()]"), "n=1");
        check(generateParenthesis(2).toString().equals("[(()), ()()]"), "n=2");
        check(generateParenthesis(0).toString().equals("[]") && generateParenthesis(0).size() == 1
                && generateParenthesis(0).get(0).isEmpty(), "n=0 -> one empty string");
        check(generateParenthesis(-2).isEmpty(), "negative n");
        long[] catalan = {1, 1, 2, 5, 14, 42, 132, 429, 1430, 4862, 16796, 58786};
        for (int n = 0; n < catalan.length; n++) {
            check(generateParenthesis(n).size() == catalan[n], "Catalan(" + n + ")");
        }
        for (int n = 0; n <= 8; n++) {
            check(generateParenthesis(n).equals(brute(n)), "vs brute force, n=" + n);
        }
        System.out.println("Day08_GenerateParentheses: all tests passed");
    }
}
