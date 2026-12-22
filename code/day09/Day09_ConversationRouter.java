import java.util.*;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;

/**
 * 3.1 Conversation routing / load balancer.
 * v1 ScanRouter: O(A) scan per assignment (also the test oracle).
 * v2 TreeRouter: TreeSet of available agents keyed by (load, lastAssigned, id), O(log A) per assignment.
 */
public class Day09_ConversationRouter {

    // >>> router-api
    /** Public API, written first. Both versions implement it, which also makes cross-checking trivial. */
    interface Router {
        void addAgent(String agentId, int capacity);      // R1: agent joins online with load 0
        Optional<String> route(String conversationId);    // R2/R3: assigned agent, or empty if queued
        void close(String conversationId);                // R4: frees capacity (or abandons the queue)
        void setOnline(String agentId, boolean online);   // R5: offline agent's conversations are re-queued at the FRONT
        Optional<String> agentOf(String conversationId);  // R6: current assignment
        List<String> waiting();                           // R6: queue snapshot, head first
        int loadOf(String agentId);                       // R6
    }
    // <<< router-api

    // >>> router-v1
    /** v1: obviously correct, O(A) scan per assignment. Ship this first; it becomes the oracle for v2. */
    static final class ScanRouter implements Router {
        private static final class Agent {
            final String id;
            final int capacity;
            long lastAssigned;                                 // logical time of the most recent assignment
            boolean online = true;
            final LinkedHashSet<String> open = new LinkedHashSet<>();   // assignment order
            Agent(String id, int capacity) { this.id = id; this.capacity = capacity; }
            boolean hasRoom() { return online && open.size() < capacity; }
        }

        private final Map<String, Agent> agents = new LinkedHashMap<>();
        private final Map<String, Agent> assignment = new HashMap<>();  // conversation -> agent
        private final Deque<String> queue = new ArrayDeque<>();        // FIFO; head = next to serve
        private long clock = 0;                                         // logical clock: deterministic tie-breaks

        @Override public void addAgent(String agentId, int capacity) {
            if (capacity < 0) throw new IllegalArgumentException("capacity < 0");
            if (agents.putIfAbsent(agentId, new Agent(agentId, capacity)) != null)
                throw new IllegalArgumentException("duplicate agent " + agentId);
            drainQueue();                                      // a new agent can take waiting conversations
        }

        @Override public Optional<String> route(String conversationId) {
            if (assignment.containsKey(conversationId) || queue.contains(conversationId))
                throw new IllegalArgumentException("duplicate conversation " + conversationId);
            Agent best = bestAvailable();
            if (best == null) {
                queue.addLast(conversationId);
                return Optional.empty();
            }
            assign(conversationId, best);
            return Optional.of(best.id);
        }

        @Override public void close(String conversationId) {
            Agent a = assignment.remove(conversationId);
            if (a == null) {                                   // customer abandoned while waiting (or unknown id)
                queue.remove(conversationId);                  // O(Q) in v1
                return;
            }
            a.open.remove(conversationId);
            drainQueue();
        }

        @Override public void setOnline(String agentId, boolean online) {
            Agent a = requireAgent(agentId);
            if (a.online == online) return;
            a.online = online;
            if (!online) {
                List<String> orphans = new ArrayList<>(a.open);
                a.open.clear();
                for (String c : orphans) assignment.remove(c);
                for (int i = orphans.size() - 1; i >= 0; i--) queue.addFirst(orphans.get(i)); // keep their order
            }
            drainQueue();                                      // re-home orphans now if anyone has room
        }

        @Override public Optional<String> agentOf(String conversationId) {
            Agent a = assignment.get(conversationId);
            return a == null ? Optional.empty() : Optional.of(a.id);
        }

        @Override public List<String> waiting() { return new ArrayList<>(queue); }

        @Override public int loadOf(String agentId) { return requireAgent(agentId).open.size(); }

        private Agent bestAvailable() {
            Agent best = null;
            for (Agent a : agents.values()) {
                if (a.hasRoom() && (best == null || better(a, best))) best = a;
            }
            return best;
        }

