import java.util.*;

/** Hash-key caveats and LinkedHashMap usage discussed in the Day 2 chapter. */
public class Day02_HashKeys {

    // @begin recordkey
    /** Records get equals/hashCode from all components: ideal composite keys. */
    record SourceHour(String source, int hourOfDay) { }

    static Map<SourceHour, Integer> countBySourceHour(List<SourceHour> events) {
        Map<SourceHour, Integer> counts = new HashMap<>();
        for (SourceHour e : events) {
            counts.merge(e, 1, Integer::sum);
        }
        return counts;
    }
    // @end

    // @begin mutablekey
    /** Demonstrates why a key must not change while it is inside a hash-based collection. */
    static boolean mutableKeyIsLost() {
        List<String> key = new ArrayList<>(List.of("a"));
        Set<List<String>> set = new HashSet<>();
        set.add(key);                 // stored in the bucket for hash(["a"])
        key.add("b");                 // hashCode changes; the entry stays where it was filed
        boolean foundByLookup = set.contains(key);       // looks where the new hash points: false
        boolean foundByIteration = set.iterator().next() == key;  // still physically there: true
        return !foundByLookup && foundByIteration;
    }
    // @end

    // @begin lru
    /** LinkedHashMap in access order + removeEldestEntry = an LRU cache in a dozen lines. */
    static final class LruCache<K, V> extends LinkedHashMap<K, V> {
        private final int capacity;

        LruCache(int capacity) {
            super(16, 0.75f, true);   // accessOrder = true: get/put move the entry to the tail
            this.capacity = capacity;
        }

        @Override
        protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
            return size() > capacity;   // called after every put; evicts the head (least recent)
        }
    }
    // @end

    // ---------------------------------------------------------------- tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        // collisions are harmless for correctness: equals has the final word
        check("Aa".hashCode() == "BB".hashCode() && !"Aa".equals("BB"), "Aa/BB collide");
        Set<String> collide = new HashSet<>(List.of("Aa", "BB"));
        check(collide.size() == 2 && collide.contains("Aa") && collide.contains("BB"), "colliding keys kept apart");

        // records as keys
        Map<SourceHour, Integer> m = countBySourceHour(List.of(
            new SourceHour("web", 9), new SourceHour("web", 9), new SourceHour("mobile", 9)));
        check(m.get(new SourceHour("web", 9)) == 2 && m.get(new SourceHour("mobile", 9)) == 1 && m.size() == 2,
              "record key");

        check(mutableKeyIsLost(), "mutable key lost");

        // LRU
        LruCache<String, Integer> lru = new LruCache<>(2);
        lru.put("a", 1);
        lru.put("b", 2);
        lru.get("a");          // a becomes most recent
        lru.put("c", 3);       // evicts b
        check(lru.containsKey("a") && lru.containsKey("c") && !lru.containsKey("b"), "LRU eviction");
        check(new ArrayList<>(lru.keySet()).equals(List.of("a", "c")), "LRU order");

        // insertion-ordered LinkedHashMap keeps first-insertion position on re-put
        Map<String, Integer> ordered = new LinkedHashMap<>();
        ordered.put("x", 1);
        ordered.put("y", 2);
        ordered.put("x", 3);
        check(new ArrayList<>(ordered.keySet()).equals(List.of("x", "y")), "insertion order unaffected by re-put");

        // Java 19+: presized map for an expected number of mappings
        Map<String, Integer> presized = HashMap.newHashMap(100);
        presized.put("k", 1);
        check(presized.size() == 1, "newHashMap");

        System.out.println("PASS Day02_HashKeys (" + checks + " checks)");
    }
}
