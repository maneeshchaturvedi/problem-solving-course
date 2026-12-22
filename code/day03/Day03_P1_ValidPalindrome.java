import java.util.*;

/** LC 125 Valid Palindrome. */
public class Day03_P1_ValidPalindrome {

    // @begin solution
    /** Ignore non-alphanumerics, compare case-insensitively, converge from both ends. O(n) time, O(1) space. */
    static boolean isPalindrome(String s) {
        int lo = 0, hi = s.length() - 1;
        while (lo < hi) {
            char a = s.charAt(lo), b = s.charAt(hi);
            if (!Character.isLetterOrDigit(a)) {
                lo++;
            } else if (!Character.isLetterOrDigit(b)) {
                hi--;
            } else if (Character.toLowerCase(a) != Character.toLowerCase(b)) {
                return false;
            } else {
                lo++;
                hi--;
            }
        }
        return true;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static boolean brute(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) if (Character.isLetterOrDigit(c)) sb.append(Character.toLowerCase(c));
        return sb.toString().equals(sb.reverse().toString());
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Exercise 1 in the chapter: every row asserted exactly.
        check(!isPalindrome("race a car"), "table row 1");
        check(isPalindrome("A man, a plan, a canal: Panama"), "table row 2");
        check(!isPalindrome("0P"), "table row 3");
        check(isPalindrome(" "), "table row 4");
        check(isPalindrome(".,"), "table row 5");
        check(isPalindrome(""), "table row 6");

        check(isPalindrome("A man, a plan, a canal: Panama"), "LC ex1");
        check(!isPalindrome("race a car"), "LC ex2");
        check(isPalindrome(" "), "LC ex3 blank");
        check(isPalindrome(""), "empty");
        check(!isPalindrome("0P"), "digit vs letter");
        check(isPalindrome(".,"), "only punctuation");
        String alphabet = "aAbB0 ,";
        Random rnd = new Random(41);
        for (int iter = 0; iter < 30000; iter++) {
            int n = rnd.nextInt(9);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) sb.append(alphabet.charAt(rnd.nextInt(alphabet.length())));
            String s = rnd.nextBoolean() ? sb.toString() : sb.toString() + sb.reverse();
            check(isPalindrome(s) == brute(s), "random '" + s + "'");
        }
        System.out.println("PASS Day03_P1_ValidPalindrome (" + checks + " checks)");
    }
}
