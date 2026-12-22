import java.util.*;

/** Day 10 — Mock 1: Teammate inbox with priority and snooze. */
public class Day10_Mock1_Inbox {

    // >>> mock1-model
    /** Immutable snapshot of a conversation. Immutable => safe inside a TreeSet. */
    record Conversation(String id, String assignee, boolean priority, long waitingSince, long snoozedUntil) {
        boolean isSnoozedAt(long now) { return snoozedUntil > now; }
    }

    /** R4 order: priority first, then longest-waiting first, then id (total order => deterministic). */
    static final Comparator<Conversation> INBOX_ORDER =
            Comparator.comparing(Conversation::priority).reversed()        // true before false
                    .thenComparingLong(Conversation::waitingSince)
                    .thenComparing(Conversation::id);

    interface Inbox {
        void upsert(String id, String assignee, boolean priority, long waitingSince); // R1 (may reassign)
        void close(String id);                                                       // R2
        void snooze(String id, long until);                                          // R3
        List<String> inbox(String assignee, long now, int limit);                    // R4
    }
    // <<< mock1-model

    // >>> mock1-v1
    /** v1: one map, filter + sort on read. O(n log n) per inbox() call. Correct and obvious. */
    static final class SimpleInbox implements Inbox {
        private final Map<String, Conversation> open = new HashMap<>();

        public void upsert(String id, String assignee, boolean priority, long waitingSince) {
            Conversation old = open.get(id);
            long snoozedUntil = old == null ? Long.MIN_VALUE : old.snoozedUntil();   // A2: keep snooze
            open.put(id, new Conversation(id, assignee, priority, waitingSince, snoozedUntil));
        }

        public void close(String id) { open.remove(id); }

        public void snooze(String id, long until) {
            Conversation c = open.get(id);
            if (c == null) return;                                                    // A1: no-op
            open.put(id, new Conversation(c.id(), c.assignee(), c.priority(), c.waitingSince(), until));
        }

        public List<String> inbox(String assignee, long now, int limit) {
            List<Conversation> visible = new ArrayList<>();
            for (Conversation c : open.values()) {
                if (c.assignee().equals(assignee) && !c.isSnoozedAt(now)) visible.add(c);
            }
            visible.sort(INBOX_ORDER);
            List<String> ids = new ArrayList<>();
            for (int i = 0; i < Math.min(limit, visible.size()); i++) ids.add(visible.get(i).id());
            return ids;
        }
    }
    // <<< mock1-v1

    // >>> mock1-v2
    /**
     * v2: per-assignee TreeSet of visible conversations + one TreeSet of snoozes ordered by wake time.
     * inbox() = wake everything due (amortised O(log n) each) + read the first `limit` in order.
     * Assumes `now` never decreases across calls (A3), which is what makes eager waking valid.
     */
    static final class IndexedInbox implements Inbox {
        private final Map<String, Conversation> byId = new HashMap<>();
        private final Map<String, TreeSet<Conversation>> visibleByAssignee = new HashMap<>();
        private final TreeSet<Conversation> snoozed = new TreeSet<>(
                Comparator.comparingLong(Conversation::snoozedUntil).thenComparing(Conversation::id));
        private long lastNow = Long.MIN_VALUE;

        public void upsert(String id, String assignee, boolean priority, long waitingSince) {
            Conversation old = detach(id);                              // remove BEFORE changing keys
            long snoozedUntil = old == null ? Long.MIN_VALUE : old.snoozedUntil();
            attach(new Conversation(id, assignee, priority, waitingSince, snoozedUntil));
        }

        public void close(String id) { detach(id); }

        public void snooze(String id, long until) {
            Conversation c = detach(id);
            if (c == null) return;
            attach(new Conversation(c.id(), c.assignee(), c.priority(), c.waitingSince(), until));
        }

        public List<String> inbox(String assignee, long now, int limit) {
            wakeDue(now);
            List<String> ids = new ArrayList<>();
            TreeSet<Conversation> visible = visibleByAssignee.get(assignee);
            if (visible == null) return ids;
            for (Conversation c : visible) {                            // in-order walk: sorted
                if (ids.size() == limit) break;
                ids.add(c.id());
            }
            return ids;
        }

