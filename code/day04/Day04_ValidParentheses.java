import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Random;

public class Day04_ValidParentheses {

    // <snippet isValid>
    /**
     * True iff every bracket in s is closed by the matching type in LIFO order.
     * Characters other than ()[]{} are ordinary text and are ignored. Null is invalid.
     */
    static boolean isValid(String s) {
        if (s == null) return false;
        Deque<Character> expectedClosers = new ArrayDeque<>();  // top = closer we owe next
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '(' -> expectedClosers.push(')');
                case '[' -> expectedClosers.push(']');
                case '{' -> expectedClosers.push('}');
                case ')', ']', '}' -> {
                    // Closer with nothing open, or closing the wrong kind: invalid.
                    if (expectedClosers.isEmpty() || expectedClosers.pop() != c) return false;
                }
                default -> { }  // ordinary text
            }
        }
        return expectedClosers.isEmpty();  // anything left open is invalid
    }
    // </snippet>

    // <snippet tagsBalanced>
    /**
     * Follow-up: HTML-ish tags. "<b>", "</b>", self-closing "<br/>"; tag names are case-insensitive.
     * Assumption: no '<' or '>' inside attribute values.
     */
    static boolean tagsBalanced(String html) {
        if (html == null) return false;
        Deque<String> openTags = new ArrayDeque<>();
        int i = 0;
        while (true) {
            int lt = html.indexOf('<', i);
            if (lt < 0) break;
            int gt = html.indexOf('>', lt + 1);
            if (gt < 0) return false;                        // unterminated tag
            String body = html.substring(lt + 1, gt).trim();
            if (body.startsWith("/")) {                      // closing tag
                String name = tagName(body.substring(1));
                if (name.isEmpty() || openTags.isEmpty() || !openTags.pop().equals(name)) return false;
            } else if (!body.endsWith("/")) {                // opening tag (self-closing ones are skipped)
                String name = tagName(body);
                if (name.isEmpty()) return false;
                openTags.push(name);
            }
            i = gt + 1;
        }
        return openTags.isEmpty();
    }

    private static String tagName(String body) {
        String trimmed = body.trim();
        int end = 0;
        while (end < trimmed.length() && !Character.isWhitespace(trimmed.charAt(end))) end++;
        return trimmed.substring(0, end).toLowerCase(Locale.ROOT);
    }
    // </snippet>

    // ---------------- test harness ----------------
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    /** Brute force: keep only brackets, repeatedly delete adjacent matched pairs. */
    static boolean bruteValid(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) if ("()[]{}".indexOf(c) >= 0) sb.append(c);
        String t = sb.toString();
        while (true) {
            String next = t.replace("()", "").replace("[]", "").replace("{}", "");
            if (next.equals(t)) return t.isEmpty();
            t = next;
        }
    }

    public static void main(String[] args) {
        check(isValid("()"), "()");
        check(isValid("()[]{}"), "()[]{}");
        check(!isValid("(]"), "(]");
        check(!isValid("([)]"), "([)]");
        check(isValid("{[]}"), "{[]}");
        check(isValid(""), "empty");
        check(!isValid(null), "null");
        check(!isValid("("), "single open");
        check(!isValid(")"), "single close");
        check(!isValid("]["), "reversed");
        check(isValid("Hi {name}, your order [#{id}] (ETA {eta}) shipped"), "text ignored");
        check(!isValid("Hi {name, your order shipped}}"), "extra closer");
        check(!isValid("Hi {name"), "unclosed");

        check(tagsBalanced("<b>Hello <i>there</i></b>"), "tags nested");
        check(tagsBalanced("line<br/>break <BR /> ok"), "self-closing");
        check(tagsBalanced("<a href=\"x\">link</A>"), "attrs + case");
        check(!tagsBalanced("<b><i>x</b></i>"), "crossed tags");
        check(!tagsBalanced("<b>x"), "unclosed tag");
        check(!tagsBalanced("x</b>"), "stray closer");
        check(!tagsBalanced("<b x"), "unterminated");
        check(!tagsBalanced("<>x</>"), "empty names");
        check(tagsBalanced("plain text"), "no tags");
        check(tagsBalanced(""), "empty html");
        check(!tagsBalanced(null), "null html");

        Random rnd = new Random(4);
        String alphabet = "()[]{}ab";
        for (int t = 0; t < 200_000; t++) {
            int len = rnd.nextInt(11);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < len; i++) sb.append(alphabet.charAt(rnd.nextInt(alphabet.length())));
            String s = sb.toString();
            check(isValid(s) == bruteValid(s), "random mismatch on " + s);
        }
        System.out.println("Day04_ValidParentheses: all " + checks + " checks passed");
    }
}
