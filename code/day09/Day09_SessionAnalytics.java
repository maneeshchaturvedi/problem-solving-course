import java.util.*;

/** 3.6 Session analytics: 30-minute sessions, per-user stats, top 3-page journeys (LC 1152-like). */
public class Day09_SessionAnalytics {

    // >>> sessions-model
    record Event(String userId, long timestamp, String page) {}              // timestamp in epoch seconds

    record UserStats(String userId, int sessions, double avgSessionSeconds) {}

    record Path3(String first, String second, String third) {
        static final Comparator<Path3> LEXICOGRAPHIC = Comparator.comparing(Path3::first)
                .thenComparing(Path3::second).thenComparing(Path3::third);
        @Override public String toString() { return first + ">" + second + ">" + third; }
    }

    record PathCount(Path3 path, int users) {}

    static final long SESSION_GAP_SECONDS = 30 * 60;
    // <<< sessions-model

    // >>> sessions-core
    /**
     * Groups events per user, sorts each user's events by time (stable: equal timestamps keep arrival
     * order), and cuts a new session whenever the gap to the previous event is > gapSeconds.
     */
    static Map<String, List<List<Event>>> sessionize(List<Event> events, long gapSeconds) {
        Map<String, List<Event>> byUser = new TreeMap<>();                  // sorted users: deterministic output
        for (Event e : events) byUser.computeIfAbsent(e.userId(), k -> new ArrayList<>()).add(e);
        Map<String, List<List<Event>>> sessionsByUser = new TreeMap<>();
        for (Map.Entry<String, List<Event>> entry : byUser.entrySet()) {
            List<Event> userEvents = entry.getValue();
            userEvents.sort(Comparator.comparingLong(Event::timestamp));      // List.sort is stable
            List<List<Event>> sessions = new ArrayList<>();
            List<Event> current = null;
            for (Event e : userEvents) {
                if (current == null || e.timestamp() - current.get(current.size() - 1).timestamp() > gapSeconds) {
                    current = new ArrayList<>();
                    sessions.add(current);
                }
                current.add(e);
            }
            sessionsByUser.put(entry.getKey(), sessions);
        }
        return sessionsByUser;
    }

    /** Session duration = last event - first event (a single-event session lasts 0 s). */
    static List<UserStats> userStats(Map<String, List<List<Event>>> sessionsByUser) {
        List<UserStats> stats = new ArrayList<>();
        for (Map.Entry<String, List<List<Event>>> entry : sessionsByUser.entrySet()) {
            long totalSeconds = 0;
            for (List<Event> s : entry.getValue()) {
                totalSeconds += s.get(s.size() - 1).timestamp() - s.get(0).timestamp();
            }
            int n = entry.getValue().size();
            stats.add(new UserStats(entry.getKey(), n, (double) totalSeconds / n));
        }
        return stats;
    }

    /**
     * Top-k contiguous 3-page journeys inside a session, counted by DISTINCT users (a user who repeats a
     * journey counts once). Ties: more users first, then lexicographic path. Min-heap of size k.
     */
    static List<PathCount> topJourneys(Map<String, List<List<Event>>> sessionsByUser, int k) {
        Map<Path3, Integer> usersPerPath = new HashMap<>();
        for (List<List<Event>> sessions : sessionsByUser.values()) {
            Set<Path3> seenByThisUser = new HashSet<>();
            for (List<Event> s : sessions) {
                for (int i = 0; i + 2 < s.size(); i++) {
                    seenByThisUser.add(new Path3(s.get(i).page(), s.get(i + 1).page(), s.get(i + 2).page()));
                }
            }
            for (Path3 p : seenByThisUser) usersPerPath.merge(p, 1, Integer::sum);
        }
        Comparator<PathCount> best = Comparator.comparingInt(PathCount::users).reversed()
                .thenComparing(PathCount::path, Path3.LEXICOGRAPHIC);
        PriorityQueue<PathCount> heap = new PriorityQueue<>(best.reversed());     // worst of the kept k on top
        for (Map.Entry<Path3, Integer> e : usersPerPath.entrySet()) {
            heap.add(new PathCount(e.getKey(), e.getValue()));
            if (heap.size() > k) heap.poll();
        }
        List<PathCount> result = new ArrayList<>(heap);
        result.sort(best);
        return result;
    }
    // <<< sessions-core