        /** Least loaded; then longest since last assignment; then smallest id. */
        private static boolean better(Agent x, Agent y) {
            if (x.open.size() != y.open.size()) return x.open.size() < y.open.size();
            if (x.lastAssigned != y.lastAssigned) return x.lastAssigned < y.lastAssigned;
            return x.id.compareTo(y.id) < 0;
        }

        private void assign(String conversationId, Agent a) {
            a.open.add(conversationId);
            a.lastAssigned = ++clock;
            assignment.put(conversationId, a);
        }

        private void drainQueue() {
            while (!queue.isEmpty()) {
                Agent best = bestAvailable();
                if (best == null) return;
                assign(queue.pollFirst(), best);
            }
        }

        private Agent requireAgent(String id) {
            Agent a = agents.get(id);
            if (a == null) throw new NoSuchElementException("unknown agent " + id);
            return a;
        }
    }
    // <<< router-v1

    // >>> router-v2
    /** v2: TreeSet of agents that can take work, ordered by (load, lastAssigned, id). O(log A) per assignment. */
    static final class TreeRouter implements Router {
        private static final class Agent {
            final String id;
            final int capacity;
            int load;                                          // part of the sort key: never change while in the set
            long lastAssigned;                                 // part of the sort key
            boolean online = true;
            final LinkedHashSet<String> open = new LinkedHashSet<>();
            Agent(String id, int capacity) { this.id = id; this.capacity = capacity; }
            boolean hasRoom() { return online && load < capacity; }
        }

        private static final Comparator<Agent> PRIORITY = Comparator
                .<Agent>comparingInt(a -> a.load)
                .thenComparingLong(a -> a.lastAssigned)
                .thenComparing(a -> a.id);                     // ids unique => compare()==0 only for the same agent

        private final Map<String, Agent> agents = new HashMap<>();
        private final TreeSet<Agent> available = new TreeSet<>(PRIORITY);   // invariant: exactly the agents with hasRoom()
        private final Map<String, Agent> assignment = new HashMap<>();
        // Queue as seq -> conversation. Back inserts use increasing seqs, front inserts decreasing ones,
        // so both ends AND removal of an abandoned conversation are O(log Q).
        private final TreeMap<Long, String> queue = new TreeMap<>();
        private final Map<String, Long> queuedSeq = new HashMap<>();
        private long frontSeq = 0, backSeq = 0;
        private long clock = 0;

        @Override public void addAgent(String agentId, int capacity) {
            if (capacity < 0) throw new IllegalArgumentException("capacity < 0");
            if (agents.containsKey(agentId)) throw new IllegalArgumentException("duplicate agent " + agentId);
            Agent a = new Agent(agentId, capacity);
            agents.put(agentId, a);
            if (a.hasRoom()) available.add(a);
            drainQueue();
        }

        @Override public Optional<String> route(String conversationId) {
            if (assignment.containsKey(conversationId) || queuedSeq.containsKey(conversationId))
                throw new IllegalArgumentException("duplicate conversation " + conversationId);
            if (available.isEmpty()) {
                enqueueBack(conversationId);
                return Optional.empty();
            }
            Agent best = available.first();
            assign(conversationId, best);
            return Optional.of(best.id);
        }

        @Override public void close(String conversationId) {
            Agent a = assignment.remove(conversationId);
            if (a == null) {                                   // abandoned while waiting (or unknown): O(log Q)
                Long seq = queuedSeq.remove(conversationId);
                if (seq != null) queue.remove(seq);
                return;
            }
            a.open.remove(conversationId);
            update(a, x -> x.load--);
            drainQueue();
        }

        @Override public void setOnline(String agentId, boolean online) {
            Agent a = requireAgent(agentId);
            if (a.online == online) return;
            if (online) {
                update(a, x -> x.online = true);
            } else {
                List<String> orphans = new ArrayList<>(a.open);
                update(a, x -> { x.online = false; x.load = 0; x.open.clear(); });
                for (String c : orphans) assignment.remove(c);
                for (int i = orphans.size() - 1; i >= 0; i--) enqueueFront(orphans.get(i));
            }
            drainQueue();
        }

        @Override public Optional<String> agentOf(String conversationId) {
            Agent a = assignment.get(conversationId);
            return a == null ? Optional.empty() : Optional.of(a.id);
        }

