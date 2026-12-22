import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Random;

public class Day04_Templates {

    // <snippet nextGreaterIndex>
    /**
     * Template: for each i, index of the next element to the right that is strictly greater, else -1.
     * Variants: flip '<' to '>' for next smaller; iterate right-to-left for previous greater/smaller;
     * use '<=' to make "greater or equal" pop too (decides how ties are attributed).
     */
    static int[] nextGreaterIndex(int[] a) {
        int[] next = new int[a.length];
        Arrays.fill(next, -1);
        Deque<Integer> stack = new ArrayDeque<>();   // indices whose answer is not yet known; values non-increasing
        for (int i = 0; i < a.length; i++) {
            while (!stack.isEmpty() && a[stack.peek()] < a[i]) {
                next[stack.pop()] = i;               // a[i] resolves every smaller element on top
            }
            stack.push(i);
        }
        return next;
    }
    // </snippet>

    // <snippet windowMin>
    /** Template: min of every window of size k (monotonic deque, values strictly increasing head->tail). */
    static int[] windowMin(int[] a, int k) {
        if (k < 1 || k > a.length) throw new IllegalArgumentException("need 1 <= k <= n");
        int[] out = new int[a.length - k + 1];
        Deque<Integer> dq = new ArrayDeque<>();
        for (int i = 0; i < a.length; i++) {
            if (!dq.isEmpty() && dq.peekFirst() == i - k) dq.pollFirst();      // 1. expire (at most one per step)
            while (!dq.isEmpty() && a[dq.peekLast()] >= a[i]) dq.pollLast();   // 2. drop dominated
            dq.offerLast(i);                                                   // 3. add
            if (i >= k - 1) out[i - k + 1] = a[dq.peekFirst()];                // 4. read answer at head
        }
        return out;
    }
    // </snippet>

    // <snippet removeAll>
    /** Template: dummy head. Removes every node with value == target (LC 203); head may change. */
    static ListNode removeAll(ListNode head, int target) {
        ListNode dummy = new ListNode(0, head);
        ListNode prev = dummy;                       // invariant: prev is kept, prev.next is the candidate
        while (prev.next != null) {
            if (prev.next.val == target) prev.next = prev.next.next;  // unlink; do NOT advance prev
            else prev = prev.next;
        }
        return dummy.next;
    }
    // </snippet>

    // <snippet middleNode>
    /** Template: fast/slow. Middle node; for even n returns the SECOND middle (LC 876). */
    static ListNode middleNode(ListNode head) {
        ListNode slow = head;
        ListNode fast = head;
        while (fast != null && fast.next != null) {  // use (fast.next != null && fast.next.next != null) for FIRST middle
            slow = slow.next;
            fast = fast.next.next;
        }
        return slow;
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        check(Arrays.equals(nextGreaterIndex(new int[] {2, 1, 2, 4, 3}), new int[] {3, 2, 3, -1, -1}), "nge example");
        check(Arrays.equals(windowMin(new int[] {4, 2, 12, 3, 8}, 2), new int[] {2, 2, 3, 3}), "wmin example");
        check(Arrays.equals(ListUtil.toArray(removeAll(ListUtil.of(6, 1, 6, 6, 2, 6), 6)), new int[] {1, 2}), "removeAll");
        check(removeAll(ListUtil.of(7, 7), 7) == null, "removeAll everything");
        check(middleNode(ListUtil.of(1, 2, 3, 4, 5)).val == 3, "middle odd");
        check(middleNode(ListUtil.of(1, 2, 3, 4, 5, 6)).val == 4, "middle even (second)");
        check(middleNode(null) == null, "middle empty");
        Random rnd = new Random(4);
        for (int t = 0; t < 20_000; t++) {
            int n = 1 + rnd.nextInt(25);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(6);
            int[] nge = nextGreaterIndex(a);
            for (int i = 0; i < n; i++) {
                int exp = -1;
                for (int j = i + 1; j < n; j++) if (a[j] > a[i]) { exp = j; break; }
                check(nge[i] == exp, "random nge");
            }
            int k = 1 + rnd.nextInt(n);
            int[] wm = windowMin(a, k);
            for (int i = 0; i + k <= n; i++) {
                int m = Integer.MAX_VALUE;
                for (int j = i; j < i + k; j++) m = Math.min(m, a[j]);
                check(wm[i] == m, "random window min");
            }
            int target = rnd.nextInt(6);
            int[] kept = Arrays.stream(a).filter(x -> x != target).toArray();
            check(Arrays.equals(ListUtil.toArray(removeAll(ListUtil.of(a), target)), kept), "random removeAll");
            ListNode h = ListUtil.of(a);
            check(middleNode(h) == ListUtil.nodes(h).get(n / 2), "random middle");
        }
        System.out.println("Day04_Templates: all " + checks + " checks passed");
    }
}
