import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.PriorityQueue;
import java.util.Random;

// <snippet MedianFinder>
/** Running median of a stream (LC 295). addNum O(log n), findMedian O(1). */
final class MedianFinder {
    // Invariants: every value in lower <= every value in upper; lower.size() - upper.size() is 0 or 1.
    private final PriorityQueue<Integer> lower = new PriorityQueue<>(Comparator.reverseOrder()); // max-heap
    private final PriorityQueue<Integer> upper = new PriorityQueue<>();                          // min-heap

    void addNum(int value) {
        lower.offer(value);
        upper.offer(lower.poll());            // the largest of the low half moves up: ordering invariant holds
        if (upper.size() > lower.size()) {
            lower.offer(upper.poll());        // rebalance sizes: lower keeps the extra element
        }
    }

    double findMedian() {
        if (lower.isEmpty()) throw new NoSuchElementException("no values yet");
        if (lower.size() > upper.size()) return lower.peek();
        return ((long) lower.peek() + upper.peek()) / 2.0;   // long: int sum could overflow
    }
}
// </snippet>

public class Day05_MedianFinder {
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        MedianFinder m = new MedianFinder();
        m.addNum(1);
        m.addNum(2);
        check(m.findMedian() == 1.5, "LC 1.5");
        m.addNum(3);
        check(m.findMedian() == 2.0, "LC 2.0");
        boolean threw = false;
        try { new MedianFinder().findMedian(); } catch (NoSuchElementException e) { threw = true; }
        check(threw, "empty throws");
        MedianFinder big = new MedianFinder();
        big.addNum(Integer.MAX_VALUE);
        big.addNum(Integer.MAX_VALUE);
        check(big.findMedian() == Integer.MAX_VALUE, "no overflow on MAX+MAX");
        MedianFinder neg = new MedianFinder();
        neg.addNum(-1);
        neg.addNum(-2);
        check(neg.findMedian() == -1.5, "negatives");
        Random rnd = new Random(295);
        for (int t = 0; t < 2_000; t++) {
            MedianFinder mf = new MedianFinder();
            List<Integer> all = new ArrayList<>();
            for (int i = 0; i < 100; i++) {
                int v = rnd.nextInt(50) - 25;
                mf.addNum(v);
                all.add(v);
                List<Integer> s = new ArrayList<>(all);
                Collections.sort(s);
                int n = s.size();
                double exp = n % 2 == 1 ? s.get(n / 2) : ((long) s.get(n / 2 - 1) + s.get(n / 2)) / 2.0;
                check(mf.findMedian() == exp, "random median");
            }
        }
        System.out.println("Day05_MedianFinder: all " + checks + " checks passed");
    }
}
