import java.util.*;

/** Demonstrations: subtraction comparators overflow; object sorts are stable; comparator composition. */
public class Day03_SortMechanics {

    // @begin comparators
    /** BROKEN: a[0] - b[0] overflows when the operands have opposite signs and large magnitude. */
    static final Comparator<int[]> BY_START_BROKEN = (a, b) -> a[0] - b[0];

    /** Correct: Integer.compare never overflows. */
    static final Comparator<int[]> BY_START = (a, b) -> Integer.compare(a[0], b[0]);

    /** Correct and composable: by start, then by end. */
    static final Comparator<int[]> BY_START_THEN_END =
        Comparator.<int[]>comparingInt(a -> a[0]).thenComparingInt(a -> a[1]);
    // @end

    // @begin stable
    record Item(String group, int time) { }

    /** Sorting by group keeps the existing time order within a group, because List.sort is stable. */
    static List<Item> byGroupKeepingTimeOrder(List<Item> itemsSortedByTime) {
        List<Item> copy = new ArrayList<>(itemsSortedByTime);
        copy.sort(Comparator.comparing(Item::group));
        return copy;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        int[] low = {Integer.MIN_VALUE, 0}, one = {1, 0};
        check(BY_START_BROKEN.compare(low, one) > 0, "broken comparator claims MIN_VALUE > 1 (overflow)");
        check(BY_START.compare(low, one) < 0, "Integer.compare is correct");
        int[][] arr = {{1, 5}, {Integer.MIN_VALUE, 3}, {1, 2}, {Integer.MAX_VALUE, 0}};
        int[][] sorted = arr.clone();
        Arrays.sort(sorted, BY_START_THEN_END);
        check(sorted[0][0] == Integer.MIN_VALUE && sorted[1][1] == 2 && sorted[2][1] == 5 && sorted[3][0] == Integer.MAX_VALUE,
              "composed comparator");
        int[][] bad = arr.clone();
        Arrays.sort(bad, BY_START_BROKEN);
        check(bad[0][0] != Integer.MIN_VALUE, "broken comparator misorders");

        List<Item> byTime = List.of(new Item("beta", 1), new Item("gamma", 2), new Item("beta", 3),
                                    new Item("gamma", 4), new Item("alpha", 5));
        List<Item> grouped = byGroupKeepingTimeOrder(byTime);
        check(grouped.equals(List.of(new Item("alpha", 5), new Item("beta", 1), new Item("beta", 3),
                                     new Item("gamma", 2), new Item("gamma", 4))), "stable sort");
        Random rnd = new Random(22);
        for (int iter = 0; iter < 2000; iter++) {
            List<Item> ts = new ArrayList<>();
            for (int i = 0; i < 30; i++) ts.add(new Item("group" + rnd.nextInt(4), i));
            List<Item> g = byGroupKeepingTimeOrder(ts);
            for (int i = 1; i < g.size(); i++) {
                if (g.get(i).group().equals(g.get(i - 1).group())) check(g.get(i - 1).time() < g.get(i).time(), "stability");
            }
        }
        System.out.println("PASS Day03_SortMechanics (" + checks + " checks)");
    }
}
