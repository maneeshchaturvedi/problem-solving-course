import java.util.*;

/** Practice P1: LC 17 Letter Combinations of a Phone Number. */
public class Day08_LetterCombinations {

    // >>> letter-combinations
    private static final String[] KEYPAD = {"", "", "abc", "def", "ghi", "jkl", "mno", "pqrs", "tuv", "wxyz"};

    /** Every letter string the digit sequence could spell. Digits must be 2-9. */
    static List<String> letterCombinations(String digits) {
        List<String> out = new ArrayList<>();
        if (digits == null || digits.isEmpty()) return out;     // LC convention: no digits -> no words
        for (char d : digits.toCharArray()) {
            if (d < '2' || d > '9') throw new IllegalArgumentException("digit without letters: " + d);
        }
        expand(digits, 0, new StringBuilder(digits.length()), out);
        return out;
    }

    private static void expand(String digits, int pos, StringBuilder sb, List<String> out) {
        if (pos == digits.length()) {
            out.add(sb.toString());
            return;
        }
        for (char letter : KEYPAD[digits.charAt(pos) - '0'].toCharArray()) {
            sb.append(letter);
            expand(digits, pos + 1, sb, out);
            sb.deleteCharAt(sb.length() - 1);
        }
    }
    // <<< letter-combinations

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    /** Brute force / alternative: iterative BFS-style expansion, level by level. */
    private static List<String> iterative(String digits) {
        List<String> acc = new ArrayList<>(List.of(""));
        for (char d : digits.toCharArray()) {
            List<String> next = new ArrayList<>();
            for (String prefix : acc) for (char c : KEYPAD[d - '0'].toCharArray()) next.add(prefix + c);
            acc = next;
        }
        return acc;
    }

    public static void main(String[] args) {
        check(letterCombinations("23").toString().equals("[ad, ae, af, bd, be, bf, cd, ce, cf]"), "LC ex 1");
        check(letterCombinations("").isEmpty() && letterCombinations(null).isEmpty(), "empty/null");
        check(letterCombinations("2").toString().equals("[a, b, c]"), "single digit");
        check(letterCombinations("7").toString().equals("[p, q, r, s]"), "four-letter key");
        check(letterCombinations("79").size() == 16, "4 x 4");
        boolean threw = false;
        try {
            letterCombinations("21");
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        check(threw, "digit 1 rejected");
        Random rnd = new Random(17);
        for (int trial = 0; trial < 500; trial++) {
            int len = 1 + rnd.nextInt(5);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < len; i++) sb.append((char) ('2' + rnd.nextInt(8)));
            String digits = sb.toString();
            check(letterCombinations(digits).equals(iterative(digits)), "vs iterative: " + digits);
        }
        System.out.println("Day08_LetterCombinations: all tests passed");
    }
}
