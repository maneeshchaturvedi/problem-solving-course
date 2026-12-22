import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

// <snippet LinkedHashMapLRUCache>
/** LRU cache via LinkedHashMap in access order. Composition, so callers cannot bypass the policy. */
final class LinkedHashMapLRUCache {
    private final Map<Integer, Integer> entries;

    LinkedHashMapLRUCache(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive");
        // accessOrder = true: get/getOrDefault/put on an existing key mark that entry most recently used.
        this.entries = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Integer, Integer> eldest) {
                return size() > capacity;   // called after each insertion; eldest = LRU entry
            }
        };
    }

    int get(int key) {
        return entries.getOrDefault(key, -1);  // counts as an access in access-order mode
    }

    void put(int key, int value) {
        entries.put(key, value);
    }
}
// </snippet>

// <snippet LRUCache>
/** LRU cache: HashMap for O(1) lookup + doubly linked list (with sentinels) for O(1) recency updates. */
final class LRUCache {
    private static final class Node {
        final int key;      // kept so eviction can remove the map entry
        int value;
        Node prev;
        Node next;

        Node(int key, int value) {
            this.key = key;
            this.value = value;
        }
    }

    private final int capacity;
    private final Map<Integer, Node> index = new HashMap<>();
    private final Node head = new Node(0, 0);   // sentinel; head.next is the most recently used entry
    private final Node tail = new Node(0, 0);   // sentinel; tail.prev is the least recently used entry

    LRUCache(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive");
        this.capacity = capacity;
        head.next = tail;
        tail.prev = head;
    }

    int get(int key) {
        Node node = index.get(key);
        if (node == null) return -1;
        moveToFront(node);
        return node.value;
    }

    void put(int key, int value) {
        Node node = index.get(key);
        if (node != null) {                     // update: new value and now most recently used; no eviction
            node.value = value;
            moveToFront(node);
            return;
        }
        if (index.size() == capacity) {         // full: evict before inserting so size never exceeds capacity
            Node lru = tail.prev;
            unlink(lru);
            index.remove(lru.key);
        }
        Node fresh = new Node(key, value);
        index.put(key, fresh);
        linkAfterHead(fresh);
    }

    private void moveToFront(Node node) {
        unlink(node);
        linkAfterHead(node);
    }

    private void unlink(Node node) {            // sentinels guarantee prev and next are non-null
        node.prev.next = node.next;
        node.next.prev = node.prev;
        node.prev = null;
        node.next = null;
    }

    private void linkAfterHead(Node node) {
        node.prev = head;
        node.next = head.next;
        head.next.prev = node;
        head.next = node;
    }
}
// </snippet>

public class Day04_LRUCache {
    private static int checks = 0;

