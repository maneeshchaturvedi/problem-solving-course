import java.util.*;

/** LC 72 Edit Distance with edit-script reconstruction, rolling-row version, and a banded "within k" check. */
public class Day08_EditDistance {

    // >>> edit-distance
    /** dp[i][j] = edits to turn a[0..i) into b[0..j). Insert, delete, substitute each cost 1. */
    static int[][] editTable(String a, String b) {
        int m = a.length(), n = b.length();
        int[][] dp = new int[m + 1][n + 1];
        for (int i = 0; i <= m; i++) dp[i][0] = i;       // delete all i characters
        for (int j = 0; j <= n; j++) dp[0][j] = j;       // insert all j characters
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1];         // last chars match: free
                } else {
                    dp[i][j] = 1 + Math.min(dp[i - 1][j - 1],             // substitute
                                   Math.min(dp[i - 1][j],                 // delete a[i-1]
                                            dp[i][j - 1]));               // insert b[j-1]
                }
            }
        }
        return dp;
    }

    static int editDistance(String a, String b) {
        return editTable(a, b)[a.length()][b.length()];
    }
    // <<< edit-distance

    // >>> edit-script
    enum Kind { KEEP, SUBSTITUTE, INSERT, DELETE }

    record Edit(Kind kind, char from, char to) {
        @Override public String toString() {
            return switch (kind) {
                case KEEP -> "keep '" + from + "'";
                case SUBSTITUTE -> "sub '" + from + "'->'" + to + "'";
                case INSERT -> "ins '" + to + "'";
                case DELETE -> "del '" + from + "'";
            };
        }
    }

    /** Walk back from dp[m][n], at each cell choosing a move consistent with how the value was derived. */
    static List<Edit> editScript(String a, String b) {
        int[][] dp = editTable(a, b);
        List<Edit> script = new ArrayList<>();
        int i = a.length(), j = b.length();
        while (i > 0 || j > 0) {
            if (i > 0 && j > 0 && a.charAt(i - 1) == b.charAt(j - 1) && dp[i][j] == dp[i - 1][j - 1]) {
                script.add(new Edit(Kind.KEEP, a.charAt(i - 1), b.charAt(j - 1)));
                i--; j--;
            } else if (i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] + 1) {
                script.add(new Edit(Kind.SUBSTITUTE, a.charAt(i - 1), b.charAt(j - 1)));
                i--; j--;
            } else if (i > 0 && dp[i][j] == dp[i - 1][j] + 1) {
                script.add(new Edit(Kind.DELETE, a.charAt(i - 1), '\0'));
                i--;
            } else {                                     // must be dp[i][j] == dp[i][j - 1] + 1
                script.add(new Edit(Kind.INSERT, '\0', b.charAt(j - 1)));
                j--;
            }
        }
        Collections.reverse(script);                     // collected end-to-start
        return script;
    }
    // <<< edit-script

    // >>> edit-rolling
    /** O(min(m, n)) space: row i needs only row i - 1 plus the cell to its left. */
    static int editDistanceRolling(String a, String b) {
        if (a.length() < b.length()) { String t = a; a = b; b = t; }   // distance is symmetric; b is shorter
        int n = b.length();
        int[] prev = new int[n + 1], cur = new int[n + 1];
        for (int j = 0; j <= n; j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= n; j++) {
                cur[j] = a.charAt(i - 1) == b.charAt(j - 1)
                        ? prev[j - 1]
                        : 1 + Math.min(prev[j - 1], Math.min(prev[j], cur[j - 1]));
            }
            int[] t = prev; prev = cur; cur = t;          // swap rows, no allocation
        }
        return prev[n];
    }
    // <<< edit-rolling

    // >>> edit-within-k
    /**
     * Typo-tolerant match: is editDistance(a, b) <= k? Only cells with |i - j| <= k can hold a value
     * <= k, so fill that diagonal band: O(k * min(m, n)) time. Values are capped at k + 1.
     */
    static boolean withinDistance(String a, String b, int k) {
        if (k < 0) return false;
        int m = a.length(), n = b.length();
        if (Math.abs(m - n) > k) return false;           // length gap alone needs > k edits
        int cap = k + 1;
        int[] prev = new int[n + 1], cur = new int[n + 1];
        Arrays.fill(prev, cap);
        Arrays.fill(cur, cap);
        for (int j = 0; j <= Math.min(n, k); j++) prev[j] = j;
        for (int i = 1; i <= m; i++) {
            int lo = Math.max(1, i - k), hi = Math.min(n, i + k);
            cur[lo - 1] = (lo == 1) ? Math.min(i, cap) : cap;   // left neighbour of the band
            int rowMin = cur[lo - 1];
            for (int j = lo; j <= hi; j++) {
                int v = a.charAt(i - 1) == b.charAt(j - 1)
                        ? prev[j - 1]
                        : 1 + Math.min(prev[j - 1], Math.min(prev[j], cur[j - 1]));
                cur[j] = Math.min(v, cap);
                rowMin = Math.min(rowMin, cur[j]);
            }
            if (rowMin > k) return false;                // every path through this row already costs > k
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[n] <= k;
    }
    // <<< edit-within-k

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static int bruteEdit(String a, String b) {
        if (a.isEmpty()) return b.length();
        if (b.isEmpty()) return a.length();
        String ra = a.substring(1), rb = b.substring(1);
        if (a.charAt(0) == b.charAt(0)) return bruteEdit(ra, rb);
        return 1 + Math.min(bruteEdit(ra, rb), Math.min(bruteEdit(ra, b), bruteEdit(a, rb)));
    }

    private static String apply(String a, List<Edit> script) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        for (Edit e : script) {
            switch (e.kind()) {
                case KEEP -> { check(a.charAt(i) == e.from(), "keep matches source"); out.append(a.charAt(i++)); }
                case SUBSTITUTE -> { check(a.charAt(i) == e.from(), "sub matches source"); out.append(e.to()); i++; }
                case INSERT -> out.append(e.to());
                case DELETE -> { check(a.charAt(i) == e.from(), "del matches source"); i++; }
            }
        }
        check(i == a.length(), "script consumes all of source");
        return out.toString();
    }

    private static int cost(List<Edit> script) {
        int c = 0;
        for (Edit e : script) if (e.kind() != Kind.KEEP) c++;
        return c;
    }

    private static String randomWord(Random rnd, int maxLen, int alphabet) {
        int len = rnd.nextInt(maxLen + 1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) sb.append((char) ('a' + rnd.nextInt(alphabet)));
        return sb.toString();
    }

    public static void main(String[] args) {
        check(editDistance("horse", "ros") == 3, "LC 72 ex 1");
        check(editDistance("intention", "execution") == 5, "LC 72 ex 2");
        check(editDistance("", "") == 0 && editDistance("", "abc") == 3 && editDistance("abc", "") == 3, "empties");
        check(editDistance("maneesh", "manish") == 2, "name typo");
        check(editDistance("kitten", "sitting") == 3, "kitten/sitting");
        List<Edit> script = editScript("horse", "ros");
        check(apply("horse", script).equals("ros") && cost(script) == 3, "script horse->ros");
        System.out.println("  (note) horse -> ros: " + script);
        check(script.toString().equals("[sub 'h'->'r', keep 'o', del 'r', keep 's', del 'e']"), "exact script");
        check(Arrays.deepEquals(editTable("horse", "ros"), new int[][]{
                {0, 1, 2, 3}, {1, 1, 2, 3}, {2, 2, 1, 2}, {3, 2, 2, 2}, {4, 3, 3, 2}, {5, 4, 4, 3}}), "horse/ros table");
        check(withinDistance("jonathon", "jonathan", 1) && !withinDistance("jonathon", "jonothan", 1)
                && withinDistance("jonathon", "jonothan", 2), "banded examples");
        check(!withinDistance("abc", "abcdef", 2) && withinDistance("abc", "abcdef", 3), "length gap");
        check(withinDistance("", "", 0) && !withinDistance("a", "b", -1), "k edge cases");

        Random rnd = new Random(72);
        for (int trial = 0; trial < 3000; trial++) {
            String a = randomWord(rnd, 7, 3), b = randomWord(rnd, 7, 3);
            int expect = bruteEdit(a, b);
            check(editDistance(a, b) == expect, "table vs brute: " + a + "," + b);
            check(editDistanceRolling(a, b) == expect, "rolling vs brute");
            List<Edit> s = editScript(a, b);
            check(apply(a, s).equals(b) && cost(s) == expect, "script valid and optimal: " + a + "," + b);
            for (int k = 0; k <= 8; k++) {
                check(withinDistance(a, b, k) == (expect <= k), "banded vs brute k=" + k + " " + a + "," + b);
            }
        }
        for (int trial = 0; trial < 300; trial++) {
            String a = randomWord(rnd, 60, 4), b = randomWord(rnd, 60, 4);
            int d = editDistance(a, b);
            check(editDistanceRolling(a, b) == d, "rolling vs table long");
            for (int k : new int[]{0, 1, 3, 10, 30, 60}) check(withinDistance(a, b, k) == (d <= k), "banded long");
        }
        System.out.println("Day08_EditDistance: all tests passed");
    }
}
