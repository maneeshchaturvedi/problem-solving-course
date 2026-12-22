import java.util.*;

/** LC 88 Merge Sorted Array, plus a stable merge of two sorted lists of timestamped records. */
public class Day03_MergeSorted {

    // @begin inplace
    /** LC 88: nums1 has length m + n with n free slots at the end. Fill from the back: never overwrites unread data. */
    static void mergeInto(int[] nums1, int m, int[] nums2, int n) {
        int i = m - 1, j = n - 1, write = m + n - 1;
        while (j >= 0) {                                  // once nums2 is exhausted, nums1's prefix is already in place
            if (i >= 0 && nums1[i] > nums2[j]) {
                nums1[write--] = nums1[i--];
            } else {
                nums1[write--] = nums2[j--];              // on ties nums2 goes later: nums1 stays first (stable)
            }
        }
    }
    // @end

    // @begin streams
    record Event(long timestamp, String id) { }

    /** Merge two timestamp-sorted streams into one; on equal timestamps, events from 'a' come first. O(|a| + |b|). */
    static List<Event> mergeStreams(List<Event> a, List<Event> b) {
        List<Event> merged = new ArrayList<>(a.size() + b.size());
        int i = 0, j = 0;
        while (i < a.size() && j < b.size()) {
            if (a.get(i).timestamp() <= b.get(j).timestamp()) {   // <= keeps the merge stable
                merged.add(a.get(i++));
            } else {
                merged.add(b.get(j++));
            }
        }
        while (i < a.size()) {
            merged.add(a.get(i++));
        }
        while (j < b.size()) {
            merged.add(b.get(j++));
        }
        return merged;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Problem 1 in the chapter: every row asserted exactly.
        int[] r1 = {1, 2, 3, 0, 0, 0};
        mergeInto(r1, 3, new int[] {2, 5, 6}, 3);
        check(Arrays.equals(r1, new int[] {1, 2, 2, 3, 5, 6}), "table row 1");
        int[] r2 = {4, 5, 6, 0, 0, 0};
        mergeInto(r2, 3, new int[] {1, 2, 3}, 3);
        check(Arrays.equals(r2, new int[] {1, 2, 3, 4, 5, 6}), "table row 2");
        int[] r3 = {1};
        mergeInto(r3, 1, new int[] {}, 0);
        check(Arrays.equals(r3, new int[] {1}), "table row 3");
        int[] r4 = {0};
        mergeInto(r4, 0, new int[] {1}, 1);
        check(Arrays.equals(r4, new int[] {1}), "table row 4");
        check(mergeStreams(List.of(new Event(1, "a1"), new Event(5, "a5")),
                           List.of(new Event(1, "b1"), new Event(3, "b3"), new Event(9, "b9")))
              .equals(List.of(new Event(1, "a1"), new Event(1, "b1"), new Event(3, "b3"), new Event(5, "a5"),
                              new Event(9, "b9"))), "table row 5");
        check(mergeStreams(List.of(), List.of()).isEmpty(), "table row 6");

        int[] a = {1, 2, 3, 0, 0, 0};
        mergeInto(a, 3, new int[] {2, 5, 6}, 3);
        check(Arrays.equals(a, new int[] {1, 2, 2, 3, 5, 6}), "LC ex1");
        int[] b = {1};
        mergeInto(b, 1, new int[] {}, 0);
        check(Arrays.equals(b, new int[] {1}), "LC ex2");
        int[] c = {0};
        mergeInto(c, 0, new int[] {1}, 1);
        check(Arrays.equals(c, new int[] {1}), "LC ex3 (m = 0)");
        int[] d = {4, 5, 6, 0, 0, 0};
        mergeInto(d, 3, new int[] {1, 2, 3}, 3);
        check(Arrays.equals(d, new int[] {1, 2, 3, 4, 5, 6}), "all of nums2 first");

        List<Event> s1 = List.of(new Event(1, "a1"), new Event(5, "a5"));
        List<Event> s2 = List.of(new Event(1, "b1"), new Event(3, "b3"), new Event(9, "b9"));
        check(mergeStreams(s1, s2).equals(List.of(new Event(1, "a1"), new Event(1, "b1"), new Event(3, "b3"),
                                                  new Event(5, "a5"), new Event(9, "b9"))), "stream example");
        check(mergeStreams(List.of(), List.of()).isEmpty(), "both empty");

        Random rnd = new Random(31);
        for (int iter = 0; iter < 20000; iter++) {
            int m = rnd.nextInt(7), n = rnd.nextInt(7);
            int[] x = new int[m + n], y = new int[n];
            for (int i = 0; i < m; i++) x[i] = rnd.nextInt(10) - 5;
            for (int i = 0; i < n; i++) y[i] = rnd.nextInt(10) - 5;
            Arrays.sort(x, 0, m);
            Arrays.sort(y);
            int[] expected = new int[m + n];
            System.arraycopy(x, 0, expected, 0, m);
            System.arraycopy(y, 0, expected, m, n);
            Arrays.sort(expected);
            mergeInto(x, m, y, n);
            check(Arrays.equals(x, expected), "random in-place");

            List<Event> ea = new ArrayList<>(), eb = new ArrayList<>();
            for (int i = 0; i < m; i++) ea.add(new Event(rnd.nextInt(6), "a" + i));
            for (int i = 0; i < n; i++) eb.add(new Event(rnd.nextInt(6), "b" + i));
            ea.sort(Comparator.comparingLong(Event::timestamp));
            eb.sort(Comparator.comparingLong(Event::timestamp));
            List<Event> all = new ArrayList<>(ea);
            all.addAll(eb);
            all.sort(Comparator.comparingLong(Event::timestamp));   // stable: a-events precede b-events on ties
            check(mergeStreams(ea, eb).equals(all), "random streams");
        }
        System.out.println("PASS Day03_MergeSorted (" + checks + " checks)");
    }
}
