import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class Day04_ReorderList {

    // <snippet reorderList>
    /** L0 -> Ln -> L1 -> Ln-1 -> ... in place (LC 143). Three passes: middle, reverse second half, interleave. */
    static void reorderList(ListNode head) {
        if (head == null || head.next == null) return;
        ListNode slow = head;                      // ends at the last node of the first half
        ListNode fast = head;                      // (first half gets the extra node when n is odd)
        while (fast.next != null && fast.next.next != null) {
            slow = slow.next;
            fast = fast.next.next;
        }
        ListNode second = reverse(slow.next);
        slow.next = null;                          // cut: first half is now a terminated list
        ListNode first = head;
        while (second != null) {                   // second half is never longer than the first
            ListNode firstNext = first.next;
            ListNode secondNext = second.next;
            first.next = second;
            second.next = firstNext;
            first = firstNext;
            second = secondNext;
        }
    }

    private static ListNode reverse(ListNode head) {
        ListNode prev = null;
        while (head != null) {
            ListNode next = head.next;
            head.next = prev;
            prev = head;
            head = next;
        }
        return prev;
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    static int[] expected(int[] a) {
        int[] r = new int[a.length];
        int lo = 0, hi = a.length - 1, k = 0;
        while (lo <= hi) {
            r[k++] = a[lo++];
            if (lo <= hi) r[k++] = a[hi--];
        }
        return r;
    }

    public static void main(String[] args) {
        ListNode h = ListUtil.of(1, 2, 3, 4);
        reorderList(h);
        check(Arrays.equals(ListUtil.toArray(h), new int[] {1, 4, 2, 3}), "LC ex1");
        h = ListUtil.of(1, 2, 3, 4, 5);
        reorderList(h);
        check(Arrays.equals(ListUtil.toArray(h), new int[] {1, 5, 2, 4, 3}), "LC ex2");
        boolean nullOk = true;
        try { reorderList(null); } catch (RuntimeException e) { nullOk = false; }
        check(nullOk, "null list is a no-op");
        h = ListUtil.of(1);
        reorderList(h);
        check(Arrays.equals(ListUtil.toArray(h), new int[] {1}), "single");
        h = ListUtil.of(1, 2);
        reorderList(h);
        check(Arrays.equals(ListUtil.toArray(h), new int[] {1, 2}), "two");
        Random rnd = new Random(143);
        for (int t = 0; t < 10_000; t++) {
            int[] a = new int[rnd.nextInt(40)];
            for (int i = 0; i < a.length; i++) a[i] = rnd.nextInt(10);
            h = ListUtil.of(a);
            List<ListNode> before = ListUtil.nodes(h);
            reorderList(h);
            check(Arrays.equals(ListUtil.toArray(h), expected(a)), "random " + Arrays.toString(a));
            check(ListUtil.nodes(h).size() == before.size(), "no nodes lost or duplicated");
        }
        System.out.println("Day04_ReorderList: all " + checks + " checks passed");
    }
}
