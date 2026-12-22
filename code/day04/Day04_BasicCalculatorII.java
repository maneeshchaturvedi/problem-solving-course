import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public class Day04_BasicCalculatorII {

    // <snippet calculate>
    /**
     * Evaluates non-negative integer literals with + - * / (no parentheses, no unary minus) and spaces.
     * '/' truncates toward zero. Assumes a valid expression whose intermediate values fit in an int.
     */
    static int calculate(String s) {
        Deque<Integer> terms = new ArrayDeque<>();  // signed additive terms; * and / fold into the top term
        char pendingOp = '+';                       // operator that precedes the number being read
        int number = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean isDigit = c >= '0' && c <= '9';
            if (isDigit) number = number * 10 + (c - '0');
            boolean numberComplete = (!isDigit && c != ' ') || i == s.length() - 1;
            if (numberComplete) {
                switch (pendingOp) {
                    case '+' -> terms.push(number);
                    case '-' -> terms.push(-number);
                    case '*' -> terms.push(terms.pop() * number);
                    case '/' -> terms.push(terms.pop() / number);  // Java int '/' truncates toward zero
                    default -> throw new IllegalArgumentException("unexpected operator: " + pendingOp);
                }
                pendingOp = c;
                number = 0;
            }
        }
        int result = 0;
        for (int term : terms) result += term;
        return result;
    }
    // </snippet>

    // <snippet calculateConstantSpace>
    /** Same contract, O(1) extra space: only the last term can still be changed by * or /. */
    static int calculateConstantSpace(String s) {
        int committed = 0;   // sum of terms that no later operator can touch
        int lastTerm = 0;    // the term that a following * or / would modify
        char pendingOp = '+';
        int number = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean isDigit = c >= '0' && c <= '9';
            if (isDigit) number = number * 10 + (c - '0');
            boolean numberComplete = (!isDigit && c != ' ') || i == s.length() - 1;
            if (numberComplete) {
                switch (pendingOp) {
                    case '+' -> { committed += lastTerm; lastTerm = number; }
                    case '-' -> { committed += lastTerm; lastTerm = -number; }
                    case '*' -> lastTerm *= number;
                    case '/' -> lastTerm /= number;
                    default -> throw new IllegalArgumentException("unexpected operator: " + pendingOp);
                }
                pendingOp = c;
                number = 0;
            }
        }
        return committed + lastTerm;
    }
    // </snippet>

    // ---------------- test harness ----------------
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    /** Reference: tokenize, then pass 1 folds * and / left-to-right, pass 2 folds + and -. Uses long. */
    static long reference(String s) {
        List<Object> tokens = new ArrayList<>();
        long num = -1;
        for (char c : s.toCharArray()) {
            if (Character.isDigit(c)) {
                num = (num < 0 ? 0 : num) * 10 + (c - '0');
            } else {
                if (num >= 0) { tokens.add(num); num = -1; }
                if (c != ' ') tokens.add(c);
            }
        }
        if (num >= 0) tokens.add(num);
        if (tokens.isEmpty()) return 0;
        List<Object> pass1 = new ArrayList<>();
        pass1.add(tokens.get(0));
        for (int i = 1; i < tokens.size(); i += 2) {
            char op = (Character) tokens.get(i);
            long rhs = (Long) tokens.get(i + 1);
            if (op == '*' || op == '/') {
                long lhs = (Long) pass1.remove(pass1.size() - 1);
                pass1.add(op == '*' ? lhs * rhs : lhs / rhs);
            } else {
                pass1.add(op);
                pass1.add(rhs);
            }
        }
        long result = (Long) pass1.get(0);
        for (int i = 1; i < pass1.size(); i += 2) {
            char op = (Character) pass1.get(i);
            long rhs = (Long) pass1.get(i + 1);
            result = op == '+' ? result + rhs : result - rhs;
        }
        return result;
    }

    static String randomExpr(Random rnd) {
        StringBuilder sb = new StringBuilder();
        int terms = 1 + rnd.nextInt(6);  // 29^6 < 2^31: no int overflow in intermediates
        String ops = "+-*/";
        for (int i = 0; i < terms; i++) {
            if (i > 0) {
                char op = ops.charAt(rnd.nextInt(4));
                sb.append(rnd.nextBoolean() ? " " : "").append(op).append(rnd.nextBoolean() ? " " : "");
                sb.append(op == '/' ? 1 + rnd.nextInt(20) : rnd.nextInt(30));
            } else {
                sb.append(rnd.nextInt(30));
            }
        }
        if (rnd.nextInt(4) == 0) sb.append("  ");
        if (rnd.nextInt(4) == 0) sb.insert(0, " ");
        return sb.toString();
    }

    public static void main(String[] args) {
        String[] cases = {"3+2*2", " 3/2 ", " 3+5 / 2 ", "42", "", "   ", "1-1+1", "14-3/2", "2*3*4", "100/10/3",
            "0", "1 - 2 * 3", "7/7", "2147483647", "1+2147483646", "12 ", "1 +  2  "};
        long[] expected = {7, 1, 5, 42, 0, 0, 1, 13, 24, 3, 0, -5, 1, 2147483647L, 2147483647L, 12, 3};
        for (int i = 0; i < cases.length; i++) {
            check(calculate(cases[i]) == expected[i], "calculate case " + i + " '" + cases[i] + "'");
            check(calculateConstantSpace(cases[i]) == expected[i], "constant-space case " + i);
            check(reference(cases[i]) == expected[i], "reference case " + i);
        }
        check(calculate("0-7/2") == -3, "truncation toward zero after negation");
        check(calculate("1-7/2") == -2, "truncation toward zero: 1 - (7/2) = 1 - 3");
        check(calculateConstantSpace("1-7/2") == -2, "constant-space: 1 - (7/2) = -2");
        Random rnd = new Random(227);
        for (int t = 0; t < 200_000; t++) {
            String e = randomExpr(rnd);
            long ref = reference(e);
            if (ref > Integer.MAX_VALUE || ref < Integer.MIN_VALUE) continue;
            check(calculate(e) == ref, "random stack mismatch on '" + e + "'");
            check(calculateConstantSpace(e) == ref, "random constant-space mismatch on '" + e + "'");
        }
        System.out.println("Day04_BasicCalculatorII: all " + checks + " checks passed");
    }
}