    // >>> sessions-lc1152
    /**
     * LeetCode 1152 as literally stated: a pattern is ANY 3 pages a user visited in time order (not necessarily
     * adjacent, no sessions). Score = number of distinct users; tie -> lexicographically smallest.
     * O(sum of n_u^3) - fine for inputs of up to 50 visits, which is why the product version uses sessions.
     */
    static List<String> mostVisitedPattern(String[] username, int[] timestamp, String[] website) {
        Integer[] order = new Integer[username.length];
        for (int i = 0; i < order.length; i++) order[i] = i;
        Arrays.sort(order, Comparator.comparingInt(i -> timestamp[i]));
        Map<String, List<String>> visits = new HashMap<>();
        for (int i : order) visits.computeIfAbsent(username[i], k -> new ArrayList<>()).add(website[i]);
        Map<Path3, Integer> score = new HashMap<>();
        for (List<String> pages : visits.values()) {
            Set<Path3> seen = new HashSet<>();
            int n = pages.size();
            for (int a = 0; a < n; a++)
                for (int b = a + 1; b < n; b++)
                    for (int c = b + 1; c < n; c++) seen.add(new Path3(pages.get(a), pages.get(b), pages.get(c)));
            for (Path3 p : seen) score.merge(p, 1, Integer::sum);
        }
        Path3 best = null;
        for (Map.Entry<Path3, Integer> e : score.entrySet()) {
            if (best == null || e.getValue() > score.get(best)
                    || (e.getValue().equals(score.get(best)) && Path3.LEXICOGRAPHIC.compare(e.getKey(), best) < 0)) {
                best = e.getKey();
            }
        }
        return best == null ? List.of() : List.of(best.first(), best.second(), best.third());
    }
    // <<< sessions-lc1152

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static void scripted() {
        long m = 60;
        List<Event> events = List.of(
            new Event("u2", 0, "home"),
            new Event("u1", 10 * m, "pricing"),          // out of order on purpose
            new Event("u1", 0, "home"),
            new Event("u1", 5 * m, "features"),
            new Event("u1", 40 * m, "signup"),           // gap 30 min exactly from 10m -> same session
            new Event("u1", 71 * m, "home"),             // gap 31 min -> new session
            new Event("u2", 20 * m, "features"),
            new Event("u2", 25 * m, "pricing"),
            new Event("u2", 26 * m, "signup"),
            new Event("u3", 100, "docs")
        );
        Map<String, List<List<Event>>> s = sessionize(events, SESSION_GAP_SECONDS);
        check(s.get("u1").size() == 2 && s.get("u1").get(0).size() == 4, "u1 sessions");
        List<UserStats> stats = userStats(s);
        check(stats.equals(List.of(
                new UserStats("u1", 2, (40 * m + 0) / 2.0),
                new UserStats("u2", 1, 26 * m),
                new UserStats("u3", 1, 0))), "stats " + stats);
        List<PathCount> top = topJourneys(s, 3);
        // u1: home>features>pricing, features>pricing>signup ; u2: home>features>pricing, features>pricing>signup
        check(top.toString().equals("[PathCount[path=features>pricing>signup, users=2], "
                + "PathCount[path=home>features>pricing, users=2]]"), "top " + top);
        check(topJourneys(sessionize(List.of(), SESSION_GAP_SECONDS), 3).isEmpty(), "empty");
        check(userStats(sessionize(List.of(), SESSION_GAP_SECONDS)).isEmpty(), "empty stats");
        // Same user repeating a journey counts once; ties broken lexicographically.
        List<Event> rep = new ArrayList<>();
        String[] pages = {"a", "b", "c", "a", "b", "c"};
        for (int i = 0; i < pages.length; i++) rep.add(new Event("x", i, pages[i]));
        List<PathCount> t2 = topJourneys(sessionize(rep, SESSION_GAP_SECONDS), 2);
        check(t2.toString().equals("[PathCount[path=a>b>c, users=1], PathCount[path=b>c>a, users=1]]"), "rep " + t2);
        // Same timestamp: arrival order kept.
        List<Event> tie = List.of(new Event("y", 5, "p"), new Event("y", 5, "q"), new Event("y", 5, "r"));
        check(topJourneys(sessionize(tie, SESSION_GAP_SECONDS), 1).get(0).path().equals(new Path3("p", "q", "r")), "tie");
    }

