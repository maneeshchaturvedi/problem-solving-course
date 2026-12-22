import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;

public class Day05_MergeKSorted {

    // <snippet mergeKLists>
    /** LC 23. O(N log k) time for N total nodes over k lists; O(k) heap. Relinks nodes, no copies. */
    static ListNode mergeKLists(ListNode[] lists) {
        PriorityQueue<ListNode> heads = new PriorityQueue<>(Comparator.comparingInt((ListNode node) -> node.val));
        for (ListNode head : lists) {
            if (head != null) heads.offer(head);      // PriorityQueue rejects null
        }
        ListNode dummy = new ListNode(0);
        ListNode tail = dummy;
        while (!heads.isEmpty()) {
            ListNode smallest = heads.poll();
            tail.next = smallest;
            tail = smallest;
            if (smallest.next != null) heads.offer(smallest.next);  // its successor becomes that list's head
        }
        return dummy.next;
    }
    // </snippet>

    // <snippet mergeByTimestamp>
    record Event(long timestamp, String source, String label) { }

    private record Cursor(Event event, int stream, Iterator<Event> rest) { }

    /**
     * Merges k event streams, each sorted by timestamp, into one timestamp-ordered list.
     * Ties: lower stream index first, so the result equals a stable sort of the concatenation.
     * Pulls lazily through iterators: memory O(k) apart from the output.
     */
    static List<Event> mergeByTimestamp(List<List<Event>> streams) {
        PriorityQueue<Cursor> heap = new PriorityQueue<>(
            Comparator.comparingLong((Cursor c) -> c.event().timestamp())
                      .thenComparingInt(Cursor::stream));
        for (int s = 0; s < streams.size(); s++) {
            Iterator<Event> it = streams.get(s).iterator();
            if (it.hasNext()) heap.offer(new Cursor(it.next(), s, it));
        }
        List<Event> merged = new ArrayList<>();
        while (!heap.isEmpty()) {
            Cursor c = heap.poll();
            merged.add(c.event());
            if (c.rest().hasNext()) heap.offer(new Cursor(c.rest().next(), c.stream(), c.rest()));
        }
        return merged;
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        ListNode[] lists = {ListUtil.of(1, 4, 5), ListUtil.of(1, 3, 4), ListUtil.of(2, 6)};
        check(Arrays.equals(ListUtil.toArray(mergeKLists(lists)), new int[] {1, 1, 2, 3, 4, 4, 5, 6}), "LC ex1");
        check(mergeKLists(new ListNode[] {}) == null, "no lists");
        check(mergeKLists(new ListNode[] {null}) == null, "one empty list");
        check(Arrays.equals(ListUtil.toArray(mergeKLists(new ListNode[] {null, ListUtil.of(-1), null})), new int[] {-1}),
            "mixed nulls");
        List<List<Event>> streams = List.of(
            List.of(new Event(10, "s0", "a"), new Event(30, "s0", "b")),
            List.of(),
            List.of(new Event(10, "s2", "a"), new Event(20, "s2", "b")));
        List<Event> m = mergeByTimestamp(streams);
        check(m.stream().map(e -> e.source() + "@" + e.timestamp()).toList().equals(List.of("s0@10", "s2@10", "s2@20", "s0@30")),
            "events with tie");
        check(mergeByTimestamp(List.of()).isEmpty(), "no streams");
        Random rnd = new Random(23);
        for (int t = 0; t < 5_000; t++) {
            int k = rnd.nextInt(6);
            ListNode[] ls = new ListNode[k];
            List<Integer> all = new ArrayList<>();
            List<List<Event>> es = new ArrayList<>();
            List<Event> concat = new ArrayList<>();
            for (int i = 0; i < k; i++) {
                int[] a = new int[rnd.nextInt(8)];
                for (int j = 0; j < a.length; j++) { a[j] = rnd.nextInt(10); all.add(a[j]); }
                Arrays.sort(a);
                ls[i] = ListUtil.of(a);
                List<Event> stream = new ArrayList<>();
                for (int j = 0; j < a.length; j++) stream.add(new Event(a[j], "s" + i, "e" + j));
                es.add(stream);
                concat.addAll(stream);
            }
            int[] exp = all.stream().mapToInt(Integer::intValue).sorted().toArray();
            check(Arrays.equals(ListUtil.toArray(mergeKLists(ls)), exp), "random lists");
            concat.sort(Comparator.comparingLong(Event::timestamp));   // List.sort is stable (TimSort)
            check(mergeByTimestamp(es).equals(concat), "random events == stable sort");
        }
        System.out.println("Day05_MergeKSorted: all " + checks + " checks passed");
    }
}