        @Override public List<String> waiting() { return new ArrayList<>(queue.values()); }

        @Override public int loadOf(String agentId) { return requireAgent(agentId).load; }

        /**
         * The ONLY way to change a sort-key field. TreeSet.remove searches the tree using the
         * comparator, so it must run while the agent still has its OLD key; then mutate; then re-insert.
         */
        private void update(Agent a, Consumer<Agent> change) {
            available.remove(a);
            change.accept(a);
            if (a.hasRoom()) available.add(a);
        }

        private void assign(String conversationId, Agent a) {
            a.open.add(conversationId);
            update(a, x -> { x.load++; x.lastAssigned = ++clock; });
            assignment.put(conversationId, a);
        }

        private void drainQueue() {
            while (!queue.isEmpty() && !available.isEmpty()) {
                String next = queue.pollFirstEntry().getValue();
                queuedSeq.remove(next);
                assign(next, available.first());
            }
        }

        private void enqueueBack(String c) { long s = backSeq++; queue.put(s, c); queuedSeq.put(c, s); }

        private void enqueueFront(String c) { long s = --frontSeq; queue.put(s, c); queuedSeq.put(c, s); }

        private Agent requireAgent(String id) {
            Agent a = agents.get(id);
            if (a == null) throw new NoSuchElementException("unknown agent " + id);
            return a;
        }
    }
    // <<< router-v2

    // >>> router-sync
    /**
     * Thread-safe wrapper. Every operation touches several structures (agents, TreeSet, queue, assignment
     * map) that must change together, so per-structure concurrent collections are not enough: one lock
     * around each whole operation. Adequate for thousands of ops/sec per workspace; beyond that,
     * shard by workspace (each shard single-threaded) rather than making the lock finer.
     */
    static final class SynchronizedRouter implements Router {
        private final Router delegate;
        private final ReentrantLock lock = new ReentrantLock();

        SynchronizedRouter(Router delegate) { this.delegate = delegate; }

        @Override public void addAgent(String agentId, int capacity) {
            lock.lock();
            try { delegate.addAgent(agentId, capacity); } finally { lock.unlock(); }
        }
        @Override public Optional<String> route(String conversationId) {
            lock.lock();
            try { return delegate.route(conversationId); } finally { lock.unlock(); }
        }
        @Override public void close(String conversationId) {
            lock.lock();
            try { delegate.close(conversationId); } finally { lock.unlock(); }
        }
        @Override public void setOnline(String agentId, boolean online) {
            lock.lock();
            try { delegate.setOnline(agentId, online); } finally { lock.unlock(); }
        }
        @Override public Optional<String> agentOf(String conversationId) {
            lock.lock();
            try { return delegate.agentOf(conversationId); } finally { lock.unlock(); }
        }
        @Override public List<String> waiting() {
            lock.lock();
            try { return delegate.waiting(); } finally { lock.unlock(); }
        }
        @Override public int loadOf(String agentId) {
            lock.lock();
            try { return delegate.loadOf(agentId); } finally { lock.unlock(); }
        }
    }
    // <<< router-sync

    // >>> router-utilisation
    /** Follow-up: rank by utilisation load/capacity. Cross-multiply in long: no division, no rounding. */
    record AgentLoad(String id, int load, int capacity) {}

    static final Comparator<AgentLoad> BY_UTILISATION = (a, b) -> {
        int c = Long.compare((long) a.load() * b.capacity(), (long) b.load() * a.capacity());
        return c != 0 ? c : a.id().compareTo(b.id());
    };
    // <<< router-utilisation