        // ---- invariants: every conversation in byId is in EXACTLY one of
        //      snoozed (if snoozedUntil > lastNow) or visibleByAssignee.get(assignee) (otherwise).
        private void wakeDue(long now) {
            lastNow = Math.max(lastNow, now);
            while (!snoozed.isEmpty() && snoozed.first().snoozedUntil() <= lastNow) {
                Conversation c = snoozed.pollFirst();
                visibleByAssignee.computeIfAbsent(c.assignee(), a -> new TreeSet<>(INBOX_ORDER)).add(c);
            }
        }

        private void attach(Conversation c) {
            byId.put(c.id(), c);
            if (c.isSnoozedAt(lastNow)) snoozed.add(c);
            else visibleByAssignee.computeIfAbsent(c.assignee(), a -> new TreeSet<>(INBOX_ORDER)).add(c);
        }

        /** Removes c from every index using the EXACT stored snapshot (TreeSet finds by comparator). */
        private Conversation detach(String id) {
            Conversation c = byId.remove(id);
            if (c == null) return null;
            if (!snoozed.remove(c)) {
                TreeSet<Conversation> set = visibleByAssignee.get(c.assignee());
                set.remove(c);
                if (set.isEmpty()) visibleByAssignee.remove(c.assignee());
            }
            return c;
        }
    }
    // <<< mock1-v2

    // ------------------------------------------------------------------ tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    public static void main(String[] args) {
        for (Inbox box : List.of(new SimpleInbox(), new IndexedInbox())) scripted(box);
        randomized();
        System.out.println("Day10_Mock1_Inbox: PASS (" + checks + " checks)");
    }

    /** The hand-trace from the notes, asserted for both implementations. */
    static void scripted(Inbox box) {
        box.upsert("c1", "alice", false, 100);
        box.upsert("c2", "alice", true, 300);
        box.upsert("c3", "alice", false, 50);
        box.upsert("c4", "bob", true, 10);
        check(box.inbox("alice", 400, 10).equals(List.of("c2", "c3", "c1")), "priority, then oldest");
        box.snooze("c2", 1000);
        check(box.inbox("alice", 500, 10).equals(List.of("c3", "c1")), "snoozed hidden");
        check(box.inbox("alice", 500, 1).equals(List.of("c3")), "limit");
        box.upsert("c3", "bob", false, 50);                                   // reassign
        check(box.inbox("alice", 600, 10).equals(List.of("c1")), "reassigned away");
        check(box.inbox("bob", 600, 10).equals(List.of("c4", "c3")), "reassigned to bob");
        check(box.inbox("alice", 1000, 10).equals(List.of("c2", "c1")), "wakes at until (inclusive)");
        box.close("c2");
        box.close("nope");
        box.snooze("nope", 5);
        check(box.inbox("alice", 1001, 10).equals(List.of("c1")), "closed removed; unknown ids no-op");
        check(box.inbox("zed", 1001, 10).isEmpty(), "unknown assignee");
        check(box.inbox("alice", 1001, 0).isEmpty(), "limit 0");
    }

    static void randomized() {
        Random rnd = new Random(10);
        String[] people = {"a", "b", "c"};
        for (int trial = 0; trial < 400; trial++) {
            Inbox slow = new SimpleInbox(), fast = new IndexedInbox();
            long now = 0;
            for (int op = 0; op < 300; op++) {
                String id = "c" + rnd.nextInt(15);
                switch (rnd.nextInt(5)) {
                    case 0, 1 -> {
                        String who = people[rnd.nextInt(3)];
                        boolean pri = rnd.nextBoolean();
                        long ws = rnd.nextInt(50);                             // duplicates => id tie-break
                        slow.upsert(id, who, pri, ws); fast.upsert(id, who, pri, ws);
                    }
                    case 2 -> { slow.close(id); fast.close(id); }
                    case 3 -> {
                        long until = now + rnd.nextInt(20) - 5;                // sometimes in the past
                        slow.snooze(id, until); fast.snooze(id, until);
                    }
                    default -> {
                        now += rnd.nextInt(4);                                 // non-decreasing (A3)
                        String who = people[rnd.nextInt(3)];
                        int limit = rnd.nextInt(6);
                        check(slow.inbox(who, now, limit).equals(fast.inbox(who, now, limit)),
                                "v2 matches v1 at trial " + trial + " op " + op);
                    }
                }
            }
        }
    }
}
