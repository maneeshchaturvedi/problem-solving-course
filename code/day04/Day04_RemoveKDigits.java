import java.util.Random;

public class Day04_RemoveKDigits {

    // <snippet removeKdigits>
    /** Smallest number (as a string, no leading zeros, "0" if empty) after deleting k digits (LC 402). */
    static String removeKdigits(String num, int k) {
        if (k >= num.length()) return "0";
        StringBuilder kept = new StringBuilder();   // used as a char stack; digits non-decreasing bottom->top
        for (int i = 0; i < num.length(); i++) {
            char digit = num.charAt(i);
            // A larger digit followed by a smaller one: deleting the larger one lowers a more significant place.
            while (k > 0 && kept.length() > 0 && kept.charAt(kept.length() - 1) > digit) {
                kept.deleteCharAt(kept.length() - 1);
                k--;
            }
            kept.append(digit);
        }
        kept.setLength(kept.length() - k);          // non-decreasing now: remaining deletions come off the end
        int firstNonZero = 0;
        while (firstNonZero < kept.length() && kept.charAt(firstNonZero) == '0') firstNonZero++;
        String result = kept.substring(firstNonZero);
        return result.isEmpty() ? "0" : result;
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    static String normalize(String s) {
        int i = 0;
        while (i < s.length() && s.charAt(i) == '0') i++;
        return i == s.length() ? "0" : s.substring(i);
    }

    static int compareNumeric(String a, String b) {
        if (a.length() != b.length()) return Integer.compare(a.length(), b.length());
        return a.compareTo(b);
    }

    /** Brute: try every subset of positions to keep. */
    static String brute(String num, int k) {
        int n = num.length();
        String best = null;
        for (int mask = 0; mask < (1 << n); mask++) {
            if (Integer.bitCount(mask) != n - k) continue;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) if ((mask & (1 << i)) != 0) sb.append(num.charAt(i));
            String cand = normalize(sb.toString());
            if (best == null || compareNumeric(cand, best) < 0) best = cand;
        }
        return best;
    }

    public static void main(String[] args) {
        check(removeKdigits("1432219", 3).equals("1219"), "LC ex1");
        check(removeKdigits("10200", 1).equals("200"), "LC ex2 leading zeros");
        check(removeKdigits("10", 2).equals("0"), "LC ex3 remove all");
        check(removeKdigits("9", 1).equals("0"), "single removed");
        check(removeKdigits("12345", 2).equals("123"), "increasing: drop from end");
        check(removeKdigits("54321", 2).equals("321"), "decreasing: drop from front");
        check(removeKdigits("112", 1).equals("11"), "duplicates");
        check(removeKdigits("100", 1).equals("0"), "all zeros remain");
        check(removeKdigits("123", 0).equals("123"), "k = 0");
        Random rnd = new Random(402);
        for (int t = 0; t < 20_000; t++) {
            int n = 1 + rnd.nextInt(10);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) sb.append((char) ('0' + rnd.nextInt(i == 0 ? 10 : 10)));
            String num = sb.toString();
            if (num.length() > 1 && num.charAt(0) == '0') num = "1" + num.substring(1);  // no leading zero in input
            int k = rnd.nextInt(n + 1);
            check(removeKdigits(num, k).equals(brute(num, k)), "random " + num + " k=" + k);
        }
        System.out.println("Day04_RemoveKDigits: all " + checks + " checks passed");
    }
}