    /** Test-only: keys from MRU to LRU, after verifying both link directions and the index agree (reads private state reflectively). */
    static List<Integer> keysMruToLru(LRUCache cache) {
        try {
            Field headF = LRUCache.class.getDeclaredField("head");
            Field tailF = LRUCache.class.getDeclaredField("tail");
            Field indexF = LRUCache.class.getDeclaredField("index");
            Field capF = LRUCache.class.getDeclaredField("capacity");
            for (Field f : new Field[] {headF, tailF, indexF, capF}) f.setAccessible(true);
            Class<?> nodeClass = headF.getType();
            Field keyF = nodeClass.getDeclaredField("key");
            Field nextF = nodeClass.getDeclaredField("next");
            Field prevF = nodeClass.getDeclaredField("prev");
            for (Field f : new Field[] {keyF, nextF, prevF}) f.setAccessible(true);
            Object head = headF.get(cache);
            Object tail = tailF.get(cache);
            Map<?, ?> index = (Map<?, ?>) indexF.get(cache);
            int capacity = capF.getInt(cache);
            List<Integer> forward = new ArrayList<>();
            for (Object n = nextF.get(head); n != tail; n = nextF.get(n)) {
                int key = keyF.getInt(n);
                if (prevF.get(nextF.get(n)) != n) throw new AssertionError("broken back-link at key " + key);
                if (index.get(key) != n) throw new AssertionError("index does not point at node " + key);
                forward.add(key);
            }
            List<Integer> backward = new ArrayList<>();
            for (Object n = prevF.get(tail); n != head; n = prevF.get(n)) backward.add(0, keyF.getInt(n));
            if (!forward.equals(backward)) throw new AssertionError("forward/backward mismatch");
            if (forward.size() != index.size()) throw new AssertionError("list size != map size");
            if (forward.size() > capacity) throw new AssertionError("over capacity");
            return forward;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    /** Naive O(n) model: list of {key, value}, index 0 = MRU. */
    static final class NaiveLru {
        final int capacity;
        final List<int[]> items = new ArrayList<>();

        NaiveLru(int capacity) { this.capacity = capacity; }

        int find(int key) {
            for (int i = 0; i < items.size(); i++) if (items.get(i)[0] == key) return i;
            return -1;
        }

        int get(int key) {
            int i = find(key);
            if (i < 0) return -1;
            int[] e = items.remove(i);
            items.add(0, e);
            return e[1];
        }

        void put(int key, int value) {
            int i = find(key);
            if (i >= 0) items.remove(i);
            else if (items.size() == capacity) items.remove(items.size() - 1);
            items.add(0, new int[] {key, value});
        }

        List<Integer> keys() {
            List<Integer> k = new ArrayList<>();
            for (int[] e : items) k.add(e[0]);
            return k;
        }
    }

    public static void main(String[] args) {
        // LC 146 example, both implementations.
        LRUCache c = new LRUCache(2);
        LinkedHashMapLRUCache l = new LinkedHashMapLRUCache(2);
        c.put(1, 1); l.put(1, 1);
        check(keysMruToLru(c).equals(List.of(1)), "ex state after put(1,1)");
        c.put(2, 2); l.put(2, 2);
        check(keysMruToLru(c).equals(List.of(2, 1)), "ex state after put(2,2)");
        check(c.get(1) == 1 && l.get(1) == 1, "get 1");
        check(keysMruToLru(c).equals(List.of(1, 2)), "ex state after get(1)");
        c.put(3, 3); l.put(3, 3);                         // evicts 2
        check(keysMruToLru(c).equals(List.of(3, 1)), "ex state after put(3,3)");
        check(c.get(2) == -1 && l.get(2) == -1, "2 evicted");
        check(keysMruToLru(c).equals(List.of(3, 1)), "ex state after miss get(2)");
        c.put(4, 4); l.put(4, 4);                         // evicts 1
        check(keysMruToLru(c).equals(List.of(4, 3)), "ex state after put(4,4)");
        check(c.get(1) == -1 && l.get(1) == -1, "1 evicted");
        check(keysMruToLru(c).equals(List.of(4, 3)), "ex state after miss get(1)");
        check(c.get(3) == 3 && l.get(3) == 3, "get 3");
        check(keysMruToLru(c).equals(List.of(3, 4)), "ex state after get(3)");
        check(c.get(4) == 4 && l.get(4) == 4, "get 4");
        check(keysMruToLru(c).equals(List.of(4, 3)), "ex state after get(4)");

        // Update of existing key refreshes recency and does not evict.
        LRUCache u = new LRUCache(2);
        u.put(1, 1);
        u.put(2, 2);
        u.put(1, 10);            // 1 becomes MRU
        u.put(3, 3);             // evicts 2, not 1
        check(u.get(1) == 10 && u.get(2) == -1 && u.get(3) == 3, "update refreshes recency");
        check(keysMruToLru(u).equals(List.of(3, 1)), "order after gets");

        // Capacity 1.
        LRUCache one = new LRUCache(1);
        one.put(5, 50);
        one.put(6, 60);
        check(one.get(5) == -1 && one.get(6) == 60, "capacity 1");
        one.put(6, 61);
        check(one.get(6) == 61 && keysMruToLru(one).equals(List.of(6)), "capacity 1 update");

        boolean threw = false;
        try { new LRUCache(0); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "capacity 0 rejected");
        threw = false;
        try { new LinkedHashMapLRUCache(0); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "lhm capacity 0 rejected");

        // Randomized differential test against the naive model.
        Random rnd = new Random(146);
        for (int t = 0; t < 3_000; t++) {
            int cap = 1 + rnd.nextInt(6);
            int keySpace = 1 + rnd.nextInt(12);
            LRUCache fast = new LRUCache(cap);
            LinkedHashMapLRUCache lhm = new LinkedHashMapLRUCache(cap);
            NaiveLru model = new NaiveLru(cap);
            for (int op = 0; op < 300; op++) {
                int key = rnd.nextInt(keySpace);
                if (rnd.nextBoolean()) {
                    int expected = model.get(key);
                    check(fast.get(key) == expected, "random get (hand-rolled)");
                    check(lhm.get(key) == expected, "random get (LinkedHashMap)");
                } else {
                    int value = rnd.nextInt(1000);
                    model.put(key, value);
                    fast.put(key, value);
                    lhm.put(key, value);
                }
                check(keysMruToLru(fast).equals(model.keys()), "random recency order");
            }
        }
        System.out.println("Day04_LRUCache: all " + checks + " checks passed");
    }
}
