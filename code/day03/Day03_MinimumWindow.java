import java.util.*;

/** LC 76 Minimum Window Substring, on characters and on a list of string tokens. */
public class Day03_MinimumWindow {

    // @begin chars
    /** Canonical LC 76 on characters (assumes chars < 128). Leftmost shortest window, or "" if none. O(|s| + |t|). */
    static String minWindow(String s, String t) {
        if (s == null || t == null || t.isEmpty() || s.length() < t.length()) {
            return "";
        }
        int[] need = new int[128];          // need[c] > 0: still missing; < 0: surplus inside the window
        for (int i = 0; i < t.length(); i++) {
            need[t.charAt(i)]++;
        }
        int missing = t.length();           // total characters (with multiplicity) not yet covered
        int bestStart = 0, bestLen = Integer.MAX_VALUE;
        int left = 0;
        for (int right = 0; right < s.length(); right++) {
            char in = s.charAt(right);
            if (need[in] > 0) {
                missing--;                  // this copy was actually needed
            }
            need[in]--;
            while (missing == 0) {          // valid: record, then shrink to look for a shorter valid window
                if (right - left + 1 < bestLen) {
                    bestLen = right - left + 1;
                    bestStart = left;
                }
                char out = s.charAt(left++);
                need[out]++;
                if (need[out] > 0) {
                    missing++;              // we just dropped a required copy: window becomes invalid
                }
            }
        }
        return bestLen == Integer.MAX_VALUE ? "" : s.substring(bestStart, bestStart + bestLen);
    }
    // @end

    // @begin tokens
    /**
     * Token form: shortest span of a token list containing every required token (with multiplicity).
     * Returns {start, end} inclusive, or {} if impossible. O(n + |required|) expected.
     */
    static int[] minWindowTokens(List<String> tokens, List<String> required) {
        if (tokens == null || required == null || required.isEmpty()) {
            return new int[0];
        }
        Map<String, Integer> need = new HashMap<>();
        for (String r : required) {
            need.merge(r, 1, Integer::sum);
        }
        int missing = required.size();
        int bestStart = -1, bestLen = Integer.MAX_VALUE;
        int left = 0;
        for (int right = 0; right < tokens.size(); right++) {
            Integer n = need.get(tokens.get(right));
            if (n != null) {                               // irrelevant tokens are never tracked
                if (n > 0) {
                    missing--;
                }
                need.put(tokens.get(right), n - 1);
            }
            while (missing == 0) {
                if (right - left + 1 < bestLen) {
                    bestLen = right - left + 1;
                    bestStart = left;
                }
                String out = tokens.get(left++);
                Integer m = need.get(out);
                if (m != null) {
                    need.put(out, m + 1);
                    if (m + 1 > 0) {
                        missing++;
                    }
                }
            }
        }
        return bestStart < 0 ? new int[0] : new int[] {bestStart, bestStart + bestLen - 1};
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static boolean covers(List<String> window, List<String> required) {
        Map<String, Integer> c = new HashMap<>();
        for (String w : window) c.merge(w, 1, Integer::sum);
        for (String r : required) {
            Integer v = c.get(r);
            if (v == null || v == 0) return false;
            c.put(r, v - 1);
        }
        return true;
    }

    static int[] bruteSpan(List<String> events, List<String> required) {
        if (required.isEmpty()) return new int[0];
        for (int len = 1; len <= events.size(); len++)
            for (int i = 0; i + len <= events.size(); i++)
                if (covers(events.subList(i, i + len), required)) return new int[] {i, i + len - 1};
        return new int[0];
    }

    static List<String> chars(String s) {
        List<String> out = new ArrayList<>();
        for (char c : s.toCharArray()) out.add(String.valueOf(c));
        return out;
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Problem 5 in the chapter: every row asserted exactly.
        check(minWindow("ADOBECODEBANC", "ABC").equals("BANC"), "table row 1");
        check(minWindow("bba", "ab").equals("ba"), "table row 2");
        check(minWindow("a", "a").equals("a"), "table row 3");
        check(minWindow("a", "aa").equals(""), "table row 4");
        check(minWindow("abc", "").equals(""), "table row 5");
        List<String> rowTokens = List.of("open", "note", "assign", "reply", "note", "close", "assign");
        check(Arrays.equals(minWindowTokens(rowTokens, List.of("close", "assign")), new int[] {5, 6}), "table row 6");
        check(Arrays.equals(minWindowTokens(rowTokens, List.of("note", "note")), new int[] {1, 4}), "table row 7");
        check(minWindowTokens(rowTokens, List.of("merge")).length == 0, "table row 8");

        check(minWindow("ADOBECODEBANC", "ABC").equals("BANC"), "LC ex1");
        check(minWindow("a", "a").equals("a"), "LC ex2");
        check(minWindow("a", "aa").equals(""), "LC ex3");
        check(minWindow("", "a").equals("") && minWindow("abc", "").equals(""), "empty inputs");
        check(minWindow("aa", "aa").equals("aa"), "multiplicity");
        check(minWindow("bba", "ab").equals("ba"), "shrink past surplus");
        List<String> ev = List.of("open", "note", "assign", "reply", "note", "close", "assign");
        check(Arrays.equals(minWindowTokens(ev, List.of("close", "assign")), new int[] {5, 6}), "tokens");
        check(Arrays.equals(minWindowTokens(ev, List.of("note", "note")), new int[] {1, 4}), "tokens multiplicity");
        check(minWindowTokens(ev, List.of("merge")).length == 0, "tokens impossible");

        Random rnd = new Random(34);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(12), m = 1 + rnd.nextInt(3);
            StringBuilder s = new StringBuilder(), t = new StringBuilder();
            for (int i = 0; i < n; i++) s.append((char) ('a' + rnd.nextInt(4)));
            for (int i = 0; i < m; i++) t.append((char) ('a' + rnd.nextInt(4)));
            int[] span = bruteSpan(chars(s.toString()), chars(t.toString()));
            String expected = span.length == 0 ? "" : s.substring(span[0], span[1] + 1);
            check(minWindow(s.toString(), t.toString()).equals(expected), "random chars " + s + " / " + t);
            check(Arrays.equals(minWindowTokens(chars(s.toString()), chars(t.toString())), span), "random tokens " + s + " / " + t);
        }
        System.out.println("PASS Day03_MinimumWindow (" + checks + " checks)");
    }
}