    static void testLc1152() {
        List<String> r = mostVisitedPattern(
            new String[] {"joe", "joe", "joe", "james", "james", "james", "james", "mary", "mary", "mary"},
            new int[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10},
            new String[] {"home", "about", "career", "home", "cart", "maps", "home", "home", "about", "career"});
        check(r.equals(List.of("home", "about", "career")), "lc1152 " + r);
        List<String> r2 = mostVisitedPattern(
            new String[] {"ua", "ua", "ua", "ub", "ub", "ub"}, new int[] {1, 2, 3, 4, 5, 6},
            new String[] {"a", "b", "a", "a", "b", "c"});
        check(r2.equals(List.of("a", "b", "a")), "lc1152 tie " + r2);
    }

    /** Oracle: no explicit sessions; a triple of adjacent sorted events counts iff both gaps <= gap. */
    static List<PathCount> bruteTop(List<Event> events, long gap, int k) {
        Map<String, List<Event>> byUser = new HashMap<>();
        for (Event e : events) byUser.computeIfAbsent(e.userId(), x -> new ArrayList<>()).add(e);
        Map<Path3, Set<String>> users = new HashMap<>();
        for (Map.Entry<String, List<Event>> en : byUser.entrySet()) {
            List<Event> l = new ArrayList<>(en.getValue());
            l.sort(Comparator.comparingLong(Event::timestamp));
            for (int i = 0; i + 2 < l.size(); i++) {
                if (l.get(i + 1).timestamp() - l.get(i).timestamp() <= gap
                        && l.get(i + 2).timestamp() - l.get(i + 1).timestamp() <= gap) {
                    users.computeIfAbsent(new Path3(l.get(i).page(), l.get(i + 1).page(), l.get(i + 2).page()),
                            x -> new HashSet<>()).add(en.getKey());
                }
            }
        }
        List<PathCount> all = new ArrayList<>();
        for (Map.Entry<Path3, Set<String>> e : users.entrySet()) all.add(new PathCount(e.getKey(), e.getValue().size()));
        all.sort(Comparator.comparingInt(PathCount::users).reversed().thenComparing(PathCount::path, Path3.LEXICOGRAPHIC));
        return all.subList(0, Math.min(k, all.size()));
    }

    static void randomCrossCheck(long seed) {
        Random rnd = new Random(seed);
        List<Event> events = new ArrayList<>();
        int n = rnd.nextInt(200);
        String[] pages = {"home", "pricing", "docs", "signup"};
        for (int i = 0; i < n; i++) {
            events.add(new Event("u" + rnd.nextInt(5), rnd.nextInt(4 * 3600), pages[rnd.nextInt(pages.length)]));
        }
        Map<String, List<List<Event>>> s = sessionize(events, SESSION_GAP_SECONDS);
        check(topJourneys(s, 3).equals(bruteTop(events, SESSION_GAP_SECONDS, 3)), "top seed " + seed);
        // Stats oracle: sessions = 1 + #big gaps; total duration = span - sum of big gaps.
        Map<String, List<Long>> times = new TreeMap<>();
        for (Event e : events) times.computeIfAbsent(e.userId(), x -> new ArrayList<>()).add(e.timestamp());
        List<UserStats> expected = new ArrayList<>();
        for (Map.Entry<String, List<Long>> en : times.entrySet()) {
            List<Long> t = en.getValue();
            Collections.sort(t);
            int sessions = 1;
            long bigGaps = 0;
            for (int i = 1; i < t.size(); i++) {
                long g = t.get(i) - t.get(i - 1);
                if (g > SESSION_GAP_SECONDS) { sessions++; bigGaps += g; }
            }
            long span = t.get(t.size() - 1) - t.get(0);
            expected.add(new UserStats(en.getKey(), sessions, (double) (span - bigGaps) / sessions));
        }
        check(userStats(s).equals(expected), "stats seed " + seed);
    }

