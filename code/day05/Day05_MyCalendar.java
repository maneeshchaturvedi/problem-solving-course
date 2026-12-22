import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

// <snippet MyCalendar>
/** LC 729: book half-open [start, end) if it overlaps no existing booking. O(log n) per call. */
final class MyCalendar {
    private final TreeMap<Integer, Integer> bookings = new TreeMap<>();   // start -> end; never overlapping

    boolean book(int start, int end) {
        if (start >= end) throw new IllegalArgumentException("empty or negative interval");
        Map.Entry<Integer, Integer> before = bookings.floorEntry(start);    // last booking starting at or before start
        if (before != null && before.getValue() > start) return false;      // it is still running at `start`
        Map.Entry<Integer, Integer> after = bookings.ceilingEntry(start);   // first booking starting at or after start
        if (after != null && after.getKey() < end) return false;            // it starts before we finish
        bookings.put(start, end);
        return true;
    }
}
// </snippet>

public class Day05_MyCalendar {
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        MyCalendar c = new MyCalendar();
        check(c.book(10, 20), "LC 1");
        check(!c.book(15, 25), "LC 2");
        check(c.book(20, 30), "LC 3 touching is fine");
        check(!c.book(10, 20), "exact duplicate");
        check(!c.book(5, 35), "engulfing");
        check(!c.book(12, 13), "inside");
        check(c.book(0, 10), "touching on the left");
        boolean threw = false;
        try { c.book(5, 5); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "empty interval rejected");
        Random rnd = new Random(729);
        for (int t = 0; t < 5_000; t++) {
            MyCalendar cal = new MyCalendar();
            List<int[]> booked = new ArrayList<>();
            for (int op = 0; op < 40; op++) {
                int s = rnd.nextInt(50);
                int e = s + 1 + rnd.nextInt(8);
                boolean free = true;
                for (int[] b : booked) if (s < b[1] && b[0] < e) free = false;
                if (free) booked.add(new int[] {s, e});
                check(cal.book(s, e) == free, "random");
            }
        }
        System.out.println("Day05_MyCalendar: all " + checks + " checks passed");
    }
}
