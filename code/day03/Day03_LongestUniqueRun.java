import java.util.*;

/** LC 3 Longest Substring Without Repeating Characters. */
public class Day03_LongestUniqueRun {

    // @begin template
    /** Template form: expand right; shrink left while the window has a duplicate; record. O(n) time. */
    static int lengthOfLongestSubstring(String s) {
        Set<Character> window = new HashSet<>();
        int best = 0;
        int left = 0;
        for (int right = 0; right < s.length(); right++) {
            char c = s.charAt(right);
            while (window.contains(c)) {             // invalid once c is admitted: evict from the left until it is not
                window.remove(s.charAt(left++));
            }
            window.add(c);
            best = Math.max(best, right - left + 1);
        }
        return best;
    }
    // @end

    // @begin jump
    /** Jump form: remember each char's last index and move left past it in O(1). Still O(n), fewer steps. */
    static int lengthOfLongestSubstringJump(String s) {
        Map<Character, Integer> lastIndex = new HashMap<>();
        int best = 0;
        int left = 0;
        for (int right = 0; right < s.length(); right++) {
            Integer prev = lastIndex.put(s.charAt(right), right);
            if (prev != null && prev >= left) {       // prev < left means that occurrence is already outside the window
                left = prev + 1;
            }
            best = Math.max(best, right - left + 1);
        }
        return best;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static int brute(String s) {
        int best = 0;
        for (int i = 0; i < s.length(); i++) {
            Set<Character> seen = new HashSet<>();
            for (int j = i; j < s.length() && seen.add(s.charAt(j)); j++) best = Math.max(best, j - i + 1);
        }
        return best;
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Problem 3 in the chapter: every row asserted exactly.
        String[] rowInputs = {"abcabcbb", "bbbbb", "pwwkew", "abba", "dvdf", ""};
        int[] rowOutputs = {3, 1, 3, 2, 3, 0};
        for (int r = 0; r < rowInputs.length; r++) {
            check(lengthOfLongestSubstring(rowInputs[r]) == rowOutputs[r], "table row " + (r + 1) + " template");
            check(lengthOfLongestSubstringJump(rowInputs[r]) == rowOutputs[r], "table row " + (r + 1) + " jump");
        }

        for (String[] ex : new String[][] {{"abcabcbb", "3"}, {"bbbbb", "1"}, {"pwwkew", "3"}, {"", "0"}, {" ", "1"},
                                           {"abba", "2"}, {"dvdf", "3"}}) {
            int expected = Integer.parseInt(ex[1]);
            check(lengthOfLongestSubstring(ex[0]) == expected, "template " + ex[0]);
            check(lengthOfLongestSubstringJump(ex[0]) == expected, "jump " + ex[0]);
        }
        Random rnd = new Random(33);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(14);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) sb.append((char) ('a' + rnd.nextInt(4)));
            String s = sb.toString();
            int b = brute(s);
            check(lengthOfLongestSubstring(s) == b && lengthOfLongestSubstringJump(s) == b, "random " + s);
        }
        System.out.println("PASS Day03_LongestUniqueRun (" + checks + " checks)");
    }
}
