import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

public class Day04_DecodeString {

    // <snippet decodeString>
    /** Decodes k[encoded] (k >= 0, possibly multi-digit, nesting allowed). Input assumed well-formed. */
    static String decodeString(String s) {
        Deque<Integer> repeatCounts = new ArrayDeque<>();
        Deque<StringBuilder> enclosing = new ArrayDeque<>();  // builder of the level we will return to
        StringBuilder current = new StringBuilder();
        int k = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') {
                k = k * 10 + (c - '0');                // "12[x]" has a two-digit count
            } else if (c == '[') {
                repeatCounts.push(k);                   // save state of the enclosing level...
                enclosing.push(current);
                current = new StringBuilder();          // ...and start a fresh inner level
                k = 0;
            } else if (c == ']') {
                String inner = current.toString();
                current = enclosing.pop();
                current.append(inner.repeat(repeatCounts.pop()));
            } else {
                current.append(c);
            }
        }
        return current.toString();
    }
    // </snippet>

    // ---------------- test harness ----------------
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    /** Reference: recursive descent parser. */
    static String recursiveDecode(String s) {
        int[] pos = {0};
        return parse(s, pos);
    }

    private static String parse(String s, int[] pos) {
        StringBuilder out = new StringBuilder();
        while (pos[0] < s.length() && s.charAt(pos[0]) != ']') {
            char c = s.charAt(pos[0]);
            if (Character.isDigit(c)) {
                int k = 0;
                while (Character.isDigit(s.charAt(pos[0]))) k = k * 10 + (s.charAt(pos[0]++) - '0');
                pos[0]++; // '['
                String inner = parse(s, pos);
                pos[0]++; // ']'
                out.append(inner.repeat(k));
            } else {
                out.append(c);
                pos[0]++;
            }
        }
        return out.toString();
    }

    /** Builds a random encoded string, returning {encoded, expectedDecoded}. */
    static String[] randomCase(Random rnd, int depth) {
        StringBuilder enc = new StringBuilder();
        StringBuilder dec = new StringBuilder();
        int parts = 1 + rnd.nextInt(3);
        for (int p = 0; p < parts; p++) {
            if (depth > 0 && rnd.nextBoolean()) {
                int k = rnd.nextInt(13);
                String[] inner = randomCase(rnd, depth - 1);
                enc.append(k).append('[').append(inner[0]).append(']');
                dec.append(inner[1].repeat(k));
            } else {
                int len = rnd.nextInt(3);
                for (int i = 0; i < len; i++) {
                    char c = (char) ('a' + rnd.nextInt(3));
                    enc.append(c);
                    dec.append(c);
                }
            }
        }
        return new String[] {enc.toString(), dec.toString()};
    }

    public static void main(String[] args) {
        check(decodeString("3[a]2[bc]").equals("aaabcbc"), "ex1");
        check(decodeString("3[a2[c]]").equals("accaccacc"), "ex2");
        check(decodeString("2[abc]3[cd]ef").equals("abcabccdcdcdef"), "ex3");
        check(decodeString("").equals(""), "empty");
        check(decodeString("abc").equals("abc"), "no brackets");
        check(decodeString("10[x]").equals("xxxxxxxxxx"), "multi-digit");
        check(decodeString("0[abc]d").equals("d"), "zero repeat");
        check(decodeString("2[]x").equals("x"), "empty inner");
        check(decodeString("a2[b3[c]]d").equals("abcccbcccd"), "nested with prefix/suffix");
        Random rnd = new Random(44);
        for (int t = 0; t < 50_000; t++) {
            String[] c = randomCase(rnd, 3);
            String got = decodeString(c[0]);
            check(got.equals(c[1]), "random construct mismatch on " + c[0]);
            check(got.equals(recursiveDecode(c[0])), "random recursive mismatch on " + c[0]);
        }
        System.out.println("Day04_DecodeString: all " + checks + " checks passed");
    }
}
