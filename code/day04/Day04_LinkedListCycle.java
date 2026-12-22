import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class Day04_LinkedListCycle {

    // <snippet hasCycle>
    /** Floyd's tortoise and hare: O(n) time, O(1) space. */
    static boolean hasCycle(ListNode head) {
        ListNode slow = head;
        ListNode fast = head;
        while (fast != null && fast.next != null) {
            slow = slow.next;
            fast = fast.next.next;
            if (slow == fast) return true;   // reference equality: same node, not same value
        }
        return false;                        // fast fell off the end: the list is acyclic
    }
    // </snippet>

    // <snippet detectCycle>
    /** Returns the first node of the cycle (LC 142), or null if the list is acyclic. */
    static ListNode detectCycle(ListNode head) {
        ListNode slow = head;
        ListNode fast = head;
        while (fast != null && fast.next != null) {
            slow = slow.next;
            fast = fast.next.next;
            if (slow == fast) {
                // Phase 2: the distance head -> cycle start equals meeting point -> cycle start (mod cycle length).
                ListNode fromHead = head;
                while (fromHead != slow) {
                    fromHead = fromHead.next;
                    slow = slow.next;
                }
                return fromHead;
            }
        }
        return null;
    }
    // </snippet>

    // ---------------- test harness ----------------
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    static ListNode bruteCycleStart(ListNode head) {
        Set<ListNode> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (ListNode n = head; n != null; n = n.next) {
            if (!seen.add(n)) return n;
        }
        return null;
    }

    /** Builds a list of n nodes (all value 0: identity, not value, must drive the algorithm); tail -> node pos, or no cycle if pos < 0. */
    static ListNode build(int n, int pos, ListNode[] startOut) {
        ListNode head = ListUtil.of(new int[n]);
        List<ListNode> nodes = ListUtil.nodes(head);
        if (pos >= 0) {
            nodes.get(n - 1).next = nodes.get(pos);
            startOut[0] = nodes.get(pos);
        } else {
            startOut[0] = null;
        }
        return head;
    }

    public static void main(String[] args) {
        ListNode[] start = new ListNode[1];
        check(!hasCycle(null) && detectCycle(null) == null, "null");
        ListNode single = new ListNode(1);
        check(!hasCycle(single) && detectCycle(single) == null, "single acyclic");
        single.next = single;
        check(hasCycle(single) && detectCycle(single) == single, "self loop");
        ListNode h = build(4, 1, start);   // LC example: [3,2,0,-4], pos = 1
        check(hasCycle(h) && detectCycle(h) == start[0], "LC ex1");
        h = build(2, 0, start);
        check(hasCycle(h) && detectCycle(h) == start[0], "LC ex2");
        // Examples table with the real LC values: [3,2,0,-4] with tail -> index 1; [1,2] with tail -> index 0.
        ListNode lc1 = ListUtil.of(3, 2, 0, -4);
        List<ListNode> lc1Nodes = ListUtil.nodes(lc1);
        lc1Nodes.get(3).next = lc1Nodes.get(1);
        check(hasCycle(lc1) && detectCycle(lc1) == lc1Nodes.get(1) && detectCycle(lc1).val == 2, "LC ex1 real values");
        ListNode lc2 = ListUtil.of(1, 2);
        lc2.next.next = lc2;
        check(hasCycle(lc2) && detectCycle(lc2) == lc2 && detectCycle(lc2).val == 1, "LC ex2 real values");
        h = build(5, -1, start);
        check(!hasCycle(h) && detectCycle(h) == null, "acyclic");
        Random rnd = new Random(142);
        for (int t = 0; t < 20_000; t++) {
            int n = 1 + rnd.nextInt(60);
            int pos = rnd.nextInt(n + 1) - 1;   // -1 means no cycle
            h = build(n, pos, start);
            check(hasCycle(h) == (pos >= 0), "random hasCycle n=" + n + " pos=" + pos);
            ListNode got = detectCycle(h);
            check(got == start[0] && got == bruteCycleStart(h), "random detect n=" + n + " pos=" + pos);
        }
        System.out.println("Day04_LinkedListCycle: all " + checks + " checks passed");
    }
}
