import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.Random;

public class Day05_ReorganizeString {

    // <snippet reorganizeHeap>
    /** LC 767, heap greedy: always place the most frequent letter that differs from the previous one. */
    static String reorganizeString(String s) {
        int[] counts = new int[26];
        for (int i = 0; i < s.length(); i++) counts[s.charAt(i) - 'a']++;
        PriorityQueue<int[]> byRemaining = new PriorityQueue<>(   // {letter, remaining}; most remaining first
            Comparator.comparingInt((int[] e) -> e[1]).reversed());
        for (int c = 0; c < 26; c++) {
            if (counts[c] > (s.length() + 1) / 2) return "";      // pigeonhole: impossible
            if (counts[c] > 0) byRemaining.offer(new int[] {c, counts[c]});
        }
        StringBuilder out = new StringBuilder(s.length());
        while (byRemaining.size() >= 2) {
            int[] first = byRemaining.poll();                     // take the top two: they differ, and placing
            int[] second = byRemaining.poll();                    // both keeps the largest count in check
            out.append((char) ('a' + first[0])).append((char) ('a' + second[0]));
            if (--first[1] > 0) byRemaining.offer(first);
            if (--second[1] > 0) byRemaining.offer(second);
        }
        if (!byRemaining.isEmpty()) out.append((char) ('a' + byRemaining.poll()[0]));  // count is exactly 1 here
        return out.toString();
    }
    // </snippet>

    // <snippet reorganizeEvenOdd>
    /** O(n) alternative: most frequent letter on even slots 0,2,4,..., then everything else continues, wrapping to odd. */
    static String reorganizeEvenOdd(String s) {
        int n = s.length();
        int[] counts = new int[26];
        for (int i = 0; i < n; i++) counts[s.charAt(i) - 'a']++;
        int most = 0;
        for (int c = 1; c < 26; c++) if (counts[c] > counts[most]) most = c;
        if (counts[most] > (n + 1) / 2) return "";
        char[] out = new char[n];
        int slot = 0;
        while (counts[most] > 0) {                                 // at most (n+1)/2 of them: evens suffice
            out[slot] = (char) ('a' + most);
            slot += 2;
            counts[most]--;
        }
        for (int c = 0; c < 26; c++) {
            while (counts[c] > 0) {
                if (slot >= n) slot = 1;                           // evens exhausted: switch to odd slots
                out[slot] = (char) ('a' + c);
                slot += 2;
                counts[c]--;
            }
        }
        return new String(out);
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    static boolean valid(String in, String out) {
        int[] a = new int[26];
        int max = 0;
        for (char c : in.toCharArray()) max = Math.max(max, ++a[c - 'a']);
        boolean possible = max <= (in.length() + 1) / 2;
        if (!possible) return out.isEmpty();
        if (out.length() != in.length()) return false;
        int[] b = new int[26];
        for (int i = 0; i < out.length(); i++) {
            b[out.charAt(i) - 'a']++;
            if (i > 0 && out.charAt(i) == out.charAt(i - 1)) return false;
        }
        return java.util.Arrays.equals(a, b);
    }

    public static void main(String[] args) {
        check(valid("aab", reorganizeString("aab")) && reorganizeString("aab").equals("aba"), "LC ex1");
        check(reorganizeString("aaab").equals("") && reorganizeEvenOdd("aaab").equals(""), "LC ex2 impossible");
        check(reorganizeString("").equals("") && reorganizeEvenOdd("").equals(""), "empty");
        check(reorganizeString("z").equals("z") && reorganizeEvenOdd("z").equals("z"), "single");
        check(valid("aaabbbcc", reorganizeString("aaabbbcc")), "ties");
        check(reorganizeString("aaabbbcc").equals("abcbabca"), "ties: exact heap output shown in the Examples table");
        check(reorganizeEvenOdd("aab").equals("aba"), "even/odd ex1");
        check(reorganizeEvenOdd("aaabbbcc").equals("ababacbc"), "even/odd ties: exact output");
        // Exhaustive: every count vector over 6 letters with counts 0..5 (46,656 strings). Covers every tie pattern
        // between the two letters re-offered in a round (the case where heap tie-breaking matters).
        int[] cnt = new int[6];
        for (int code = 0; code < 46_656; code++) {
            int x = code;
            StringBuilder all = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                cnt[i] = x % 6;
                x /= 6;
                all.append(String.valueOf((char) ('a' + i)).repeat(cnt[i]));
            }
            String s = all.toString();
            check(valid(s, reorganizeString(s)), "exhaustive heap " + s);
            check(valid(s, reorganizeEvenOdd(s)), "exhaustive even/odd " + s);
        }
        Random rnd = new Random(767);
        for (int t = 0; t < 50_000; t++) {
            StringBuilder sb = new StringBuilder();
            int n = rnd.nextInt(20);
            int alpha = 1 + rnd.nextInt(4);
            for (int i = 0; i < n; i++) sb.append((char) ('a' + rnd.nextInt(alpha)));
            String s = sb.toString();
            check(valid(s, reorganizeString(s)), "random heap " + s);
            check(valid(s, reorganizeEvenOdd(s)), "random even/odd " + s);
        }
        System.out.println("Day05_ReorganizeString: all " + checks + " checks passed");
    }
}
