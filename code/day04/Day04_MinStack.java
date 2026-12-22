import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;

// <snippet MinStack>
/** Stack with O(1) push, pop, top and getMin (LC 155). Empty pop/top/getMin throw NoSuchElementException. */
final class MinStack {
    private final Deque<Integer> values = new ArrayDeque<>();
    private final Deque<Integer> minima = new ArrayDeque<>();  // top = min of values; pushed on x <= current min

    void push(int x) {
        values.push(x);
        if (minima.isEmpty() || x <= minima.peek()) minima.push(x);  // "<=": duplicates of the min must be tracked
    }

    void pop() {
        int removed = values.pop();              // unbox to int: comparing two Integers with == is a bug
        if (removed == minima.peek()) minima.pop();
    }

    int top() {
        return values.element();                 // throws NoSuchElementException when empty
    }

    int getMin() {
        return minima.element();
    }
}
// </snippet>

public class Day04_MinStack {
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        MinStack s = new MinStack();
        s.push(-2);
        s.push(0);
        s.push(-3);
        check(s.getMin() == -3, "LC getMin -3");
        s.pop();
        check(s.top() == 0, "LC top 0");
        check(s.getMin() == -2, "LC getMin -2");

        MinStack d = new MinStack();
        d.push(1000);
        d.push(1000);      // duplicate minimum outside the Integer cache range
        d.pop();
        check(d.getMin() == 1000, "duplicate min survives one pop");
        d.pop();
        boolean threw = false;
        try { d.getMin(); } catch (NoSuchElementException e) { threw = true; }
        check(threw, "empty getMin throws");
        threw = false;
        try { d.pop(); } catch (NoSuchElementException e) { threw = true; }
        check(threw, "empty pop throws");

        MinStack x = new MinStack();
        x.push(Integer.MAX_VALUE);
        x.push(Integer.MIN_VALUE);
        check(x.getMin() == Integer.MIN_VALUE, "extremes");
        x.pop();
        check(x.getMin() == Integer.MAX_VALUE, "extremes after pop");

        Random rnd = new Random(155);
        for (int t = 0; t < 2_000; t++) {
            MinStack ms = new MinStack();
            List<Integer> model = new ArrayList<>();
            for (int op = 0; op < 200; op++) {
                if (model.isEmpty() || rnd.nextInt(3) > 0) {
                    int v = rnd.nextInt(7) * 500 - 1500;   // many duplicates, some beyond the Integer cache
                    ms.push(v);
                    model.add(v);
                } else {
                    ms.pop();
                    model.remove(model.size() - 1);
                }
                if (!model.isEmpty()) {
                    check(ms.top() == model.get(model.size() - 1), "random top");
                    check(ms.getMin() == Collections.min(model), "random min");
                }
            }
        }
        System.out.println("Day04_MinStack: all " + checks + " checks passed");
    }
}
