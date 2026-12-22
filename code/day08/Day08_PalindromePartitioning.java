import java.util.*;

/** Practice P2: LC 131 Palindrome Partitioning (backtracking over cut points + O(n^2) palindrome table). */
public class Day08_PalindromePartitioning {

    // >>> palindrome-partitioning
    static List<List<String>> partition(String s) {
        List<List<String>> out = new ArrayList<>();
        if (s == null) return out;
        int n = s.length();
        boolean[][] pal = new boolean[n][n];             // pal[i][j]: s[i..j] is a palindrome
        for (int i = n - 1; i >= 0; i--) {               // i descending so pal[i + 1][j - 1] is ready
            for (int j = i; j < n; j++) {
                pal[i][j] = s.charAt(i) == s.charAt(j) && (j - i < 2 || pal[i + 1][j - 1]);
            }
        }
        cut(s, 0, pal, new ArrayList<>(), out);
        return out;
    }

    private static void cut(String s, int start, boolean[][] pal, List<String> path, List<List<String>> out) {
        if (start == s.length()) {
            out.add(new ArrayList<>(path));
            return;
        }
        for (int end = start; end < s.length(); end++) {
            if (!pal[start][end]) continue;              // prune: this piece is not a palindrome
            path.add(s.substring(start, end + 1));
            cut(s, end + 1, pal, path, out);
            path.remove(path.size() - 1);
        }
    }
    // <<< palindrome-partitioning

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static boolean isPal(String t) {
        return new StringBuilder(t).reverse().toString().equals(t);
    }

    /** Brute force: each of the n-1 gaps is cut or not (bitmask), keep all-palindrome splits. */
    private static Set<List<String>> brute(String s) {
        Set<List<String>> out = new HashSet<>();
        int n = s.length();
        if (n == 0) {
            out.add(List.of());
            return out;
        }
        for (int mask = 0; mask < (1 << (n - 1)); mask++) {
            List<String> pieces = new ArrayList<>();
            int start = 0;
            for (int gap = 0; gap < n - 1; gap++) {
                if ((mask & (1 << gap)) != 0) {
                    pieces.add(s.substring(start, gap + 1));
                    start = gap + 1;
                }
            }
            pieces.add(s.substring(start));
            if (pieces.stream().allMatch(Day08_PalindromePartitioning::isPal)) out.add(pieces);
        }
        return out;
    }

    public static void main(String[] args) {
        check(partition("aab").toString().equals("[[a, a, b], [aa, b]]"), "LC ex 1");
        check(partition("a").toString().equals("[[a]]"), "LC ex 2");
        check(partition("aba").toString().equals("[[a, b, a], [aba]]"), "aba");
        check(partition("").toString().equals("[[]]"), "empty string -> one empty partition");
        check(partition(null).isEmpty(), "null");
        check(partition("aaaa").size() == 8, "2^(n-1) for all-equal");
        check(partition("aaaa").toString().equals(
                "[[a, a, a, a], [a, a, aa], [a, aa, a], [a, aaa], [aa, a, a], [aa, aa], [aaa, a], [aaaa]]"), "aaaa exact");
        Random rnd = new Random(131);
        for (int trial = 0; trial < 1500; trial++) {
            int n = rnd.nextInt(11);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) sb.append((char) ('a' + rnd.nextInt(2)));
            String s = sb.toString();
            List<List<String>> got = partition(s);
            check(got.size() == new HashSet<>(got).size(), "no duplicates");
            check(new HashSet<>(got).equals(brute(s)), "vs brute: " + s);
        }
        System.out.println("Day08_PalindromePartitioning: all tests passed");
    }
}
