import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Random;

public class Day04_DailyTemperatures {

    // <snippet dailyTemperatures>
    /** answer[i] = days from day i until a strictly warmer day, or 0 if none (LC 739). */
    static int[] dailyTemperatures(int[] temps) {
        int n = temps.length;
        int[] answer = new int[n];                      // default 0 = "no warmer day ahead"
        Deque<Integer> unresolved = new ArrayDeque<>(); // indices; temps non-increasing from bottom to top
        for (int i = 0; i < n; i++) {
            // temps[i] is the first strictly higher value for every smaller index on top of the stack.
            while (!unresolved.isEmpty() && temps[unresolved.peek()] < temps[i]) {
                int j = unresolved.pop();
                answer[j] = i - j;
            }
            unresolved.push(i);
        }
        return answer;  // indices still on the stack keep 0
    }
    // </snippet>

    // <snippet dailyTemperaturesArrayStack>
    /** Same algorithm with a primitive int[] stack: no Integer boxing, better cache behaviour. */
    static int[] dailyTemperaturesArrayStack(int[] temps) {
        int n = temps.length;
        int[] answer = new int[n];
        int[] stack = new int[n];
        int top = -1;                                   // stack[0..top] holds unresolved indices
        for (int i = 0; i < n; i++) {
            while (top >= 0 && temps[stack[top]] < temps[i]) {
                int j = stack[top--];
                answer[j] = i - j;
            }
            stack[++top] = i;
        }
        return answer;
    }
    // </snippet>

    // ---------------- test harness ----------------
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    static int[] brute(int[] v) {
        int[] w = new int[v.length];
        for (int i = 0; i < v.length; i++) {
            for (int j = i + 1; j < v.length; j++) {
                if (v[j] > v[i]) { w[i] = j - i; break; }
            }
        }
        return w;
    }

    public static void main(String[] args) {
        check(Arrays.equals(dailyTemperatures(new int[] {73, 74, 75, 71, 69, 72, 76, 73}),
            new int[] {1, 1, 4, 2, 1, 1, 0, 0}), "LC example 1");
        check(Arrays.equals(dailyTemperatures(new int[] {30, 40, 50, 60}), new int[] {1, 1, 1, 0}), "increasing");
        check(Arrays.equals(dailyTemperatures(new int[] {30, 60, 90}), new int[] {1, 1, 0}), "LC example 3");
        check(Arrays.equals(dailyTemperatures(new int[] {}), new int[] {}), "empty");
        check(Arrays.equals(dailyTemperatures(new int[] {5}), new int[] {0}), "single");
        check(Arrays.equals(dailyTemperatures(new int[] {5, 5, 5, 6}), new int[] {3, 2, 1, 0}), "ties need strictly higher");
        check(Arrays.equals(dailyTemperatures(new int[] {9, 8, 7}), new int[] {0, 0, 0}), "decreasing");
        check(Arrays.equals(dailyTemperatures(new int[] {-3, -1, -2, 0}), new int[] {1, 2, 1, 0}), "negatives");
        Random rnd = new Random(739);
        for (int t = 0; t < 20_000; t++) {
            int n = rnd.nextInt(40);
            int[] v = new int[n];
            for (int i = 0; i < n; i++) v[i] = rnd.nextInt(10) - 3;
            int[] expected = brute(v);
            check(Arrays.equals(dailyTemperatures(v), expected), "random deque " + Arrays.toString(v));
            check(Arrays.equals(dailyTemperaturesArrayStack(v), expected), "random array " + Arrays.toString(v));
        }
        System.out.println("Day04_DailyTemperatures: all " + checks + " checks passed");
    }
}
