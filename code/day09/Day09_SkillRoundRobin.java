import java.util.*;

/** Practice P1: round-robin inbox assignment restricted to agents who have ALL required skills. */
public class Day09_SkillRoundRobin {

    // >>> p1-skills
    /**
     * One global ring of agents in join order and one cursor. assign() scans the ring starting at the
     * cursor and picks the first agent whose skills contain all required ones; the cursor then moves just
     * past that agent. O(A * R) per assignment (A agents, R required skills; HashSet.contains is O(1)).
     */
    static final class SkillRoundRobin {
        private final List<String> ring = new ArrayList<>();
        private final Map<String, Set<String>> skillsByAgent = new HashMap<>();
        private int cursor = 0;                                // index where the next scan starts

        void addAgent(String agentId, Set<String> skills) {
            if (skillsByAgent.containsKey(agentId)) throw new IllegalArgumentException("duplicate " + agentId);
            skillsByAgent.put(agentId, new HashSet<>(skills));
            ring.add(agentId);                                 // joins at the end of the ring
        }

        void removeAgent(String agentId) {
            if (skillsByAgent.remove(agentId) == null) return;
            int idx = ring.indexOf(agentId);
            ring.remove(idx);
            if (idx < cursor) cursor--;                        // keep pointing at the same "next" agent
            if (cursor >= ring.size()) cursor = 0;
        }

        Optional<String> assign(Set<String> requiredSkills) {
            int n = ring.size();
            for (int step = 0; step < n; step++) {
                int idx = (cursor + step) % n;
                String agent = ring.get(idx);
                if (skillsByAgent.get(agent).containsAll(requiredSkills)) {
                    cursor = (idx + 1) % n;
                    return Optional.of(agent);
                }
            }
            return Optional.empty();                           // nobody qualifies: caller queues or escalates
        }
    }
    // <<< p1-skills

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    /** Oracle: remembers WHICH agent should be examined first next time (by id, not by index). */
    static final class NextIdOracle {
        final List<String> order = new ArrayList<>();
        final Map<String, Set<String>> skills = new HashMap<>();
        String next = null;                                    // null = start from the beginning
        void add(String a, Set<String> s) { skills.put(a, s); order.add(a); }
        String after(String a) {
            int i = order.indexOf(a);
            return order.get((i + 1) % order.size());
        }
        void remove(String a) {
            if (a.equals(next)) next = order.size() == 1 ? null : after(a);
            skills.remove(a);
            order.remove(a);
        }
        Optional<String> assign(Set<String> req) {
            if (order.isEmpty()) return Optional.empty();
            int start = next == null ? 0 : order.indexOf(next);
            for (int k = 0; k < order.size(); k++) {
                String a = order.get((start + k) % order.size());
                if (skills.get(a).containsAll(req)) {
                    next = after(a);
                    return Optional.of(a);
                }
            }
            return Optional.empty();
        }
    }

    static void scripted() {
        SkillRoundRobin r = new SkillRoundRobin();
        r.addAgent("ann", Set.of("billing", "french"));
        r.addAgent("ben", Set.of("billing"));
        r.addAgent("cai", Set.of("tech", "french"));
        check(r.assign(Set.of("billing")).equals(Optional.of("ann")), "1");
        check(r.assign(Set.of("billing")).equals(Optional.of("ben")), "2");
        check(r.assign(Set.of("billing")).equals(Optional.of("ann")), "3 wraps, skips cai");
        check(r.assign(Set.of("french")).equals(Optional.of("cai")), "4 continues after ann");
        check(r.assign(Set.of()).equals(Optional.of("ann")), "5 no requirements: anyone");
        check(r.assign(Set.of("billing", "tech")).isEmpty(), "6 nobody");
        check(r.assign(Set.of("french")).equals(Optional.of("cai")), "7");
        r.removeAgent("ann");
        check(r.assign(Set.of("billing")).equals(Optional.of("ben")), "8 after removal");
        check(new SkillRoundRobin().assign(Set.of()).isEmpty(), "empty ring");
    }

    static void randomCrossCheck(long seed) {
        Random rnd = new Random(seed);
        SkillRoundRobin r = new SkillRoundRobin();
        NextIdOracle o = new NextIdOracle();
        String[] skillPool = {"s0", "s1", "s2"};
        int nextId = 0;
        List<String> live = new ArrayList<>();
        for (int step = 0; step < 2000; step++) {
            int op = rnd.nextInt(10);
            if (op == 0 || live.isEmpty()) {
                Set<String> s = new HashSet<>();
                for (String sk : skillPool) if (rnd.nextBoolean()) s.add(sk);
                String id = "a" + nextId++;
                r.addAgent(id, s);
                o.add(id, s);
                live.add(id);
            } else if (op == 1) {
                String id = live.remove(rnd.nextInt(live.size()));
                r.removeAgent(id);
                o.remove(id);
            } else {
                Set<String> req = new HashSet<>();
                for (String sk : skillPool) if (rnd.nextInt(3) == 0) req.add(sk);
                check(r.assign(req).equals(o.assign(req)), "seed " + seed + " step " + step);
            }
        }
    }

    /** Every row of the "Examples" table for P1, asserted in order. */
    static void docExamples() {
        SkillRoundRobin rr = new SkillRoundRobin();
        rr.addAgent("a", Set.of("billing"));                                                  // 1
        rr.addAgent("b", Set.of("billing", "french"));                                        // 2
        rr.addAgent("c", Set.of("french"));                                                   // 3
        check(rr.assign(Set.of("billing")).equals(Optional.of("a")), "ex4");                  // 4
        check(rr.assign(Set.of("billing")).equals(Optional.of("b")), "ex5");                  // 5
        check(rr.assign(Set.of("billing")).equals(Optional.of("a")), "ex6");                  // 6
        check(rr.assign(Set.of("billing", "french")).equals(Optional.of("b")), "ex7");        // 7
        check(rr.assign(Set.of()).equals(Optional.of("c")), "ex8");                           // 8
        check(rr.assign(Set.of("german")).equals(Optional.empty()), "ex9");                   // 9
        check(rr.assign(Set.of()).equals(Optional.of("a")), "ex10");                          // 10
        rr.removeAgent("a");                                                                  // 11
        check(rr.assign(Set.of("french")).equals(Optional.of("b")), "ex12");                  // 12
        rr.removeAgent("b");                                                                  // 13
        check(rr.assign(Set.of("french")).equals(Optional.of("c")), "ex14");                  // 14
        rr.removeAgent("zzz");                                                                // 15
        check(rr.assign(Set.of()).equals(Optional.of("c")), "ex15");
        check(new SkillRoundRobin().assign(Set.of()).equals(Optional.empty()), "ex16");       // 16
    }

    public static void main(String[] args) {
        docExamples();
        scripted();
        for (long seed = 1; seed <= 200; seed++) randomCrossCheck(seed);
        System.out.println("Day09_SkillRoundRobin: all tests passed");
    }
}
