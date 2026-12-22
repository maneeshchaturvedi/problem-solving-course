import java.util.*;

public class Day06_NestedIterator {

    // @@begin iface
    /** The element type, supplied by the problem statement (you do not implement it). */
    interface NestedInteger {
        boolean isInteger();

        Integer getInteger();              // valid only if isInteger()

        List<NestedInteger> getList();     // valid only if !isInteger()
    }
    // @@end iface

    // @@begin iterator
    /**
     * Lazy: O(1) extra work per element amortised, O(depth) memory. hasNext() does the searching,
     * so an empty nested list like [[]] correctly yields nothing.
     */
    static final class NestedIterator implements Iterator<Integer> {
        private final Deque<Iterator<NestedInteger>> stack = new ArrayDeque<>();
        private Integer lookahead;                       // next value to return, or null if not yet found

        NestedIterator(List<NestedInteger> nestedList) {
            stack.push(nestedList.iterator());
        }

        @Override
        public boolean hasNext() {
            while (lookahead == null && !stack.isEmpty()) {
                Iterator<NestedInteger> top = stack.peek();
                if (!top.hasNext()) {
                    stack.pop();
                    continue;
                }
                NestedInteger item = top.next();
                if (item.isInteger()) {
                    lookahead = item.getInteger();
                } else {
                    stack.push(item.getList().iterator());
                }
            }
            return lookahead != null;
        }

        @Override
        public Integer next() {
            if (!hasNext()) throw new NoSuchElementException();
            Integer value = lookahead;
            lookahead = null;
            return value;
        }
    }
    // @@end iterator

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    record Ni(Integer value, List<NestedInteger> list) implements NestedInteger {
        static Ni of(int v) { return new Ni(v, null); }

        static Ni of(NestedInteger... items) { return new Ni(null, List.of(items)); }

        public boolean isInteger() { return value != null; }

        public Integer getInteger() { return value; }

        public List<NestedInteger> getList() { return list; }
    }

    static List<Integer> drain(List<NestedInteger> in) {
        List<Integer> out = new ArrayList<>();
        NestedIterator it = new NestedIterator(in);
        while (it.hasNext()) out.add(it.next());
        return out;
    }

    static int counter;

    static List<NestedInteger> random(Random rnd, int depth) {
        List<NestedInteger> list = new ArrayList<>();
        int size = rnd.nextInt(4);
        for (int i = 0; i < size; i++) {
            if (depth > 0 && rnd.nextInt(3) == 0) list.add(new Ni(null, random(rnd, depth - 1)));
            else list.add(Ni.of(counter++));
        }
        return list;
    }

    public static void main(String[] args) {
        // [[1,1],2,[1,1]]
        check(drain(List.of(Ni.of(Ni.of(1), Ni.of(1)), Ni.of(2), Ni.of(Ni.of(1), Ni.of(1))))
                .equals(List.of(1, 1, 2, 1, 1)), "LC ex1");
        // [1,[4,[6]]]
        check(drain(List.of(Ni.of(1), Ni.of(Ni.of(4), Ni.of(Ni.of(6))))).equals(List.of(1, 4, 6)), "LC ex2");
        check(drain(List.of()).isEmpty(), "empty");
        check(drain(List.of(Ni.of(), Ni.of(Ni.of()))).isEmpty(), "[[],[[]]]");
        check(drain(List.of(Ni.of(), Ni.of(-3), Ni.of())).equals(List.of(-3)), "empties around value");

        NestedIterator it = new NestedIterator(List.of(Ni.of(Ni.of(5))));
        check(it.hasNext() && it.hasNext(), "hasNext idempotent");
        check(it.next() == 5, "value");
        check(!it.hasNext(), "exhausted");
        boolean threw = false;
        try {
            it.next();
        } catch (NoSuchElementException e) {
            threw = true;
        }
        check(threw, "next past end throws");

        // Operation sequence from the markdown, step by step, on [[1,1],2,[1,1]].
        NestedIterator seq = new NestedIterator(List.of(Ni.of(Ni.of(1), Ni.of(1)), Ni.of(2), Ni.of(Ni.of(1), Ni.of(1))));
        check(seq.hasNext(), "seq step 2");
        check(seq.next() == 1, "seq step 3");
        check(seq.next() == 1, "seq step 4");
        check(seq.next() == 2, "seq step 5");
        check(seq.hasNext(), "seq step 6");
        check(seq.hasNext(), "seq step 7 (idempotent)");
        check(seq.next() == 1, "seq step 8");
        check(seq.next() == 1, "seq step 9");
        check(!seq.hasNext(), "seq step 10");
        boolean seqThrew = false;
        try {
            seq.next();
        } catch (NoSuchElementException e) {
            seqThrew = true;
        }
        check(seqThrew, "seq step 11");

        Random rnd = new Random(341);
        for (int iter = 0; iter < 5000; iter++) {
            counter = 0;
            List<NestedInteger> nested = random(rnd, 5);
            List<Integer> expected = new ArrayList<>();
            for (int i = 0; i < counter; i++) expected.add(i);
            check(drain(nested).equals(expected), "random");
        }
        System.out.println("Day06_NestedIterator: ALL TESTS PASSED");
    }
}
