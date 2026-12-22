import java.util.*;

public class Day06_FlattenNestedArray {

    // @@begin recursive
    /**
     * Input model: a List whose elements are Integers or (recursively) Lists, e.g. [1, [2, [3, 4]], 5].
     * Output: the integers in left-to-right order. Anything else (including null) is rejected.
     */
    static List<Integer> flattenRecursive(List<?> nested) {
        List<Integer> out = new ArrayList<>();
        flattenInto(nested, out);
        return out;
    }

    private static void flattenInto(List<?> list, List<Integer> out) {
        for (Object item : list) {
            if (item instanceof Integer value) {
                out.add(value);
            } else if (item instanceof List<?> sublist) {
                flattenInto(sublist, out);
            } else {
                throw new IllegalArgumentException("Unsupported element: " + item);
            }
        }
    }
    // @@end recursive

    // @@begin iterative
    /** Same result with an explicit stack of iterators: "where was I in each enclosing list?" */
    static List<Integer> flattenIterative(List<?> nested) {
        List<Integer> out = new ArrayList<>();
        Deque<Iterator<?>> stack = new ArrayDeque<>();
        stack.push(nested.iterator());
        while (!stack.isEmpty()) {
            Iterator<?> top = stack.peek();
            if (!top.hasNext()) {
                stack.pop();                       // finished this list; resume the enclosing one
                continue;
            }
            Object item = top.next();
            if (item instanceof Integer value) {
                out.add(value);
            } else if (item instanceof List<?> sublist) {
                stack.push(sublist.iterator());    // descend; the parent iterator keeps its position
            } else {
                throw new IllegalArgumentException("Unsupported element: " + item);
            }
        }
        return out;
    }
    // @@end iterative

    // @@begin depth
    /** Follow-up (JavaScript Array.prototype.flat(depth) semantics): only unwrap `depth` levels. */
    static List<Object> flatten(List<?> nested, int depth) {
        List<Object> out = new ArrayList<>();
        for (Object item : nested) {
            if (item instanceof List<?> sublist && depth > 0) {
                out.addAll(flatten(sublist, depth - 1));
            } else {
                out.add(item);
            }
        }
        return out;
    }
    // @@end depth

    // @@begin cyclesafe
    /** Follow-up: a list that (indirectly) contains itself. Track lists on the current path by identity. */
    static List<Integer> flattenCycleSafe(List<?> nested) {
        List<Integer> out = new ArrayList<>();
        flattenGuarded(nested, out, Collections.newSetFromMap(new IdentityHashMap<>()));
        return out;
    }

    private static void flattenGuarded(List<?> list, List<Integer> out, Set<List<?>> onPath) {
        // Identity, not equals(): hashCode()/equals() of a self-containing ArrayList recurse forever.
        if (!onPath.add(list)) throw new IllegalArgumentException("Cyclic nesting detected");
        for (Object item : list) {
            if (item instanceof Integer value) {
                out.add(value);
            } else if (item instanceof List<?> sublist) {
                flattenGuarded(sublist, out, onPath);
            } else {
                throw new IllegalArgumentException("Unsupported element: " + item);
            }
        }
        onPath.remove(list);                       // same list may legally appear twice (a DAG, not a cycle)
    }
    // @@end cyclesafe

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static int counter;

    /** Random nesting whose flattened form must be 0, 1, 2, ... in order. */
    static List<Object> randomNested(Random rnd, int depth) {
        List<Object> list = new ArrayList<>();
        int size = rnd.nextInt(4);
        for (int i = 0; i < size; i++) {
            if (depth > 0 && rnd.nextInt(3) == 0) list.add(randomNested(rnd, depth - 1));
            else list.add(counter++);
        }
        return list;
    }

    static boolean throwsIAE(Runnable r) {
        try {
            r.run();
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    public static void main(String[] args) {
        List<Object> input = List.of(1, List.of(2, List.of(3, 4)), 5, List.of(), List.of(List.of(List.of(6))));
        check(flattenRecursive(input).equals(List.of(1, 2, 3, 4, 5, 6)), "recursive");
        check(flattenIterative(input).equals(List.of(1, 2, 3, 4, 5, 6)), "iterative");
        check(flattenCycleSafe(input).equals(List.of(1, 2, 3, 4, 5, 6)), "cycle-safe");
        List<Object> ex1 = List.of(1, List.of(2, List.of(3, 4)), 5);
        check(flattenRecursive(ex1).equals(List.of(1, 2, 3, 4, 5)), "example 1 recursive");
        check(flattenIterative(ex1).equals(List.of(1, 2, 3, 4, 5)), "example 1 iterative");
        check(flattenRecursive(List.of(List.of(List.of()))).isEmpty(), "only empty lists (recursive)");
        check(flattenRecursive(List.of(-1, List.of(-1), Integer.MIN_VALUE)).equals(List.of(-1, -1, Integer.MIN_VALUE)),
                "negatives & duplicates (recursive)");
        check(flattenRecursive(List.of()).isEmpty() && flattenIterative(List.of()).isEmpty(), "empty");
        check(flattenIterative(List.of(List.of(List.of()))).isEmpty(), "only empty lists");
        check(flattenIterative(List.of(-1, List.of(-1), Integer.MIN_VALUE)).equals(List.of(-1, -1, Integer.MIN_VALUE)),
                "negatives & duplicates");
        check(flatten(input, 1).equals(List.of(1, 2, List.of(3, 4), 5, List.of(List.of(6)))), "depth 1");
        check(flatten(input, 0).equals(input), "depth 0");
        check(flatten(input, Integer.MAX_VALUE).equals(List.of(1, 2, 3, 4, 5, 6)), "depth inf");

        List<Object> withNull = new ArrayList<>();
        withNull.add(1);
        withNull.add(null);
        check(throwsIAE(() -> flattenRecursive(withNull)), "null rejected (recursive)");
        check(throwsIAE(() -> flattenIterative(withNull)), "null rejected (iterative)");
        check(throwsIAE(() -> flattenIterative(List.of(1, "two"))), "string rejected");

        List<Object> selfish = new ArrayList<>();
        selfish.add(1);
        selfish.add(selfish);
        check(throwsIAE(() -> flattenCycleSafe(selfish)), "cycle detected");
        List<Object> shared = List.of(7, 8);
        check(flattenCycleSafe(List.of(shared, shared)).equals(List.of(7, 8, 7, 8)), "shared sublist is not a cycle");

        // Deep nesting: 50k levels. Iterative is fine; recursion would risk StackOverflowError.
        List<Object> deep = new ArrayList<>(List.of(42));
        for (int i = 0; i < 50_000; i++) {
            List<Object> wrapper = new ArrayList<>();
            wrapper.add(deep);
            deep = wrapper;
        }
        check(flattenIterative(deep).equals(List.of(42)), "deep iterative");

        Random rnd = new Random(341);
        for (int iter = 0; iter < 5000; iter++) {
            counter = 0;
            List<Object> nested = randomNested(rnd, 5);
            List<Integer> expected = new ArrayList<>();
            for (int i = 0; i < counter; i++) expected.add(i);
            check(flattenRecursive(nested).equals(expected), "random recursive");
            check(flattenIterative(nested).equals(expected), "random iterative");
            check(flattenCycleSafe(nested).equals(expected), "random cycle-safe");
            check(flatten(nested, Integer.MAX_VALUE).equals(expected), "random depth-inf");
        }
        System.out.println("Day06_FlattenNestedArray: ALL TESTS PASSED");
    }
}
