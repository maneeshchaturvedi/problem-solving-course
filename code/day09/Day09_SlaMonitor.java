import java.util.*;

/** 3.7 First-response-time SLA monitor: FRT per conversation, live breaches, p50/p90. */
public class Day09_SlaMonitor {

    // >>> sla-model
    enum EventType { OPENED, CUSTOMER_MESSAGE, TEAMMATE_REPLY, CLOSED }

    record ConversationEvent(String conversationId, EventType type, long timestamp) {}   // epoch seconds
    // <<< sla-model

    // >>> sla-monitor
    /**
     * Clock starts at the first CUSTOMER_MESSAGE; stops at the first TEAMMATE_REPLY after it.
     * A conversation breaches when it is still awaiting that reply (and not closed) at time now > deadline.
     * Assumes events and queries arrive in non-decreasing time order.
     */
    static final class SlaMonitor {
        private static final class Conversation {
            long firstCustomerAt = -1;                         // -1 = no customer message yet
            long firstReplyAt = -1;
            boolean closed;
            boolean awaitingFirstReply() { return firstCustomerAt >= 0 && firstReplyAt < 0 && !closed; }
        }

        private record Deadline(long at, String conversationId) {}

        private final long slaSeconds;
        private final Map<String, Conversation> conversations = new HashMap<>();
        // Deadlines not yet known to be breached. Entries whose conversation got a reply / closed are
        // NOT removed eagerly (PriorityQueue.remove(Object) is O(n)); they are skipped when they surface.
        private final PriorityQueue<Deadline> pending = new PriorityQueue<>(
                Comparator.comparingLong(Deadline::at).thenComparing(Deadline::conversationId));
        private final LinkedHashSet<String> breached = new LinkedHashSet<>();   // in deadline order, O(1) removal
        private final List<Long> responseTimes = new ArrayList<>();
        private long lastQuery = Long.MIN_VALUE;

        SlaMonitor(long slaMinutes) {
            if (slaMinutes < 0) throw new IllegalArgumentException("negative SLA");
            this.slaSeconds = slaMinutes * 60;
        }

        void onEvent(ConversationEvent e) {
            Conversation c = conversations.computeIfAbsent(e.conversationId(), k -> new Conversation());
            switch (e.type()) {
                case OPENED -> { }                             // registers the conversation; no clock yet
                case CUSTOMER_MESSAGE -> {
                    if (c.firstCustomerAt < 0 && !c.closed) {
                        c.firstCustomerAt = e.timestamp();
                        pending.add(new Deadline(e.timestamp() + slaSeconds, e.conversationId()));
                    }
                }
                case TEAMMATE_REPLY -> {                       // replies before any customer message are outbound
                    if (c.awaitingFirstReply()) {
                        c.firstReplyAt = e.timestamp();
                        responseTimes.add(c.firstReplyAt - c.firstCustomerAt);
                        breached.remove(e.conversationId());
                    }
                }
                case CLOSED -> {
                    c.closed = true;
                    breached.remove(e.conversationId());
                }
            }
        }

        OptionalLong firstResponseSeconds(String conversationId) {
            Conversation c = conversations.get(conversationId);
            return (c == null || c.firstReplyAt < 0) ? OptionalLong.empty()
                    : OptionalLong.of(c.firstReplyAt - c.firstCustomerAt);
        }

        /** Conversations breaching at `now`, most overdue first. Amortised O(log n) per deadline ever added. */
        List<String> breachingAt(long now) {
            if (now < lastQuery) throw new IllegalArgumentException("time went backwards");
            lastQuery = now;
            while (!pending.isEmpty() && pending.peek().at() < now) {
                Deadline d = pending.poll();
                if (conversations.get(d.conversationId()).awaitingFirstReply()) breached.add(d.conversationId());
                // else: stale entry - replied or closed in time - lazily discarded
            }
            return new ArrayList<>(breached);
        }

        List<Long> responseTimes() { return Collections.unmodifiableList(responseTimes); }
    }
    // <<< sla-monitor

    // >>> sla-percentile
    /** Nearest-rank percentile: the smallest value with at least p% of the data at or below it. O(n log n). */
    static long percentile(List<Long> values, int p) {
        if (values.isEmpty()) throw new IllegalArgumentException("no data");
        if (p <= 0 || p > 100) throw new IllegalArgumentException("p must be in (0, 100]");
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int n = sorted.size();
        int rank = (int) (((long) p * n + 99) / 100);          // ceil(p * n / 100) in exact integer arithmetic
        return sorted.get(rank - 1);
    }

    /**
     * Streaming percentile with two heaps: `low` (max-heap) holds the smallest ceil(p*n/100) values,
     * `high` (min-heap) the rest. The answer is low.peek(). O(log n) per add, O(1) per query.
     */
    static final class StreamingPercentile {
        private final int p;
        private final PriorityQueue<Long> low = new PriorityQueue<>(Comparator.reverseOrder());
        private final PriorityQueue<Long> high = new PriorityQueue<>();

