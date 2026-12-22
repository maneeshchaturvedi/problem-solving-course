import java.util.*;

/** LC 78 Subsets and LC 90 Subsets II, plus the classic "forgot to copy the path" bug. */
public class Day08_Subsets {

    // >>> subsets
    /** LC 78: every subset of distinct values. Each recursion node IS a subset. */
    static List<List<Integer>> subsets(int[] nums) {
        List<List<Integer>> out = new ArrayList<>();
        if (nums == null) return out;
        collect(nums, 0, new ArrayList<>(), out);
        return out;
    }

    private static void collect(int[] nums, int start, List<Integer> path, List<List<Integer>> out) {
        out.add(new ArrayList<>(path));                  // record at every node, not only at leaves
        for (int i = start; i < nums.length; i++) {
            path.add(nums[i]);                           // choose nums[i]
            collect(nums, i + 1, path, out);             // explore: only indices after i (no reordering)
            path.remove(path.size() - 1);                // un-choose
        }
    }
    // <<< subsets

    // >>> subsets-ii
    /** LC 90: subsets of a multiset with no duplicate subsets. Sort, then skip equal siblings. */
    static List<List<Integer>> subsetsWithDup(int[] nums) {
        List<List<Integer>> out = new ArrayList<>();
        if (nums == null) return out;
        int[] a = nums.clone();                          // do not reorder the caller's array
        Arrays.sort(a);
        collectDistinct(a, 0, new ArrayList<>(), out);
        return out;
    }

    private static void collectDistinct(int[] a, int start, List<Integer> path, List<List<Integer>> out) {
        out.add(new ArrayList<>(path));
        for (int i = start; i < a.length; i++) {
            if (i > start && a[i] == a[i - 1]) continue; // this value was already tried at this depth
            path.add(a[i]);
            collectDistinct(a, i + 1, path, out);
            path.remove(path.size() - 1);
        }
    }
    // <<< subsets-ii

    // >>> subsets-bitmask
    /** Iterative alternative for n <= 30: bit i of mask says "include nums[i]". */
    static List<List<Integer>> subsetsBitmask(int[] nums) {
        int n = nums.length;
        if (n > 30) throw new IllegalArgumentException("2^n subsets will not fit in memory anyway");
        List<List<Integer>> out = new ArrayList<>(1 << n);
        for (int mask = 0; mask < (1 << n); mask++) {
            List<Integer> subset = new ArrayList<>(Integer.bitCount(mask));
            for (int i = 0; i < n; i++) {
                if ((mask & (1 << i)) != 0) subset.add(nums[i]);
            }
            out.add(subset);
        }
        return out;
    }
    // <<< subsets-bitmask

    // >>> subsets-bug
    /** BUG: stores the same mutable list 2^n times; after unwinding, every entry is []. */
    static List<List<Integer>> subsetsBuggy(int[] nums) {
        List<List<Integer>> out = new ArrayList<>();
        collectBuggy(nums, 0, new ArrayList<>(), out);
        return out;
    }

    private static void collectBuggy(int[] nums, int start, List<Integer> path, List<List<Integer>> out) {
        out.add(path);                                   // should be new ArrayList<>(path)
        for (int i = start; i < nums.length; i++) {
            path.add(nums[i]);
            collectBuggy(nums, i + 1, path, out);
            path.remove(path.size() - 1);
        }
    }
    // <<< subsets-bug

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    /** Canonical multiset-of-multisets: sort inside each subset, then sort the list of subsets. */
    private static List<List<Integer>> canon(List<List<Integer>> sets) {
        List<List<Integer>> c = new ArrayList<>();
        for (List<Integer> s : sets) {
            List<Integer> copy = new ArrayList<>(s);
            Collections.sort(copy);
            c.add(copy);
        }
        c.sort((x, y) -> {
            if (x.size() != y.size()) return Integer.compare(x.size(), y.size());
            for (int i = 0; i < x.size(); i++) {
                int cmp = Integer.compare(x.get(i), y.get(i));
                if (cmp != 0) return cmp;
            }
            return 0;
        });
        return c;
    }

    public static void main(String[] args) {
        check(subsets(new int[]{1, 2, 3}).toString()
                .equals("[[], [1], [1, 2], [1, 2, 3], [1, 3], [2], [2, 3], [3]]"), "subsets example order");
        check(subsets(new int[]{}).toString().equals("[[]]"), "empty input -> [[]]");
        check(subsets(null).isEmpty(), "null input");
        check(subsets(new int[]{-5}).toString().equals("[[], [-5]]"), "single negative");

        check(subsetsWithDup(new int[]{1, 2, 2}).toString()
                .equals("[[], [1], [1, 2], [1, 2, 2], [2], [2, 2]]"), "subsets II example");
        check(subsetsWithDup(new int[]{2, 2, 2}).toString().equals("[[], [2], [2, 2], [2, 2, 2]]"), "all equal");
        check(subsetsWithDup(new int[]{2, 1, 2}).toString()
                .equals("[[], [1], [1, 2], [1, 2, 2], [2], [2, 2]]"), "subsets II: unsorted input");
        int[] original = {3, 1, 2};
        subsetsWithDup(original);
        check(Arrays.equals(original, new int[]{3, 1, 2}), "input not mutated");

        List<List<Integer>> buggy = subsetsBuggy(new int[]{1, 2, 3});
        check(buggy.size() == 8, "buggy has right count");
        for (List<Integer> s : buggy) check(s.isEmpty(), "buggy: every entry aliases the emptied path");

        Random rnd = new Random(78);
        for (int trial = 0; trial < 1500; trial++) {
            int n = rnd.nextInt(9);
            // distinct values for LC 78
            List<Integer> pool = new ArrayList<>();
            for (int v = -10; v <= 10; v++) pool.add(v);
            Collections.shuffle(pool, rnd);
            int[] distinct = new int[n];
            for (int i = 0; i < n; i++) distinct[i] = pool.get(i);
            check(canon(subsets(distinct)).equals(canon(subsetsBitmask(distinct))), "subsets vs bitmask");
            check(subsets(distinct).size() == (1 << n), "2^n subsets");

            // values with many duplicates for LC 90
            int[] dup = new int[n];
            for (int i = 0; i < n; i++) dup[i] = rnd.nextInt(3) - 1;
            List<List<Integer>> expect = canon(new ArrayList<>(new HashSet<>(canon(subsetsBitmask(dup)))));
            List<List<Integer>> got = subsetsWithDup(dup);
            check(new HashSet<>(got).size() == got.size(), "no duplicate subsets");
            check(canon(got).equals(expect), "subsetsWithDup vs dedup(bitmask)");
        }
        System.out.println("Day08_Subsets: all tests passed");
    }
}
