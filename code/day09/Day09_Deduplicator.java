import java.util.*;

/** Practice P3: drop webhook/message redeliveries seen within the last W seconds, with bounded memory. */
public class Day09_Deduplicator {

    // >>> p3-dedup
    /**
     * accept(id, t) returns true the first time an id is seen, and false for any repeat within W seconds
     * of that first (accepted) sighting. Repeats do not extend the window (TTL semantics, like SQS FIFO
     * deduplication). Memory is bounded twice: by time (expiry) and by a hard cap on remembered ids;
     * hitting the cap forgets the oldest id early, which can only let a duplicate THROUGH (at-least-once),
     * never drop a new message. Assumes non-decreasing timestamps.
     */
    static final class Deduplicator {
        private record Seen(String id, long acceptedAt) {}
        private final long windowSeconds;
        private final int maxIds;
        private final ArrayDeque<Seen> byAge = new ArrayDeque<>();   // oldest acceptance first
        private final Set<String> remembered = new HashSet<>();      // exactly the ids in byAge

        Deduplicator(long windowSeconds, int maxIds) {
            if (windowSeconds <= 0 || maxIds <= 0) throw new IllegalArgumentException();
            this.windowSeconds = windowSeconds;
            this.maxIds = maxIds;
        }

        boolean accept(String id, long timestamp) {
            while (!byAge.isEmpty() && byAge.peekFirst().acceptedAt() <= timestamp - windowSeconds) {
                remembered.remove(byAge.pollFirst().id());     // expired
            }
            if (remembered.contains(id)) return false;         // duplicate
            if (remembered.size() == maxIds) remembered.remove(byAge.pollFirst().id());   // cap: forget oldest
            byAge.addLast(new Seen(id, timestamp));
            remembered.add(id);
            return true;
        }

        int size() { return remembered.size(); }
    }
    // <<< p3-dedup

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static void scripted() {
        Deduplicator d = new Deduplicator(10, 100);
        check(d.accept("m1", 0), "first");
        check(!d.accept("m1", 5), "dup");
        check(!d.accept("m1", 9), "dup does not extend");
        check(d.accept("m1", 10), "expired exactly at W");
        check(d.accept("m2", 10) && !d.accept("m2", 10), "same instant");
        Deduplicator capped = new Deduplicator(1000, 2);
        check(capped.accept("a", 0) && capped.accept("b", 1) && capped.accept("c", 2), "fill");
        check(capped.size() == 2, "capped size");
        check(capped.accept("a", 3), "a forgotten by the cap -> let through");
        check(!capped.accept("c", 4), "c still remembered");
    }

    static void randomCrossCheck(long seed) {
        Random rnd = new Random(seed);
        long w = 1 + rnd.nextInt(20);
        int cap = rnd.nextBoolean() ? Integer.MAX_VALUE : 1 + rnd.nextInt(6);
        Deduplicator d = new Deduplicator(w, cap);
        List<Object[]> accepted = new ArrayList<>();    // oracle: every accepted (id, t)
        long t = 0;
        for (int step = 0; step < 3000; step++) {
            t += rnd.nextInt(3);
            String id = "m" + rnd.nextInt(10);
            // remembered = accepted within window, then only the newest `cap` of them
            List<Object[]> live = new ArrayList<>();
            for (Object[] a : accepted) if ((Long) a[1] > t - w) live.add(a);
            if (live.size() > cap) live = live.subList(live.size() - cap, live.size());
            boolean dup = false;
            for (Object[] a : live) if (a[0].equals(id)) dup = true;
            check(d.accept(id, t) == !dup, "seed " + seed + " step " + step);
            if (!dup) accepted.add(new Object[] {id, t});
            check(d.size() <= cap, "bounded");
        }
    }

    /** Every row of the "Examples" table for P3, asserted in order. */
    static void docExamples() {
        Deduplicator d = new Deduplicator(10, 100);
        check(d.accept("m1", 0), "ex1");                                                      // 1
        check(!d.accept("m1", 5), "ex2");                                                     // 2
        check(d.accept("m2", 6), "ex3");                                                      // 3
        check(!d.accept("m1", 9), "ex4");                                                     // 4
        check(d.accept("m1", 10), "ex5");                                                     // 5
        check(!d.accept("m2", 12), "ex6");                                                    // 6
        check(d.accept("m2", 16), "ex7");                                                     // 7
        Deduplicator capped = new Deduplicator(100, 2);
        check(capped.accept("a", 0) && capped.accept("b", 1), "ex8");                         // 8
        check(capped.accept("c", 2) && capped.size() == 2, "ex9");                            // 9
        check(capped.accept("a", 3) && capped.size() == 2, "ex10");                           // 10
        check(!capped.accept("c", 4), "ex11");                                                // 11
    }

    public static void main(String[] args) {
        docExamples();
        scripted();
        for (long seed = 1; seed <= 200; seed++) randomCrossCheck(seed);
        System.out.println("Day09_Deduplicator: all tests passed");
    }
}
