import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public class Day04_AsteroidCollision {

    // <snippet asteroidCollision>
    /** Sign = direction (+ right, - left), magnitude = size; non-zero, |a| small enough that -a does not overflow. */
    static int[] asteroidCollision(int[] asteroids) {
        Deque<Integer> survivors = new ArrayDeque<>();   // top = rightmost survivor so far
        for (int incoming : asteroids) {
            boolean incomingAlive = true;
            // Only a right-mover on the stack followed by a left-mover can collide.
            while (incomingAlive && incoming < 0 && !survivors.isEmpty() && survivors.peek() > 0) {
                int top = survivors.peek();
                if (top < -incoming) {
                    survivors.pop();                     // top explodes; incoming keeps moving left
                } else if (top == -incoming) {
                    survivors.pop();                     // both explode
                    incomingAlive = false;
                } else {
                    incomingAlive = false;               // incoming explodes
                }
            }
            if (incomingAlive) survivors.push(incoming);
        }
        int[] result = new int[survivors.size()];
        for (int i = result.length - 1; i >= 0; i--) result[i] = survivors.pop();  // stack top is the rightmost
        return result;
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    /** Brute: repeatedly resolve any adjacent (right-mover, left-mover) pair until none remain. */
    static int[] brute(int[] a) {
        List<Integer> list = new ArrayList<>();
        for (int x : a) list.add(x);
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int i = 0; i + 1 < list.size(); i++) {
                int l = list.get(i), r = list.get(i + 1);
                if (l > 0 && r < 0) {
                    if (l > -r) list.remove(i + 1);
                    else if (l < -r) list.remove(i);
                    else { list.remove(i + 1); list.remove(i); }
                    changed = true;
                    break;
                }
            }
        }
        return list.stream().mapToInt(Integer::intValue).toArray();
    }

    public static void main(String[] args) {
        check(Arrays.equals(asteroidCollision(new int[] {5, 10, -5}), new int[] {5, 10}), "LC ex1");
        check(Arrays.equals(asteroidCollision(new int[] {8, -8}), new int[] {}), "LC ex2");
        check(Arrays.equals(asteroidCollision(new int[] {10, 2, -5}), new int[] {10}), "LC ex3");
        check(Arrays.equals(asteroidCollision(new int[] {-2, -1, 1, 2}), new int[] {-2, -1, 1, 2}), "moving apart");
        check(Arrays.equals(asteroidCollision(new int[] {1, -2, -2, -2}), new int[] {-2, -2, -2}), "big left-mover");
        check(Arrays.equals(asteroidCollision(new int[] {}), new int[] {}), "empty");
        Random rnd = new Random(735);
        for (int t = 0; t < 50_000; t++) {
            int[] a = new int[rnd.nextInt(12)];
            for (int i = 0; i < a.length; i++) {
                int m = 1 + rnd.nextInt(4);
                a[i] = rnd.nextBoolean() ? m : -m;
            }
            check(Arrays.equals(asteroidCollision(a), brute(a)), "random " + Arrays.toString(a));
        }
        System.out.println("Day04_AsteroidCollision: all " + checks + " checks passed");
    }
}
