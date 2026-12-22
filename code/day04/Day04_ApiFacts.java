import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EmptyStackException;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Queue;
import java.util.Stack;

/** Verifies every Java API behaviour claimed in day-04 notes (not solution code). */
public class Day04_ApiFacts {
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    interface Action { void run(); }

    static boolean throwsType(Action a, Class<? extends Throwable> type) {
        try { a.run(); } catch (Throwable t) { return type.isInstance(t); }
        return false;
    }

    public static void main(String[] args) {
        Deque<Integer> dq = new ArrayDeque<>();
        // Empty deque: throwing vs special-value methods.
        check(throwsType(dq::pop, NoSuchElementException.class), "pop empty -> NSEE");
        check(throwsType(dq::removeFirst, NoSuchElementException.class), "removeFirst empty -> NSEE");
        check(throwsType(dq::element, NoSuchElementException.class), "element empty -> NSEE");
        check(throwsType(dq::getLast, NoSuchElementException.class), "getLast empty -> NSEE");
        check(throwsType(dq::remove, NoSuchElementException.class), "remove() empty -> NSEE");
        check(dq.poll() == null && dq.peek() == null && dq.pollLast() == null && dq.peekLast() == null, "special values null");
        // Nulls rejected.
        check(throwsType(() -> dq.push(null), NullPointerException.class), "push null -> NPE");
        check(throwsType(() -> dq.offer(null), NullPointerException.class), "offer null -> NPE");
        check(throwsType(() -> dq.addLast(null), NullPointerException.class), "addLast null -> NPE");
        // push/pop/peek operate on the HEAD (first); offer/add append at the TAIL.
        dq.push(1); dq.push(2); dq.push(3);
        check(dq.peekFirst() == 3 && dq.peek() == 3, "push -> head");
        check(dq.toString().equals("[3, 2, 1]"), "iteration from top of stack");
        dq.offer(0);
        check(dq.peekLast() == 0 && dq.pop() == 3, "offer -> tail; pop -> head");
        // Stack: legacy, iteration bottom -> top, EmptyStackException.
        Stack<Integer> st = new Stack<>();
        st.push(1); st.push(2); st.push(3);
        check(st.toString().equals("[1, 2, 3]"), "Stack iterates bottom-to-top");
        check(st.get(0) == 1, "Stack exposes Vector index access");
        st.clear();
        check(throwsType(st::pop, EmptyStackException.class), "Stack pop empty -> EmptyStackException");
        check(throwsType(st::peek, EmptyStackException.class), "Stack peek empty -> EmptyStackException");
        // LinkedList allows null; poll cannot distinguish "empty" from "null element".
        Queue<Integer> ll = new LinkedList<>();
        ll.offer(null);
        check(ll.size() == 1 && ll.poll() == null && ll.isEmpty(), "LinkedList accepts null");
        // Integer cache: guaranteed for -128..127 only.
        Integer a1 = 127, a2 = 127;
        check(a1 == a2, "cached Integers are identical");
        Integer b1 = 1000, b2 = 1000;
        check(b1.equals(b2), "equals works for all");
        System.out.println("  (info) Integer 1000 == 1000 by reference: " + (b1 == b2) + " (not guaranteed either way)");
        // LinkedHashMap access order.
        Map<String, Integer> lhm = new LinkedHashMap<>(16, 0.75f, true);
        lhm.put("a", 1); lhm.put("b", 2); lhm.put("c", 3);
        lhm.get("a");
        check(new ArrayList<>(lhm.keySet()).equals(List.of("b", "c", "a")), "get moves to tail");
        lhm.getOrDefault("b", 0);
        check(new ArrayList<>(lhm.keySet()).equals(List.of("c", "a", "b")), "getOrDefault counts as access");
        lhm.put("c", 30);
        check(new ArrayList<>(lhm.keySet()).equals(List.of("a", "b", "c")), "put existing counts as access");
        // In access-order mode, get() is a structural modification: iterating + get() fails fast.
        boolean cme = false;
        try {
            for (String k : lhm.keySet()) lhm.get(k);
        } catch (java.util.ConcurrentModificationException e) {
            cme = true;
        }
        check(cme, "get() during iteration of an access-ordered LinkedHashMap -> CME");
        Map<String, Integer> ins = new LinkedHashMap<>();
        ins.put("a", 1); ins.put("b", 2); ins.put("a", 10);
        check(new ArrayList<>(ins.keySet()).equals(List.of("a", "b")), "insertion order: re-put keeps position");
        System.out.println("Day04_ApiFacts: all " + checks + " checks passed");
    }
}
