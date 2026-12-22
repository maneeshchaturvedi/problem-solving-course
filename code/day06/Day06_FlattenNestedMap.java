import java.util.*;

public class Day06_FlattenNestedMap {

    // @@begin recursive
    /**
     * {"a":{"b":1,"c":[10,20]},"d":null} -> {"a.b":1, "a.c.0":10, "a.c.1":20, "d":null}
     * Assumptions (state them): keys are Strings; Lists become index segments; empty maps/lists
     * produce no keys; a produced key that already exists is a collision and is rejected.
     */
    static Map<String, Object> flatten(Map<String, ?> nested) {
        Map<String, Object> out = new LinkedHashMap<>();      // keeps input order, nice for output/debug
        for (Map.Entry<String, ?> e : nested.entrySet()) {
            flattenInto(e.getKey(), e.getValue(), out);
        }
        return out;
    }

    private static void flattenInto(String path, Object value, Map<String, Object> out) {
        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> e : map.entrySet()) {
                flattenInto(path + "." + e.getKey(), e.getValue(), out);
            }
        } else if (value instanceof List<?> list) {
            for (int i = 0; i < list.size(); i++) {
                flattenInto(path + "." + i, list.get(i), out);
            }
        } else {
            // containsKey (not putIfAbsent) so a collision with an existing null value is caught too.
            if (out.containsKey(path)) throw new IllegalArgumentException("Key collision: " + path);
            out.put(path, value);
        }
    }
    // @@end recursive

    // @@begin iterative
    private record Pending(String path, Object value) {}

    /** Explicit-stack version; pushes children in reverse so output order matches the recursive one. */
    static Map<String, Object> flattenIterative(Map<String, ?> nested) {
        Map<String, Object> out = new LinkedHashMap<>();
        Deque<Pending> stack = new ArrayDeque<>();
        pushChildren(null, nested, stack);
        while (!stack.isEmpty()) {
            Pending p = stack.pop();
            if (p.value() instanceof Map<?, ?> || p.value() instanceof List<?>) {
                pushChildren(p.path(), p.value(), stack);
            } else {
                if (out.containsKey(p.path())) throw new IllegalArgumentException("Key collision: " + p.path());
                out.put(p.path(), p.value());
            }
        }
        return out;
    }

    private static void pushChildren(String path, Object container, Deque<Pending> stack) {
        List<Pending> children = new ArrayList<>();
        if (container instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> e : map.entrySet()) children.add(new Pending(join(path, e.getKey()), e.getValue()));
        } else if (container instanceof List<?> list) {
            for (int i = 0; i < list.size(); i++) children.add(new Pending(join(path, i), list.get(i)));
        }
        for (int i = children.size() - 1; i >= 0; i--) stack.push(children.get(i));
    }

    private static String join(String path, Object key) {
        return path == null ? String.valueOf(key) : path + "." + key;
    }
    // @@end iterative

    // @@begin unflatten
    /** Follow-up: the inverse (maps only). {"a.b":1,"a.c":2} -> {"a":{"b":1,"c":2}}. */
    static Map<String, Object> unflatten(Map<String, ?> flat) {
        Map<String, Object> root = new LinkedHashMap<>();
        for (Map.Entry<String, ?> e : flat.entrySet()) {
            String[] parts = e.getKey().split("\\.", -1);
            Map<String, Object> cur = root;
            for (int i = 0; i < parts.length - 1; i++) {
                Object next = cur.computeIfAbsent(parts[i], k -> new LinkedHashMap<String, Object>());
                if (!(next instanceof Map)) {
                    throw new IllegalArgumentException("Conflict at '" + parts[i] + "' in key " + e.getKey());
                }
                @SuppressWarnings("unchecked")
                Map<String, Object> child = (Map<String, Object>) next;
                cur = child;
            }
            String leaf = parts[parts.length - 1];
            if (cur.containsKey(leaf)) throw new IllegalArgumentException("Conflict at key " + e.getKey());
            cur.put(leaf, e.getValue());
        }
        return root;
    }
    // @@end unflatten

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static boolean throwsIAE(Runnable r) {
        try {
            r.run();
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    static Map<String, Object> lhm(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    static Map<String, Object> randomMap(Random rnd, int depth) {
        Map<String, Object> m = new LinkedHashMap<>();
        int size = 1 + rnd.nextInt(3);
        for (int i = 0; i < size; i++) {
            String key = "k" + rnd.nextInt(5);
            if (m.containsKey(key)) continue;
            if (depth > 0 && rnd.nextInt(3) == 0) m.put(key, randomMap(rnd, depth - 1));
            else m.put(key, rnd.nextInt(3) == 0 ? null : (Object) rnd.nextInt(100));
        }
        return m;
    }

    public static void main(String[] args) {
        Map<String, Object> input = lhm("a", lhm("b", 1, "c", List.of(10, 20)), "d", null, "e", "x");
        Map<String, Object> expected = lhm("a.b", 1, "a.c.0", 10, "a.c.1", 20, "d", null, "e", "x");
        check(flatten(input).equals(expected), "recursive " + flatten(input));
        check(new ArrayList<>(flatten(input).keySet()).equals(new ArrayList<>(expected.keySet())), "order");
        check(new ArrayList<>(flattenIterative(input).keySet()).equals(new ArrayList<>(expected.keySet())), "iter order");
        check(flatten(lhm("a", lhm("b", 1))).equals(Map.of("a.b", 1)), "brief example");
        check(flatten(lhm()).isEmpty() && flattenIterative(lhm()).isEmpty(), "empty");
        check(flatten(lhm("a", lhm(), "b", List.of())).isEmpty(), "empty containers drop");
        check(flatten(lhm("a", lhm("b", lhm("c", lhm("d", 4))))).equals(Map.of("a.b.c.d", 4)), "deep");
        check(flatten(lhm("x", List.of(lhm("id", 1), lhm("id", 2)))).equals(Map.of("x.0.id", 1, "x.1.id", 2)),
                "list of maps");
        Map<String, Object> clash = lhm("a.b", 1, "a", lhm("b", 2));
        check(throwsIAE(() -> flatten(clash)), "collision recursive");
        check(throwsIAE(() -> flattenIterative(clash)), "collision iterative");
        Map<String, Object> nullClash = lhm("a.b", null, "a", lhm("b", null));
        check(throwsIAE(() -> flatten(nullClash)), "null-valued collision");

        check(unflatten(lhm("a.b", 1, "a.c", 2, "d", 3)).equals(lhm("a", lhm("b", 1, "c", 2), "d", 3)), "unflatten");
        check(throwsIAE(() -> unflatten(lhm("a", 1, "a.b", 2))), "unflatten conflict leaf-then-branch");
        check(throwsIAE(() -> unflatten(lhm("a.b", 2, "a", 1))), "unflatten conflict branch-then-leaf");

        Random rnd = new Random(1);
        for (int iter = 0; iter < 5000; iter++) {
            Map<String, Object> m = randomMap(rnd, 4);
            Map<String, Object> f = flatten(m);
            check(f.equals(flattenIterative(m)), "random rec vs iter");
            check(new ArrayList<>(f.keySet()).equals(new ArrayList<>(flattenIterative(m).keySet())), "random order");
            // Round trip holds when there are no empty nested maps (they flatten to nothing).
            if (!hasEmptyMap(m)) check(unflatten(f).equals(m), "random round trip");
        }
        System.out.println("Day06_FlattenNestedMap: ALL TESTS PASSED");
    }

    static boolean hasEmptyMap(Map<?, ?> m) {
        for (Object v : m.values()) {
            if (v instanceof Map<?, ?> sub && (sub.isEmpty() || hasEmptyMap(sub))) return true;
        }
        return false;
    }
}
