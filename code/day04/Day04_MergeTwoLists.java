import java.util.Arrays;
import java.util.Random;

public class Day04_MergeTwoLists {

    // <snippet mergeTwoLists>
    /** Splices two ascending lists into one ascending list (stable: ties take from `a` first). O(m+n), O(1) extra. */
    static ListNode mergeTwoLists(ListNode a, ListNode b) {
        ListNode dummy = new ListNode(0);   // sentinel: no special case for choosing the first head
        ListNode tail = dummy;
        while (a != null && b != null) {
            if (a.val <= b.val) {           // "<=" keeps equal keys in input order (stability)
                tail.next = a;
                a = a.next;
            } else {
                tail.next = b;
                b = b.next;
            }
            tail = tail.next;
        }
        tail.next = (a != null) ? a : b;    // at most one list has leftovers; link it wholesale
        return dummy.next;
    }
    // </snippet>

    // ---------------- test harness ----------------
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        check(Arrays.equals(ListUtil.toArray(mergeTwoLists(ListUtil.of(1, 2, 4), ListUtil.of(1, 3, 4))),
            new int[] {1, 1, 2, 3, 4, 4}), "LC ex1");
        check(mergeTwoLists(null, null) == null, "both empty");
        check(Arrays.equals(ListUtil.toArray(mergeTwoLists(null, ListUtil.of(0))), new int[] {0}), "one empty");
        check(Arrays.equals(ListUtil.toArray(mergeTwoLists(ListUtil.of(-5, 10), null)), new int[] {-5, 10}), "other empty");
        // Stability: equal values come from `a` first.
        ListNode a = ListUtil.of(2);
        ListNode b = ListUtil.of(2);
        check(mergeTwoLists(a, b) == a && a.next == b, "stable tie-break");
        Random rnd = new Random(21);
        for (int t = 0; t < 20_000; t++) {
            int[] x = new int[rnd.nextInt(15)];
            int[] y = new int[rnd.nextInt(15)];
            for (int i = 0; i < x.length; i++) x[i] = rnd.nextInt(20) - 10;
            for (int i = 0; i < y.length; i++) y[i] = rnd.nextInt(20) - 10;
            Arrays.sort(x);
            Arrays.sort(y);
            int[] all = new int[x.length + y.length];
            System.arraycopy(x, 0, all, 0, x.length);
            System.arraycopy(y, 0, all, x.length, y.length);
            Arrays.sort(all);
            check(Arrays.equals(ListUtil.toArray(mergeTwoLists(ListUtil.of(x), ListUtil.of(y))), all), "random merge");
        }
        System.out.println("Day04_MergeTwoLists: all " + checks + " checks passed");
    }
}
