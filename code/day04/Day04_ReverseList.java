import java.util.Arrays;
import java.util.Random;

public class Day04_ReverseList {

    // <snippet reverseIterative>
    /** Reverses in place; O(n) time, O(1) space. Returns the new head. */
    static ListNode reverseIterative(ListNode head) {
        ListNode prev = null;         // head of the already-reversed prefix
        ListNode curr = head;         // first node not yet reversed
        while (curr != null) {
            ListNode next = curr.next;    // save before we overwrite the link
            curr.next = prev;
            prev = curr;
            curr = next;
        }
        return prev;
    }
    // </snippet>

    // <snippet reverseRecursive>
    /** Recursive version; O(n) time and O(n) call-stack depth (StackOverflowError on very long lists). */
    static ListNode reverseRecursive(ListNode head) {
        if (head == null || head.next == null) return head;
        ListNode newHead = reverseRecursive(head.next);  // reverses everything after head
        head.next.next = head;    // old successor (now tail of reversed part) points back to head
        head.next = null;         // head becomes the new tail
        return newHead;
    }
    // </snippet>

    // ---------------- test harness ----------------
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    static int[] reversed(int[] a) {
        int[] r = new int[a.length];
        for (int i = 0; i < a.length; i++) r[i] = a[a.length - 1 - i];
        return r;
    }

    public static void main(String[] args) {
        check(reverseIterative(null) == null, "null iterative");
        check(reverseRecursive(null) == null, "null recursive");
        check(Arrays.equals(ListUtil.toArray(reverseIterative(ListUtil.of(7))), new int[] {7}), "single");
        check(Arrays.equals(ListUtil.toArray(reverseIterative(ListUtil.of(1, 2, 3, 4, 5))), new int[] {5, 4, 3, 2, 1}), "LC ex");
        check(Arrays.equals(ListUtil.toArray(reverseRecursive(ListUtil.of(1, 2))), new int[] {2, 1}), "two");
        check(Arrays.equals(ListUtil.toArray(reverseIterative(ListUtil.of(1, 2))), new int[] {2, 1}), "two iterative");
        check(Arrays.equals(ListUtil.toArray(reverseRecursive(ListUtil.of(1, 2, 3, 4, 5))), new int[] {5, 4, 3, 2, 1}), "LC ex recursive");
        // Node identity is preserved (we relink, not copy).
        ListNode h = ListUtil.of(1, 2, 3);
        ListNode oldTail = h.next.next;
        check(reverseIterative(h) == oldTail && h.next == null, "relinks nodes in place");
        Random rnd = new Random(206);
        for (int t = 0; t < 5_000; t++) {
            int n = rnd.nextInt(50);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(100) - 50;
            check(Arrays.equals(ListUtil.toArray(reverseIterative(ListUtil.of(a))), reversed(a)), "random iterative");
            check(Arrays.equals(ListUtil.toArray(reverseRecursive(ListUtil.of(a))), reversed(a)), "random recursive");
            check(Arrays.equals(ListUtil.toArray(reverseIterative(reverseRecursive(ListUtil.of(a)))), a), "round trip");
        }
        int[] big = new int[1_000_000];
        check(ListUtil.toArray(reverseIterative(ListUtil.of(big))).length == big.length, "iterative handles 1e6 nodes");
        boolean overflow = false;
        try { reverseRecursive(ListUtil.of(big)); } catch (StackOverflowError e) { overflow = true; }
        System.out.println("  (info) recursive reverse on 1e6 nodes overflowed the default stack: " + overflow);
        System.out.println("Day04_ReverseList: all " + checks + " checks passed");
    }
}
