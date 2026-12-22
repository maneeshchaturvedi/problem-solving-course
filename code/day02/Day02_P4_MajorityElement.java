import java.util.*;

/** Exercise 4: Majority Element (LeetCode 169) with Boyer-Moore voting. */
public class Day02_P4_MajorityElement {

    // @begin solution
    /** Precondition: some value occurs more than n/2 times. O(n) time, O(1) space. */
    static int majority(int[] votes) {
        int candidate = 0;
        int count = 0;
        for (int v : votes) {
            if (count == 0) {
                candidate = v;         // previous prefix cancelled out completely; start afresh
            }
            count += (v == candidate) ? 1 : -1;
        }
        return candidate;
    }

    /** Without the precondition: verify with a second pass. */
    static OptionalInt majorityIfExists(int[] votes) {
        int candidate = majority(votes);
        int occurrences = 0;
        for (int v : votes) {
            if (v == candidate) {
                occurrences++;
            }
        }
        return occurrences > votes.length / 2 ? OptionalInt.of(candidate) : OptionalInt.empty();
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static OptionalInt brute(int[] a) {
        Map<Integer, Integer> f = new HashMap<>();
        for (int x : a) f.merge(x, 1, Integer::sum);
        for (var e : f.entrySet()) if (e.getValue() > a.length / 2) return OptionalInt.of(e.getKey());
        return OptionalInt.empty();
    }

    public static void main(String[] args) {
        // Sample input/output of Exercise 4: every row asserted exactly.
        check(majority(new int[] {2, 2, 1, 1, 1, 2, 2}) == 2, "table row 1");
        check(majority(new int[] {3, 2, 3}) == 3, "table row 2");
        check(majority(new int[] {-7}) == -7, "table row 3");
        check(majorityIfExists(new int[] {1, 2, 1}).equals(OptionalInt.of(1)), "table row 4");
        check(majorityIfExists(new int[] {1, 2}).equals(OptionalInt.empty()), "table row 5");
        check(majorityIfExists(new int[] {}).equals(OptionalInt.empty()), "table row 6");
        check(majority(new int[] {1, 2}) == 1, "prose: unverified candidate for [1, 2] is 1");

        check(majority(new int[] {3, 2, 3}) == 3, "LC ex1");
        check(majority(new int[] {2, 2, 1, 1, 1, 2, 2}) == 2, "LC ex2");
        check(majority(new int[] {-7}) == -7, "single negative");
        check(majorityIfExists(new int[] {1, 2}).isEmpty(), "no majority (tie)");
        check(majorityIfExists(new int[] {}).isEmpty(), "empty");
        Random rnd = new Random(13);
        for (int iter = 0; iter < 30000; iter++) {
            int n = rnd.nextInt(12);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(3) - 1;
            OptionalInt b = brute(a);
            check(majorityIfExists(a).equals(b), "random verify " + Arrays.toString(a));
            if (b.isPresent()) check(majority(a) == b.getAsInt(), "random candidate " + Arrays.toString(a));
        }
        System.out.println("PASS Day02_P4_MajorityElement (" + checks + " checks)");
    }
}
