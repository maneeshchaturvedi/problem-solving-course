import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;

public class Day05_TaskScheduler {

    // <snippet leastIntervalSimulation>
    /** Greedy simulation: each tick run the ready task type with the most tasks left. O(T log 26) for T ticks. */
    static int leastIntervalSimulation(char[] tasks, int cooldown) {
        int[] counts = new int[26];
        for (char t : tasks) counts[t - 'A']++;
        PriorityQueue<Integer> ready = new PriorityQueue<>(Collections.reverseOrder());  // remaining counts
        for (int c : counts) if (c > 0) ready.offer(c);
        Deque<int[]> cooling = new ArrayDeque<>();   // {remaining, lastTickOfCooldown}; FIFO = release order
        int tick = 0;
        while (!ready.isEmpty() || !cooling.isEmpty()) {
            tick++;
            if (!ready.isEmpty()) {
                int remaining = ready.poll() - 1;          // run one task of the most frequent type
                if (remaining > 0) cooling.offerLast(new int[] {remaining, tick + cooldown});
            }                                              // else: this tick is idle
            if (!cooling.isEmpty() && cooling.peekFirst()[1] == tick) {
                ready.offer(cooling.pollFirst()[0]);       // eligible again from the next tick
            }
        }
        return tick;
    }
    // </snippet>

    // <snippet leastInterval>
    /** Closed form, O(T): frames of (cooldown + 1) slots built around the most frequent type(s). */
    static int leastInterval(char[] tasks, int cooldown) {
        int[] counts = new int[26];
        for (char t : tasks) counts[t - 'A']++;
        int maxCount = 0;
        int typesWithMaxCount = 0;
        for (int c : counts) {
            if (c > maxCount) {
                maxCount = c;
                typesWithMaxCount = 1;
            } else if (c == maxCount && c > 0) {
                typesWithMaxCount++;
            }
        }
        if (maxCount == 0) return 0;
        int framed = (maxCount - 1) * (cooldown + 1) + typesWithMaxCount;
        return Math.max(tasks.length, framed);   // if other tasks overflow the idle slots, no idling is needed
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    /** Exhaustive optimum for tiny inputs: shortest schedule over (remaining counts, cooldown left) states. */
    static int exhaustive(char[] tasks, int n) {
        int[] counts = new int[26];
        for (char t : tasks) counts[t - 'A']++;
        int[] cool = new int[26];
        return search(counts, cool, n, new HashMap<>());
    }

    private static int search(int[] counts, int[] cool, int n, Map<String, Integer> memo) {
        boolean done = true;
        for (int c : counts) if (c > 0) { done = false; break; }
        if (done) return 0;
        String key = Arrays.toString(counts) + Arrays.toString(cool);
        Integer cached = memo.get(key);
        if (cached != null) return cached;
        int best = Integer.MAX_VALUE;
        int[] nextCool = new int[26];
        for (int i = 0; i < 26; i++) nextCool[i] = Math.max(0, cool[i] - 1);
        boolean anyRunnable = false;
        for (int i = 0; i < 26; i++) {
            if (counts[i] > 0 && cool[i] == 0) {
                anyRunnable = true;
                counts[i]--;
                int saved = nextCool[i];
                nextCool[i] = n;
                best = Math.min(best, 1 + search(counts, nextCool.clone(), n, memo));
                nextCool[i] = saved;
                counts[i]++;
            }
        }
        boolean anyCooling = false;
        for (int c : cool) if (c > 0) { anyCooling = true; break; }
        if (anyCooling || !anyRunnable) {
            best = Math.min(best, 1 + search(counts, nextCool, n, memo));   // voluntary idle is also explored
        }
        memo.put(key, best);
        return best;
    }

    public static void main(String[] args) {
        check(leastInterval("AAABBB".toCharArray(), 2) == 8, "LC ex1");
        check(leastIntervalSimulation("AAABBB".toCharArray(), 2) == 8, "LC ex1 simulation (traced in the markdown)");
        check(leastInterval("ACABDB".toCharArray(), 1) == 6, "LC ex2");
        check(leastInterval("AAABBB".toCharArray(), 3) == 10, "LC ex3");
        check(leastInterval("AAABBB".toCharArray(), 0) == 6, "no cooldown");
        check(leastInterval("".toCharArray(), 5) == 0 && leastIntervalSimulation("".toCharArray(), 5) == 0, "empty");
        check(leastInterval("A".toCharArray(), 100) == 1, "single");
        check(leastInterval("AAAA".toCharArray(), 2) == 10, "one type");
        check(leastInterval("AAABBBCCDDEE".toCharArray(), 2) == 12, "enough fillers: no idle");
        Random rnd = new Random(621);
        for (int t = 0; t < 3_000; t++) {
            int len = rnd.nextInt(8);
            char[] tasks = new char[len];
            for (int i = 0; i < len; i++) tasks[i] = (char) ('A' + rnd.nextInt(3));
            int n = rnd.nextInt(4);
            int formula = leastInterval(tasks, n);
            check(formula == leastIntervalSimulation(tasks, n), "formula vs simulation " + new String(tasks) + " n=" + n);
            check(formula == exhaustive(tasks, n), "formula vs exhaustive " + new String(tasks) + " n=" + n);
        }
        for (int t = 0; t < 3_000; t++) {
            int len = rnd.nextInt(200);
            char[] tasks = new char[len];
            for (int i = 0; i < len; i++) tasks[i] = (char) ('A' + rnd.nextInt(1 + rnd.nextInt(26)));
            int n = rnd.nextInt(30);
            check(leastInterval(tasks, n) == leastIntervalSimulation(tasks, n), "large formula vs simulation");
        }
        System.out.println("Day05_TaskScheduler: all " + checks + " checks passed");
    }
}