        StreamingPercentile(int p) {
            if (p <= 0 || p > 100) throw new IllegalArgumentException("p must be in (0, 100]");
            this.p = p;
        }

        void add(long x) {
            if (low.isEmpty() || x <= low.peek()) low.add(x);
            else high.add(x);
            long n = low.size() + high.size();
            int target = (int) ((p * n + 99) / 100);
            while (low.size() > target) high.add(low.poll());   // loops run at most once or twice per add
            while (low.size() < target) low.add(high.poll());
        }

        long get() {
            if (low.isEmpty()) throw new IllegalStateException("no data");
            return low.peek();
        }
    }
    // <<< sla-percentile

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static ConversationEvent ev(String id, EventType t, long ts) { return new ConversationEvent(id, t, ts); }

    static void scripted() {
        long m = 60;
        SlaMonitor mon = new SlaMonitor(5);                    // 5-minute SLA
        mon.onEvent(ev("c1", EventType.OPENED, 0));
        mon.onEvent(ev("c1", EventType.CUSTOMER_MESSAGE, 0));
        mon.onEvent(ev("c2", EventType.CUSTOMER_MESSAGE, 1 * m));     // implicit open
        mon.onEvent(ev("c3", EventType.OPENED, 1 * m));                // no customer message: no clock
        mon.onEvent(ev("c3", EventType.TEAMMATE_REPLY, 2 * m));        // outbound, not a response
        mon.onEvent(ev("c4", EventType.CUSTOMER_MESSAGE, 2 * m));
        check(mon.breachingAt(5 * m).isEmpty(), "at deadline is not a breach");
        check(mon.breachingAt(5 * m + 1).equals(List.of("c1")), "c1 breaches");
        mon.onEvent(ev("c2", EventType.TEAMMATE_REPLY, 6 * m));        // exactly on its deadline: met
        mon.onEvent(ev("c1", EventType.CUSTOMER_MESSAGE, 6 * m));      // second customer message: ignored
        check(mon.breachingAt(10 * m).equals(List.of("c1", "c4")), "c1,c4 " + mon.breachingAt(10 * m));
        mon.onEvent(ev("c1", EventType.TEAMMATE_REPLY, 11 * m));
        check(mon.breachingAt(11 * m).equals(List.of("c4")), "c1 answered");
        mon.onEvent(ev("c4", EventType.CLOSED, 12 * m));
        check(mon.breachingAt(12 * m).isEmpty(), "c4 closed");
        mon.onEvent(ev("c4", EventType.TEAMMATE_REPLY, 13 * m));       // after close: ignored
        check(mon.firstResponseSeconds("c1").equals(OptionalLong.of(11 * m)), "frt c1");
        check(mon.firstResponseSeconds("c2").equals(OptionalLong.of(5 * m)), "frt c2");
        check(mon.firstResponseSeconds("c3").isEmpty() && mon.firstResponseSeconds("c4").isEmpty(), "no frt");
        check(mon.firstResponseSeconds("nope").isEmpty(), "unknown");
        check(mon.responseTimes().equals(List.of(5 * m, 11 * m)), "times");
        boolean threw = false;
        try { mon.breachingAt(0); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "monotone queries");
        // Zero SLA: breaching one second after the customer message.
        SlaMonitor zero = new SlaMonitor(0);
        zero.onEvent(ev("z", EventType.CUSTOMER_MESSAGE, 100));
        check(zero.breachingAt(100).isEmpty() && zero.breachingAt(101).equals(List.of("z")), "zero SLA");
    }

    /** Every row of the "Examples" table in section 3.7 (SLA 5 min, times in seconds), asserted in order. */
    static void docExamples() {
        SlaMonitor mon = new SlaMonitor(5);
        mon.onEvent(ev("c1", EventType.OPENED, 0));                                            // 1
        mon.onEvent(ev("c1", EventType.CUSTOMER_MESSAGE, 0));                                  // 2
        mon.onEvent(ev("c2", EventType.CUSTOMER_MESSAGE, 60));                                 // 3
        mon.onEvent(ev("c3", EventType.OPENED, 60));                                           // 4
        mon.onEvent(ev("c3", EventType.TEAMMATE_REPLY, 120));
        check(mon.firstResponseSeconds("c3").equals(OptionalLong.empty()), "ex4");
        mon.onEvent(ev("c4", EventType.CUSTOMER_MESSAGE, 120));                                // 5
        check(mon.breachingAt(300).equals(List.of()), "ex6");                                  // 6
        check(mon.breachingAt(301).equals(List.of("c1")), "ex7");                              // 7
        mon.onEvent(ev("c2", EventType.TEAMMATE_REPLY, 360));                                  // 8
        check(mon.firstResponseSeconds("c2").equals(OptionalLong.of(300)), "ex8");
        mon.onEvent(ev("c1", EventType.CUSTOMER_MESSAGE, 360));                                // 9
        check(mon.breachingAt(600).equals(List.of("c1", "c4")), "ex10");                       // 10
        mon.onEvent(ev("c1", EventType.TEAMMATE_REPLY, 660));                                  // 11
        check(mon.firstResponseSeconds("c1").equals(OptionalLong.of(660)), "ex11");
        check(mon.breachingAt(660).equals(List.of("c4")), "ex12");                             // 12
        mon.onEvent(ev("c4", EventType.CLOSED, 720));                                          // 13
        check(mon.breachingAt(720).equals(List.of()), "ex13");
        check(mon.firstResponseSeconds("c4").equals(OptionalLong.empty()), "ex14");            // 14
        check(percentile(mon.responseTimes(), 50) == 300, "ex15 p50");                         // 15
        check(percentile(mon.responseTimes(), 90) == 660, "ex15 p90");
        boolean threw = false;                                                                 // 16
        try { mon.breachingAt(700); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "ex16");
    }

