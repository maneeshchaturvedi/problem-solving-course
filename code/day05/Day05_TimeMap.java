import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

// <snippet TimeMap>
/** Time-versioned key-value store (LC 981). set O(log v), get O(log v); sets may arrive in any order. */
final class TimeMap {
    private final Map<String, TreeMap<Long, String>> history = new HashMap<>();

    void set(String key, String value, long timestamp) {
        history.computeIfAbsent(key, k -> new TreeMap<>()).put(timestamp, value);  // same timestamp: overwrite
    }

    String get(String key, long timestamp) {
        TreeMap<Long, String> versions = history.get(key);
        if (versions == null) return "";
        Map.Entry<Long, String> atOrBefore = versions.floorEntry(timestamp);  // greatest ts <= query
        return atOrBefore == null ? "" : atOrBefore.getValue();
    }
}
// </snippet>

// <snippet TimeMapBinarySearch>
/** Same contract when sets arrive in non-decreasing timestamp order per key: append-only lists. */
final class TimeMapBinarySearch {
    private record Version(long timestamp, String value) { }

    private final Map<String, List<Version>> history = new HashMap<>();

    void set(String key, String value, long timestamp) {
        List<Version> versions = history.computeIfAbsent(key, k -> new ArrayList<>());
        if (!versions.isEmpty()) {
            long latest = versions.get(versions.size() - 1).timestamp();
            if (timestamp < latest) {
                throw new IllegalArgumentException("out-of-order set for " + key + ": use the TreeMap version");
            }
            if (timestamp == latest) {                   // same instant: last write wins
                versions.set(versions.size() - 1, new Version(timestamp, value));
                return;
            }
        }
        versions.add(new Version(timestamp, value));     // amortized O(1)
    }

    String get(String key, long timestamp) {
        List<Version> versions = history.get(key);
        if (versions == null) return "";
        // firstTrue over indices: first version strictly AFTER the query time; the answer is the one before it.
        int lo = 0;
        int hi = versions.size();
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (versions.get(mid).timestamp() > timestamp) hi = mid;
            else lo = mid + 1;
        }
        return lo == 0 ? "" : versions.get(lo - 1).value();
    }
}
// </snippet>

public class Day05_TimeMap {
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        TimeMap tm = new TimeMap();
        TimeMapBinarySearch bs = new TimeMapBinarySearch();
        tm.set("foo", "bar", 1); bs.set("foo", "bar", 1);
        check(tm.get("foo", 1).equals("bar") && bs.get("foo", 1).equals("bar"), "LC get 1");
        check(tm.get("foo", 3).equals("bar") && bs.get("foo", 3).equals("bar"), "LC get 3");
        tm.set("foo", "bar2", 4); bs.set("foo", "bar2", 4);
        check(tm.get("foo", 4).equals("bar2") && bs.get("foo", 4).equals("bar2"), "LC get 4");
        check(tm.get("foo", 5).equals("bar2") && bs.get("foo", 5).equals("bar2"), "LC get 5");
        check(tm.get("foo", 0).equals("") && bs.get("foo", 0).equals(""), "before first version");
        check(tm.get("nope", 10).equals("") && bs.get("nope", 10).equals(""), "unknown key");
        tm.set("foo", "bar3", 4); bs.set("foo", "bar3", 4);
        check(tm.get("foo", 4).equals("bar3") && bs.get("foo", 4).equals("bar3"), "same-timestamp overwrite");
        TimeMap outOfOrder = new TimeMap();
        outOfOrder.set("color", "blue", 200);
        outOfOrder.set("color", "red", 100);    // an older version arrives late
        check(outOfOrder.get("color", 150).equals("red") && outOfOrder.get("color", 250).equals("blue"),
            "TreeMap handles out-of-order sets");
        boolean threw = false;
        try { bs.set("foo", "old", 2); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "binary-search version rejects out-of-order");

        Random rnd = new Random(981);
        for (int t = 0; t < 2_000; t++) {
            TimeMap a = new TimeMap();
            TimeMapBinarySearch b = new TimeMapBinarySearch();
            List<Object[]> log = new ArrayList<>();          // naive model: {key, value, ts}
            Map<String, Long> lastTs = new HashMap<>();
            for (int op = 0; op < 150; op++) {
                String key = "k" + rnd.nextInt(3);
                if (rnd.nextBoolean()) {
                    long ts = lastTs.getOrDefault(key, 0L) + rnd.nextInt(3);   // non-decreasing, with repeats
                    lastTs.put(key, ts);
                    String v = "v" + op;
                    a.set(key, v, ts);
                    b.set(key, v, ts);
                    log.add(new Object[] {key, v, ts});
                } else {
                    long q = rnd.nextInt(60) - 2;
                    String exp = "";
                    long best = Long.MIN_VALUE;
                    for (Object[] e : log) {
                        long ts = (Long) e[2];
                        if (e[0].equals(key) && ts <= q && ts >= best) { best = ts; exp = (String) e[1]; }
                    }
                    check(a.get(key, q).equals(exp), "random TreeMap");
                    check(b.get(key, q).equals(exp), "random binary search");
                }
            }
        }
        System.out.println("Day05_TimeMap: all " + checks + " checks passed");
    }
}