    // >>> router-bug
    /** What goes wrong if a sort key is mutated while the element sits inside a TreeSet. */
    static List<String> mutationBugDemo() {
        final class Box {
            final String id;
            int load;
            Box(String id, int load) { this.id = id; this.load = load; }
        }
        TreeSet<Box> set = new TreeSet<>(Comparator.<Box>comparingInt(b -> b.load).thenComparing(b -> b.id));
        Box a = new Box("a", 0), b = new Box("b", 1), c = new Box("c", 2);
        set.addAll(List.of(a, b, c));                     // tree: b at the root, a left, c right
        a.load = 5;                                       // BUG: key changed in place; node still sits far left
        return List.of(
                "contains(a)=" + set.contains(a),         // false: 5 > 1 -> go right, 5 > 2 -> go right, miss
                "remove(a)=" + set.remove(a),             // false: the stale node can no longer be removed
                "first()=" + set.first().id);             // "a": still reported as the least loaded agent
    }
    // <<< router-bug

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static void scripted(Router r, String name) {
        r.addAgent("alice", 2);
        r.addAgent("bob", 1);
        // Everyone at load 0, lastAssigned 0 -> id tie-break: alice.
        check(r.route("c1").equals(Optional.of("alice")), name + " c1");
        // alice load 1, bob load 0 -> bob.
        check(r.route("c2").equals(Optional.of("bob")), name + " c2");
        // bob full; alice is only one with room.
        check(r.route("c3").equals(Optional.of("alice")), name + " c3");
        // Everyone full -> queue.
        check(r.route("c4").isEmpty(), name + " c4 queued");
        check(r.route("c5").isEmpty(), name + " c5 queued");
        check(r.waiting().equals(List.of("c4", "c5")), name + " queue " + r.waiting());
        // Closing c2 frees bob, who pulls c4 (FIFO).
        r.close("c2");
        check(r.agentOf("c4").equals(Optional.of("bob")), name + " c4 -> bob");
        check(r.waiting().equals(List.of("c5")), name + " queue after close");
        // Customer c5 abandons.
        r.close("c5");
        check(r.waiting().isEmpty(), name + " abandon");
        // alice goes offline: c1, c3 re-queued at front in their order; bob is full so they wait.
        r.route("c6");                                         // queued behind
        r.setOnline("alice", false);
        check(r.waiting().equals(List.of("c1", "c3", "c6")), name + " requeue front " + r.waiting());
        check(r.agentOf("c1").isEmpty(), name + " c1 unassigned");
        check(r.loadOf("alice") == 0, name + " alice load 0");
        // New agent carol cap 2 takes c1, c3.
        r.addAgent("carol", 2);
        check(r.agentOf("c1").equals(Optional.of("carol")) && r.agentOf("c3").equals(Optional.of("carol")), name + " carol");
        check(r.waiting().equals(List.of("c6")), name + " c6 waits");
        // alice back online: takes c6.
        r.setOnline("alice", true);
        check(r.agentOf("c6").equals(Optional.of("alice")), name + " alice takes c6");
        // Tie-break by longest idle: close c6 (alice load 0) and c4 (bob load 0). alice was assigned
        // more recently (c6) than bob (c4), so bob is "longer idle" and wins.
        r.close("c6");
        r.close("c4");
        check(r.route("c7").equals(Optional.of("bob")), name + " idle tie-break");
        check(r.route("c8").equals(Optional.of("alice")), name + " next alice");
        // Capacity-0 agent never receives work.
        r.addAgent("zed", 0);
        check(r.loadOf("zed") == 0, name + " zed");
        // Duplicate conversation rejected.
        boolean threw = false;
        try { r.route("c7"); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, name + " duplicate rejected");
        // No agents at all -> queue.
        Router empty = name.equals("v1") ? new ScanRouter() : new TreeRouter();
        check(empty.route("x").isEmpty() && empty.waiting().equals(List.of("x")), name + " empty");
    }

    static void randomCrossCheck(long seed) {
        Random rnd = new Random(seed);
        Router ref = new ScanRouter(), fast = new TreeRouter();
        List<String> agentIds = new ArrayList<>();
        List<String> convs = new ArrayList<>();
        int nextConv = 0;
        for (int step = 0; step < 3000; step++) {
            int op = rnd.nextInt(100);
            if (op < 5 && agentIds.size() < 6) {
                String id = "a" + agentIds.size();
                int cap = rnd.nextInt(4);
                ref.addAgent(id, cap);
                fast.addAgent(id, cap);
                agentIds.add(id);
            } else if (op < 50) {
                String c = "c" + nextConv++;
                convs.add(c);
                check(ref.route(c).equals(fast.route(c)), "route " + c + " seed " + seed);
            } else if (op < 85 && !convs.isEmpty()) {
                String c = convs.remove(rnd.nextInt(convs.size()));
                ref.close(c);
                fast.close(c);
            } else if (!agentIds.isEmpty()) {
                String a = agentIds.get(rnd.nextInt(agentIds.size()));
                boolean on = rnd.nextBoolean();
                ref.setOnline(a, on);
                fast.setOnline(a, on);
            }
            check(ref.waiting().equals(fast.waiting()), "queue step " + step + " seed " + seed);
            for (String a : agentIds) check(ref.loadOf(a) == fast.loadOf(a), "load " + a);
            for (String c : convs) check(ref.agentOf(c).equals(fast.agentOf(c)), "agentOf " + c);
        }
    }

