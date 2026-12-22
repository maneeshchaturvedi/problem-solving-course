import java.util.*;

/**
 * Section 1 template, shown on a tiny practical problem ("snooze conversations") so that the
 * checklist, model, API, structure choice and demo main are all real, compiled code.
 */
public class Day09_Template {

    // >>> template-checklist
    /*
     * ===== REQUIREMENTS (keep visible; tick as implemented) =====
     *  [x] R1 snooze(conversationId, until): hide a conversation until a time
     *  [x] R2 snoozing an already-snoozed conversation REPLACES its time
     *  [x] R3 unsnooze(conversationId): cancel; no-op if not snoozed
     *  [x] R4 wake(now): return every conversation with until <= now, earliest first, ties by id;
     *         returned conversations are no longer snoozed
     *  [ ] R5 (stretch) snoozedCount()
     *
     * ===== ASSUMPTIONS (said out loud; interviewer agreed or didn't care) =====
     *  A1 single-threaded; times are epoch seconds (long); ids are non-null and unique
     *  A2 wake() may be called with any `now` (no monotonicity needed by this design)
     *
     * ===== OPERATIONS -> STRUCTURE =====
     *  by id (snooze / unsnooze): HashMap<id, until>        O(1)
     *  earliest due first:        TreeSet<Snooze(until,id)> O(log n) insert/remove/first
     *
     * ===== EXAMPLE TO HAND-TRACE =====
     *  snooze(c1,10) snooze(c2,5) snooze(c1,3) wake(4) -> [c1]   wake(10) -> [c2]   wake(99) -> []
     */
    // <<< template-checklist

    // >>> template-solution
    /** Domain value: immutable, so it is safe as a TreeSet key. */
    record Snooze(long until, String conversationId) {}

    static final Comparator<Snooze> DUE_ORDER =
            Comparator.comparingLong(Snooze::until).thenComparing(Snooze::conversationId);

    static final class SnoozeBoard {
        // Invariant: `byId` and `due` always describe the same set of snoozes.
        private final Map<String, Long> byId = new HashMap<>();
        private final TreeSet<Snooze> due = new TreeSet<>(DUE_ORDER);

        void snooze(String conversationId, long until) {                       // R1, R2
            unsnooze(conversationId);                                          // replace = remove + add
            byId.put(conversationId, until);
            due.add(new Snooze(until, conversationId));
        }

        void unsnooze(String conversationId) {                                 // R3
            Long until = byId.remove(conversationId);
            if (until != null) due.remove(new Snooze(until, conversationId));  // rebuild the exact key
        }

        List<String> wake(long now) {                                          // R4
            List<String> woken = new ArrayList<>();
            while (!due.isEmpty() && due.first().until() <= now) {
                Snooze s = due.pollFirst();
                byId.remove(s.conversationId());
                woken.add(s.conversationId());
            }
            return woken;
        }
    }
    // <<< template-solution

    // >>> template-demo
    /** A main() with example calls and the expected output in comments: the reviewer can "run" it by eye. */
    static void demo() {
        SnoozeBoard board = new SnoozeBoard();
        board.snooze("c1", 10);
        board.snooze("c2", 5);
        board.snooze("c1", 3);                        // R2: c1 now due at 3
        System.out.println(board.wake(4));            // [c1]
        System.out.println(board.wake(10));           // [c2]
        board.snooze("c3", 20);
        board.unsnooze("c3");                         // R3
        board.unsnooze("never-snoozed");              // R3: no-op
        System.out.println(board.wake(99));           // []
    }
    // <<< template-demo

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
        java.io.PrintStream old = System.out;
        System.setOut(new java.io.PrintStream(buf));
        try { demo(); } finally { System.setOut(old); }
        check(buf.toString().equals("[c1]" + System.lineSeparator() + "[c2]" + System.lineSeparator() + "[]"
                + System.lineSeparator()), "demo output " + buf);
        // Randomised cross-check vs a naive map scan.
        Random rnd = new Random(1);
        for (int trial = 0; trial < 200; trial++) {
            SnoozeBoard b = new SnoozeBoard();
            Map<String, Long> model = new HashMap<>();
            for (int step = 0; step < 300; step++) {
                String id = "c" + rnd.nextInt(8);
                int op = rnd.nextInt(3);
                if (op == 0) { long t = rnd.nextInt(50); b.snooze(id, t); model.put(id, t); }
                else if (op == 1) { b.unsnooze(id); model.remove(id); }
                else {
                    long now = rnd.nextInt(50);
                    List<Snooze> exp = new ArrayList<>();
                    for (Map.Entry<String, Long> e : model.entrySet())
                        if (e.getValue() <= now) exp.add(new Snooze(e.getValue(), e.getKey()));
                    exp.sort(DUE_ORDER);
                    List<String> ids = new ArrayList<>();
                    for (Snooze s : exp) { ids.add(s.conversationId()); model.remove(s.conversationId()); }
                    check(b.wake(now).equals(ids), "wake trial " + trial);
                }
            }
        }
        System.out.println("Day09_Template: all tests passed");
    }
}
