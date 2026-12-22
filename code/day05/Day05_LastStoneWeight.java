import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;

public class Day05_LastStoneWeight {

    // <snippet lastStoneWeight>
    /** LC 1046. Smash the two heaviest; survivor weight y - x goes back. O(n log n). */
    static int lastStoneWeight(int[] stones) {
        PriorityQueue<Integer> heaviest = new PriorityQueue<>(Collections.reverseOrder());
        for (int s : stones) heaviest.offer(s);
        while (heaviest.size() > 1) {
            int y = heaviest.poll();
            int x = heaviest.poll();          // x <= y
            if (y != x) heaviest.offer(y - x);
        }
        return heaviest.isEmpty() ? 0 : heaviest.peek();
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    static int brute(int[] stones) {
        List<Integer> l = new ArrayList<>();
        for (int s : stones) l.add(s);
        while (l.size() > 1) {
            Collections.sort(l);
            int y = l.remove(l.size() - 1), x = l.remove(l.size() - 1);
            if (y != x) l.add(y - x);
        }
        return l.isEmpty() ? 0 : l.get(0);
    }

    public static void main(String[] args) {
        check(lastStoneWeight(new int[] {2, 7, 4, 1, 8, 1}) == 1, "LC ex1");
        check(lastStoneWeight(new int[] {1}) == 1, "LC ex2");
        check(lastStoneWeight(new int[] {}) == 0, "empty");
        check(lastStoneWeight(new int[] {5, 5}) == 0, "annihilate");
        Random rnd = new Random(1046);
        for (int t = 0; t < 20_000; t++) {
            int[] a = new int[rnd.nextInt(15)];
            for (int i = 0; i < a.length; i++) a[i] = 1 + rnd.nextInt(30);
            check(lastStoneWeight(a) == brute(a), "random");
        }
        System.out.println("Day05_LastStoneWeight: all " + checks + " checks passed");
    }
}