    static void testPercentiles() {
        List<Long> v = List.of(30L, 10L, 20L, 40L, 50L, 60L, 70L, 80L, 90L, 100L);
        check(percentile(v, 50) == 50, "p50");
        check(percentile(v, 90) == 90, "p90");
        check(percentile(v, 100) == 100, "p100");
        check(percentile(v, 1) == 10, "p1");
        check(percentile(List.of(7L), 90) == 7, "single");
        check(percentile(List.of(1L, 2L, 3L, 4L), 50) == 2, "even count p50 = lower middle");
        List<Long> hundred = new ArrayList<>();
        for (long i = 1; i <= 100; i++) hundred.add(i);
        check(percentile(hundred, 7) == 7, "p7 of 1..100 is 7 (floating-point ceil would give 8)");
        Random rnd = new Random(3);
        for (int trial = 0; trial < 300; trial++) {
            int p = 1 + rnd.nextInt(100);
            StreamingPercentile sp = new StreamingPercentile(p);
            List<Long> seen = new ArrayList<>();
            int n = 1 + rnd.nextInt(200);
            for (int i = 0; i < n; i++) {
                long x = rnd.nextInt(50) - 10;                        // duplicates and negatives
                sp.add(x);
                seen.add(x);
                check(sp.get() == percentile(seen, p), "streaming p" + p + " n=" + seen.size());
            }
        }
    }

    static void randomCrossCheck(long seed) {
        Random rnd = new Random(seed);
        long slaMin = rnd.nextInt(4);
        SlaMonitor mon = new SlaMonitor(slaMin);
        // Oracle state
        Map<String, long[]> st = new HashMap<>();          // id -> {firstCustomer, firstReply, closed}
        long now = 0;
        for (int step = 0; step < 1500; step++) {
            now += rnd.nextInt(90);
            String id = "c" + rnd.nextInt(30);
            if (rnd.nextInt(4) == 0) {
                List<String> got = mon.breachingAt(now);
                List<String[]> exp = new ArrayList<>();
                for (Map.Entry<String, long[]> e : st.entrySet()) {
                    long[] s = e.getValue();
                    if (s[0] >= 0 && s[1] < 0 && s[2] == 0 && s[0] + slaMin * 60 < now) {
                        exp.add(new String[] {Long.toString(s[0] + slaMin * 60), e.getKey()});
                    }
                }
                exp.sort(Comparator.<String[]>comparingLong(a -> Long.parseLong(a[0])).thenComparing(a -> a[1]));
                List<String> expIds = new ArrayList<>();
                for (String[] a : exp) expIds.add(a[1]);
                check(got.equals(expIds), "breach seed " + seed + " " + got + " vs " + expIds);
                continue;
            }
            EventType t = EventType.values()[rnd.nextInt(4)];
            mon.onEvent(ev(id, t, now));
            long[] s = st.computeIfAbsent(id, k -> new long[] {-1, -1, 0});
            switch (t) {
                case CUSTOMER_MESSAGE -> { if (s[0] < 0 && s[2] == 0) s[0] = now; }
                case TEAMMATE_REPLY -> { if (s[0] >= 0 && s[1] < 0 && s[2] == 0) s[1] = now; }
                case CLOSED -> s[2] = 1;
                default -> { }
            }
        }
        for (Map.Entry<String, long[]> e : st.entrySet()) {
            long[] s = e.getValue();
            OptionalLong exp = s[1] >= 0 ? OptionalLong.of(s[1] - s[0]) : OptionalLong.empty();
            check(mon.firstResponseSeconds(e.getKey()).equals(exp), "frt seed " + seed);
        }
    }

    public static void main(String[] args) {
        docExamples();
        scripted();
        testPercentiles();
        for (long seed = 1; seed <= 200; seed++) randomCrossCheck(seed);
        System.out.println("Day09_SlaMonitor: all tests passed");
    }
}
