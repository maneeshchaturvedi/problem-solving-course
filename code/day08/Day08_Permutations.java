import java.util.*;

/** LC 46 Permutations and LC 47 Permutations II (input may contain duplicates). */
public class Day08_Permutations {

    // >>> permutations
    /** LC 46: all orderings of distinct values. n! leaves, O(n) copy at each. */
    static List<List<Integer>> permute(int[] nums) {
        List<List<Integer>> out = new ArrayList<>();
        if (nums == null) return out;
        permuteInto(nums, new boolean[nums.length], new ArrayList<>(), out);
        return out;
    }

    private static void permuteInto(int[] nums, boolean[] used, List<Integer> path, List<List<Integer>> out) {
        if (path.size() == nums.length) {
            out.add(new ArrayList<>(path));
            return;
        }
        for (int i = 0; i < nums.length; i++) {          // any unused index may go next
            if (used[i]) continue;
            used[i] = true;                              // choose
            path.add(nums[i]);
            permuteInto(nums, used, path, out);          // explore
            path.remove(path.size() - 1);                // un-choose: undo BOTH pieces of state
            used[i] = false;
        }
    }
    // <<< permutations

    // >>> permutations-ii
    /** LC 47: distinct orderings of a multiset. Among equal values, only use them left to right. */
    static List<List<Integer>> permuteUnique(int[] nums) {
        List<List<Integer>> out = new ArrayList<>();
        if (nums == null) return out;
        int[] a = nums.clone();
        Arrays.sort(a);                                  // equal values become adjacent
        permuteUniqueInto(a, new boolean[a.length], new ArrayList<>(), out);
        return out;
    }

    private static void permuteUniqueInto(int[] a, boolean[] used, List<Integer> path, List<List<Integer>> out) {
        if (path.size() == a.length) {
            out.add(new ArrayList<>(path));
            return;
        }
        for (int i = 0; i < a.length; i++) {
            if (used[i]) continue;
            // a[i] equals an earlier copy that is NOT in the path: placing a[i] here would
            // duplicate the branch where that earlier copy was placed here instead.
            if (i > 0 && a[i] == a[i - 1] && !used[i - 1]) continue;
            used[i] = true;
            path.add(a[i]);
            permuteUniqueInto(a, used, path, out);
            path.remove(path.size() - 1);
            used[i] = false;
        }
    }
    // <<< permutations-ii

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static long factorial(int n) {
        long f = 1;
        for (int i = 2; i <= n; i++) f *= i;
        return f;
    }

    /** Brute force: Heap's-style swap permutations over indices, then map to values. */
    private static void swapPerms(int[] a, int k, List<List<Integer>> out) {
        if (k == a.length) {
            List<Integer> p = new ArrayList<>();
            for (int v : a) p.add(v);
            out.add(p);
            return;
        }
        for (int i = k; i < a.length; i++) {
            int t = a[k]; a[k] = a[i]; a[i] = t;
            swapPerms(a, k + 1, out);
            t = a[k]; a[k] = a[i]; a[i] = t;
        }
    }

    private static boolean isPermutationOf(List<Integer> p, int[] nums) {
        int[] sortedP = p.stream().mapToInt(Integer::intValue).sorted().toArray();
        int[] sortedN = nums.clone();
        Arrays.sort(sortedN);
        return Arrays.equals(sortedP, sortedN);
    }

    public static void main(String[] args) {
        check(permute(new int[]{1, 2, 3}).toString()
                .equals("[[1, 2, 3], [1, 3, 2], [2, 1, 3], [2, 3, 1], [3, 1, 2], [3, 2, 1]]"), "LC 46 example");
        check(permute(new int[]{}).toString().equals("[[]]"), "empty -> one empty permutation");
        check(permute(new int[]{7}).toString().equals("[[7]]"), "single");
        check(permute(null).isEmpty(), "null");
        check(permuteUnique(new int[]{1, 1, 2}).toString().equals("[[1, 1, 2], [1, 2, 1], [2, 1, 1]]"), "LC 47 example");
        check(permuteUnique(new int[]{2, 2, 2}).size() == 1, "all equal");
        check(permuteUnique(new int[]{2, 2, 2}).toString().equals("[[2, 2, 2]]"), "all equal: exact output");

        Random rnd = new Random(46);
        for (int trial = 0; trial < 400; trial++) {
            int n = rnd.nextInt(7);
            int[] distinct = rnd.ints(-50, 50).distinct().limit(n).toArray();
            List<List<Integer>> got = permute(distinct);
            check(got.size() == factorial(n), "n! results");
            check(new HashSet<>(got).size() == got.size(), "all distinct");
            for (List<Integer> p : got) check(isPermutationOf(p, distinct), "each is a permutation");

            int[] dup = new int[n];
            for (int i = 0; i < n; i++) dup[i] = rnd.nextInt(3);
            List<List<Integer>> brute = new ArrayList<>();
            swapPerms(dup.clone(), 0, brute);
            Set<List<Integer>> expect = new HashSet<>(brute);
            List<List<Integer>> uniq = permuteUnique(dup);
            check(uniq.size() == expect.size(), "permuteUnique count");
            check(new HashSet<>(uniq).equals(expect), "permuteUnique set equals dedup(brute)");
        }
        System.out.println("Day08_Permutations: all tests passed");
    }
}
