import java.util.*;

/** LC 904 Fruit Into Baskets: longest contiguous run containing at most 2 distinct values. */
public class Day03_P4_FruitIntoBaskets {

    // @begin solution
    static int totalFruit(int[] fruits) {
        Map<Integer, Integer> countInWindow = new HashMap<>();
        int best = 0, left = 0;
        for (int right = 0; right < fruits.length; right++) {
            countInWindow.merge(fruits[right], 1, Integer::sum);
            while (countInWindow.size() > 2) {
                int out = fruits[left++];
                if (countInWindow.merge(out, -1, Integer::sum) == 0) {
                    countInWindow.remove(out);
                }
            }
            best = Math.max(best, right - left + 1);
        }
        return best;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static int brute(int[] a) {
        int best = 0;
        for (int i = 0; i < a.length; i++) {
            Set<Integer> d = new HashSet<>();
            for (int j = i; j < a.length; j++) {
                d.add(a[j]);
                if (d.size() > 2) break;
                best = Math.max(best, j - i + 1);
            }
        }
        return best;
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Exercise 4 in the chapter: every row asserted exactly.
        check(totalFruit(new int[] {1, 2, 3, 2, 2}) == 4, "table row 1");
        check(totalFruit(new int[] {1, 2, 1}) == 3, "table row 2");
        check(totalFruit(new int[] {0, 1, 2, 2}) == 3, "table row 3");
        check(totalFruit(new int[] {3, 3, 3, 1, 2, 1, 1, 2, 3, 3, 4}) == 5, "table row 4");
        check(totalFruit(new int[] {5}) == 1, "table row 5");
        check(totalFruit(new int[] {}) == 0, "table row 6");

        check(totalFruit(new int[] {1, 2, 1}) == 3, "LC ex1");
        check(totalFruit(new int[] {0, 1, 2, 2}) == 3, "LC ex2");
        check(totalFruit(new int[] {1, 2, 3, 2, 2}) == 4, "LC ex3");
        check(totalFruit(new int[] {}) == 0 && totalFruit(new int[] {5}) == 1, "empty/single");
        Random rnd = new Random(44);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(14);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(4);
            check(totalFruit(a) == brute(a), "random " + Arrays.toString(a));
        }
        System.out.println("PASS Day03_P4_FruitIntoBaskets (" + checks + " checks)");
    }
}