    /** Every row of the "Examples" table in section 3.6, asserted in order. */
    static void docExamples() {
        long m = 60;
        List<Event> events = List.of(                                  // arrival order, deliberately shuffled
            new Event("u2", 0, "home"),
            new Event("u1", 10 * m, "pricing"),
            new Event("u1", 0, "home"),
            new Event("u1", 5 * m, "features"),
            new Event("u1", 40 * m, "signup"),
            new Event("u1", 71 * m, "home"),
            new Event("u2", 20 * m, "features"),
            new Event("u2", 25 * m, "pricing"),
            new Event("u2", 26 * m, "signup"),
            new Event("u3", 100, "docs"));
        Map<String, List<List<Event>>> s = sessionize(events, SESSION_GAP_SECONDS);
        check(s.keySet().equals(new TreeSet<>(List.of("u1", "u2", "u3"))), "ex keys");
        check(pagesOf(s.get("u1")).equals(List.of(List.of("home", "features", "pricing", "signup"), List.of("home"))),
                "ex1 " + pagesOf(s.get("u1")));                                                        // 1
        check(pagesOf(s.get("u2")).equals(List.of(List.of("home", "features", "pricing", "signup"))), "ex2"); // 2
        check(pagesOf(s.get("u3")).equals(List.of(List.of("docs"))), "ex3");                             // 3
        check(userStats(s).equals(List.of(new UserStats("u1", 2, 1200.0), new UserStats("u2", 1, 1560.0),
                new UserStats("u3", 1, 0.0))), "ex4 " + userStats(s));                                  // 4
        check(topJourneys(s, 3).equals(List.of(
                new PathCount(new Path3("features", "pricing", "signup"), 2),
                new PathCount(new Path3("home", "features", "pricing"), 2))), "ex5 " + topJourneys(s, 3)); // 5
        check(topJourneys(s, 1).equals(List.of(new PathCount(new Path3("features", "pricing", "signup"), 2))),
                "ex6");                                                                                // 6
        List<Event> rep = new ArrayList<>();
        String[] pages = {"a", "b", "c", "a", "b", "c"};
        for (int i = 0; i < pages.length; i++) rep.add(new Event("x", i, pages[i]));
        check(topJourneys(sessionize(rep, SESSION_GAP_SECONDS), 3).equals(List.of(
                new PathCount(new Path3("a", "b", "c"), 1),
                new PathCount(new Path3("b", "c", "a"), 1),
                new PathCount(new Path3("c", "a", "b"), 1))), "ex7");                                  // 7
        List<Event> tie = List.of(new Event("y", 5, "p"), new Event("y", 5, "q"), new Event("y", 5, "r"));
        check(topJourneys(sessionize(tie, SESSION_GAP_SECONDS), 3).equals(
                List.of(new PathCount(new Path3("p", "q", "r"), 1))), "ex8");                          // 8
        Map<String, List<List<Event>>> none = sessionize(List.of(), SESSION_GAP_SECONDS);
        check(none.isEmpty() && userStats(none).isEmpty() && topJourneys(none, 3).isEmpty(), "ex9");   // 9
    }

    static List<List<String>> pagesOf(List<List<Event>> sessions) {
        List<List<String>> out = new ArrayList<>();
        for (List<Event> s : sessions) {
            List<String> p = new ArrayList<>();
            for (Event e : s) p.add(e.page());
            out.add(p);
        }
        return out;
    }

    public static void main(String[] args) {
        docExamples();
        scripted();
        testLc1152();
        for (long seed = 1; seed <= 300; seed++) randomCrossCheck(seed);
        System.out.println("Day09_SessionAnalytics: all tests passed");
    }
}