    static void testConcurrentAndUtilisation() throws InterruptedException {
        Router r = new SynchronizedRouter(new TreeRouter());
        for (int i = 0; i < 4; i++) r.addAgent("a" + i, 5);
        int threads = 8;
        Thread[] ts = new Thread[threads];
        for (int t = 0; t < threads; t++) {
            final int id = t;
            ts[t] = new Thread(() -> {
                for (int i = 0; i < 500; i++) {
                    String c = "t" + id + "-" + i;
                    r.route(c);
                    if (i % 2 == 0) r.close(c);
                }
            });
            ts[t].start();
        }
        for (Thread t : ts) t.join();
        int total = 0;
        for (int i = 0; i < 4; i++) { total += r.loadOf("a" + i); check(r.loadOf("a" + i) == 5, "full"); }
        // 8 threads x 250 conversations left open = 2000; 20 assigned, the rest queued.
        check(total + r.waiting().size() == 2000, "conservation " + total + " " + r.waiting().size());
        List<AgentLoad> l = new ArrayList<>(List.of(new AgentLoad("x", 2, 4), new AgentLoad("y", 1, 3),
                new AgentLoad("z", 1, 2), new AgentLoad("w", 0, 1)));
        l.sort(BY_UTILISATION);
        check(l.get(0).id().equals("w") && l.get(1).id().equals("y") && l.get(2).id().equals("x")
                && l.get(3).id().equals("z"), "utilisation order " + l);
    }

    /** Every row of the "Examples" table in section 3.1, asserted in order. */
    static void docExamples(Router r, String name) {
        r.addAgent("alice", 2);                                                     // 1
        r.addAgent("bob", 1);                                                       // 2
        check(r.route("c1").equals(Optional.of("alice")), name + " ex3");           // 3
        check(r.route("c2").equals(Optional.of("bob")), name + " ex4");             // 4
        check(r.route("c3").equals(Optional.of("alice")), name + " ex5");           // 5
        check(r.route("c4").equals(Optional.empty()), name + " ex6");               // 6
        check(r.route("c5").equals(Optional.empty()), name + " ex7");               // 7
        check(r.waiting().equals(List.of("c4", "c5")), name + " ex8");              // 8
        r.close("c2");                                                              // 9
        check(r.agentOf("c4").equals(Optional.of("bob")), name + " ex10");          // 10
        check(r.waiting().equals(List.of("c5")), name + " ex11");                   // 11
        r.close("c5");                                                              // 12
        check(r.waiting().equals(List.of()), name + " ex13");                       // 13
        check(r.route("c6").equals(Optional.empty()), name + " ex14");              // 14
        r.setOnline("alice", false);                                                // 15
        check(r.waiting().equals(List.of("c1", "c3", "c6")), name + " ex16 " + r.waiting());   // 16
        check(r.loadOf("alice") == 0 && r.agentOf("c1").equals(Optional.empty()), name + " ex17"); // 17
        boolean threw = false;                                                      // 18
        try { r.route("c4"); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, name + " ex18 duplicate");
    }

    public static void main(String[] args) throws InterruptedException {
        docExamples(new ScanRouter(), "v1");
        docExamples(new TreeRouter(), "v2");
        check(mutationBugDemo().equals(List.of("contains(a)=false", "remove(a)=false", "first()=a")),
                "bug demo " + mutationBugDemo());
        scripted(new ScanRouter(), "v1");
        scripted(new TreeRouter(), "v2");
        for (long seed = 1; seed <= 40; seed++) randomCrossCheck(seed);
        testConcurrentAndUtilisation();
        System.out.println("Day09_ConversationRouter: all tests passed");
    }
}
