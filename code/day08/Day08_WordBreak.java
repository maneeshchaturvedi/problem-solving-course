import java.util.*;

/** LC 139 Word Break: boolean answer plus one concrete segmentation. */
public class Day08_WordBreak {

    // >>> word-break
    /** ok[i] = s[0, i) can be split into dictionary words. ok[i] = OR over j of ok[j] && dict has s[j, i). */
    static boolean wordBreak(String s, Set<String> dict) {
        if (s == null || dict == null) return false;
        int n = s.length(), maxLen = longestWord(dict);
        boolean[] ok = new boolean[n + 1];
        ok[0] = true;                                    // the empty prefix is trivially segmented
        for (int i = 1; i <= n; i++) {
            for (int j = i - 1; j >= Math.max(0, i - maxLen) && !ok[i]; j--) {
                ok[i] = ok[j] && dict.contains(s.substring(j, i));
            }
        }
        return ok[n];
    }

    private static int longestWord(Set<String> dict) {
        int max = 0;
        for (String w : dict) max = Math.max(max, w.length());
        return max;
    }
    // <<< word-break

    // >>> word-break-segment
    /** One valid segmentation, or empty if none. start[i] = where the last word of s[0, i) begins. */
    static Optional<List<String>> segment(String s, Set<String> dict) {
        if (s == null || dict == null) return Optional.empty();
        int n = s.length(), maxLen = longestWord(dict);
        int[] start = new int[n + 1];
        Arrays.fill(start, -1);                          // -1 = prefix not segmentable
        start[0] = 0;                                    // sentinel: the empty prefix is reachable
        for (int i = 1; i <= n; i++) {
            for (int j = i - 1; j >= Math.max(0, i - maxLen); j--) {
                if (start[j] != -1 && dict.contains(s.substring(j, i))) {
                    start[i] = j;
                    break;                               // one witness is enough
                }
            }
        }
        if (start[n] == -1) return Optional.empty();
        Deque<String> words = new ArrayDeque<>();
        for (int i = n; i > 0; i = start[i]) words.addFirst(s.substring(start[i], i));
        return Optional.of(new ArrayList<>(words));
    }
    // <<< word-break-segment

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static boolean brute(String s, Set<String> dict) {
        if (s.isEmpty()) return true;
        for (int i = 1; i <= s.length(); i++) {
            if (dict.contains(s.substring(0, i)) && brute(s.substring(i), dict)) return true;
        }
        return false;
    }

    private static void validate(String s, Set<String> dict, List<String> words) {
        check(String.join("", words).equals(s), "segmentation concatenates to s");
        for (String w : words) check(dict.contains(w), "every piece is a dictionary word: " + w);
    }

    public static void main(String[] args) {
        Set<String> dict = Set.of("reset", "password", "pass", "word", "sword", "help", "me");
        check(wordBreak("resetpassword", dict), "resetpassword");
        List<String> seg = segment("resetpassword", dict).orElseThrow();
        validate("resetpassword", dict, seg);
        System.out.println("  (note) resetpassword -> " + seg);
        check(seg.equals(List.of("reset", "pass", "word")), "exact segmentation (shortest last word found first)");
        check(segment("leetcode", Set.of("leet", "code")).orElseThrow().equals(List.of("leet", "code")), "segment leetcode");
        check(segment("applepenapple", Set.of("apple", "pen")).orElseThrow().equals(List.of("apple", "pen", "apple")),
                "segment applepenapple");
        check(wordBreak("leetcode", Set.of("leet", "code")), "LC ex 1");
        check(wordBreak("applepenapple", Set.of("apple", "pen")), "LC ex 2 (reuse)");
        check(!wordBreak("catsandog", Set.of("cats", "dog", "sand", "and", "cat")), "LC ex 3");
        check(segment("catsandog", Set.of("cats", "dog", "sand", "and", "cat")).isEmpty(), "segment none");
        check(wordBreak("", Set.of("a")) && segment("", Set.of("a")).orElseThrow().isEmpty(), "empty string");
        check(!wordBreak("a", Set.of()), "empty dict");
        check(!wordBreak(null, dict) && segment("x", null).isEmpty(), "nulls");
        String worst = "a".repeat(200) + "b";
        Set<String> aDict = Set.of("a", "aa", "aaa", "aaaa", "aaaaa");
        check(!wordBreak(worst, aDict) && segment(worst, aDict).isEmpty(), "classic exponential-for-brute case");

        Random rnd = new Random(139);
        for (int trial = 0; trial < 3000; trial++) {
            Set<String> d = new HashSet<>();
            int words = rnd.nextInt(5);
            for (int w = 0; w < words; w++) {
                int len = 1 + rnd.nextInt(3);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < len; i++) sb.append((char) ('a' + rnd.nextInt(2)));
                d.add(sb.toString());
            }
            int len = rnd.nextInt(13);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < len; i++) sb.append((char) ('a' + rnd.nextInt(2)));
            String s = sb.toString();
            boolean expect = brute(s, d);
            check(wordBreak(s, d) == expect, "wordBreak vs brute: " + s + " " + d);
            Optional<List<String>> got = segment(s, d);
            check(got.isPresent() == expect, "segment presence vs brute");
            got.ifPresent(ws -> validate(s, d, ws));
        }
        System.out.println("Day08_WordBreak: all tests passed");
    }
}
