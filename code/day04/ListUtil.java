import java.util.ArrayList;
import java.util.List;

/** Test-only helpers for building and reading linked lists. */
final class ListUtil {
    private ListUtil() { }

    static ListNode of(int... values) {
        ListNode dummy = new ListNode(0);
        ListNode tail = dummy;
        for (int v : values) {
            tail.next = new ListNode(v);
            tail = tail.next;
        }
        return dummy.next;
    }

    /** Converts an acyclic list to an array; fails loudly if the list is longer than limit (likely a cycle). */
    static int[] toArray(ListNode head) {
        List<Integer> out = new ArrayList<>();
        int limit = 10_000_000;
        for (ListNode n = head; n != null; n = n.next) {
            out.add(n.val);
            if (out.size() > limit) throw new AssertionError("list too long: cycle?");
        }
        int[] a = new int[out.size()];
        for (int i = 0; i < a.length; i++) a[i] = out.get(i);
        return a;
    }

    static List<ListNode> nodes(ListNode head) {
        List<ListNode> out = new ArrayList<>();
        for (ListNode n = head; n != null; n = n.next) out.add(n);
        return out;
    }
}
