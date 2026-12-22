import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Random;

public class Day04_NextGreaterCircular {

    // <snippet nextGreaterElements>
    /** For each i, the first strictly greater value walking forward circularly, else -1 (LC 503). */
    static int[] nextGreaterElements(int[] nums) {
        int n = nums.length;
        int[] answer = new int[n];
        Arrays.fill(answer, -1);
        Deque<Integer> unresolved = new ArrayDeque<>();  // indices with values non-increasing bottom->top
        for (int step = 0; step < 2 * n; step++) {        // second lap lets the tail "see" the prefix
            int value = nums[step % n];
            while (!unresolved.isEmpty() && nums[unresolved.peek()] < value) {
                answer[unresolved.pop()] = value;
            }
            if (step < n) unresolved.push(step);           // each index is pushed only once
        }
        return answer;
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    static int[] brute(int[] a) {
        int n = a.length;
        int[] r = new int[n];
        Arrays.fill(r, -1);
        for (int i = 0; i < n; i++) {
            for (int d = 1; d < n; d++) {
                if (a[(i + d) % n] > a[i]) { r[i] = a[(i + d) % n]; break; }
            }
        }
        return r;
    }

    public static void main(String[] args) {
        check(Arrays.equals(nextGreaterElements(new int[] {1, 2, 1}), new int[] {2, -1, 2}), "LC ex1");
        check(Arrays.equals(nextGreaterElements(new int[] {1, 2, 3, 4, 3}), new int[] {2, 3, 4, -1, 4}), "LC ex2");
        check(Arrays.equals(nextGreaterElements(new int[] {}), new int[] {}), "empty");
        check(Arrays.equals(nextGreaterElements(new int[] {5}), new int[] {-1}), "single");
        check(Arrays.equals(nextGreaterElements(new int[] {3, 3, 3}), new int[] {-1, -1, -1}), "all equal");
        Random rnd = new Random(503);
        for (int t = 0; t < 20_000; t++) {
            int[] a = new int[rnd.nextInt(25)];
            for (int i = 0; i < a.length; i++) a[i] = rnd.nextInt(7) - 3;
            check(Arrays.equals(nextGreaterElements(a), brute(a)), "random " + Arrays.toString(a));
        }
        System.out.println("Day04_NextGreaterCircular: all " + checks + " checks passed");
    }
}
