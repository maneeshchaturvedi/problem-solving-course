import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

// <snippet CircularQueue>
/** Fixed-capacity FIFO ring buffer (LC 622: enQueue/deQueue/Front/Rear renamed to Java style). */
final class CircularQueue {
    private final int[] slots;
    private int head;     // index of the front element (meaningful when size > 0)
    private int size;     // tracking size avoids the "head == tail: empty or full?" ambiguity

    CircularQueue(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive");
        slots = new int[capacity];
    }

    boolean enqueue(int value) {
        if (isFull()) return false;
        slots[(head + size) % slots.length] = value;
        size++;
        return true;
    }

    boolean dequeue() {
        if (isEmpty()) return false;
        head = (head + 1) % slots.length;
        size--;
        return true;
    }

    int front() {
        return isEmpty() ? -1 : slots[head];
    }

    int rear() {
        return isEmpty() ? -1 : slots[(head + size - 1) % slots.length];
    }

    boolean isEmpty() {
        return size == 0;
    }

    boolean isFull() {
        return size == slots.length;
    }
}
// </snippet>

public class Day04_CircularQueue {
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        CircularQueue q = new CircularQueue(3);
        check(q.enqueue(1) && q.enqueue(2) && q.enqueue(3), "LC enqueue x3");
        check(!q.enqueue(4), "LC full");
        check(q.rear() == 3 && q.isFull(), "LC rear 3");
        check(q.dequeue() && q.enqueue(4) && q.rear() == 4, "LC wrap");
        check(q.front() == 2, "front after wrap");
        CircularQueue e = new CircularQueue(1);
        check(e.isEmpty() && e.front() == -1 && e.rear() == -1 && !e.dequeue(), "empty");
        check(e.enqueue(9) && e.isFull() && e.front() == 9 && e.rear() == 9, "capacity 1");
        Random rnd = new Random(622);
        for (int t = 0; t < 2_000; t++) {
            int cap = 1 + rnd.nextInt(6);
            CircularQueue cq = new CircularQueue(cap);
            Deque<Integer> model = new ArrayDeque<>();
            for (int op = 0; op < 300; op++) {
                if (rnd.nextBoolean()) {
                    int v = rnd.nextInt(100);
                    boolean ok = model.size() < cap;
                    if (ok) model.offerLast(v);
                    check(cq.enqueue(v) == ok, "random enqueue");
                } else {
                    boolean ok = !model.isEmpty();
                    if (ok) model.pollFirst();
                    check(cq.dequeue() == ok, "random dequeue");
                }
                check(cq.front() == (model.isEmpty() ? -1 : model.peekFirst()), "random front");
                check(cq.rear() == (model.isEmpty() ? -1 : model.peekLast()), "random rear");
                check(cq.isEmpty() == model.isEmpty() && cq.isFull() == (model.size() == cap), "random flags");
            }
        }
        System.out.println("Day04_CircularQueue: all " + checks + " checks passed");
    }
}
