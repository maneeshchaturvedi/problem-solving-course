import java.util.*;

/** Problem 2: First Unique Character in a String (LeetCode 387) and its streaming form, First Unique Number (LeetCode 1429). */
public class Day02_FirstUnique {

    // @begin static
    /** LeetCode 387: index of the first character that occurs exactly once, or -1. Assumes s matches [a-z]*. */
    static int firstUniqueCharIndex(String s) {
        int[] counts = new int[26];
        for (int i = 0; i < s.length(); i++) {
            counts[s.charAt(i) - 'a']++;
        }
        for (int i = 0; i < s.length(); i++) {
            if (counts[s.charAt(i) - 'a'] == 1) {
                return i;
            }
        }
        return -1;
    }
    // @end

    // @begin stream
    /**
     * Streaming version: ids arrive over time; at any moment report the earliest id
     * (by first arrival) that has arrived exactly once. O(1) expected per operation.
     */
    static final class FirstUniqueStream {
        private final Set<String> seen = new HashSet<>();
        // LinkedHashSet is a LinkedHashMap underneath: hash lookup + a doubly linked list in insertion order,
        // so both remove(id) and "oldest remaining" are O(1).
        private final LinkedHashSet<String> uniques = new LinkedHashSet<>();

        void add(String id) {
            if (seen.add(id)) {
                uniques.add(id);        // first arrival: candidate, appended at the tail
            } else {
                uniques.remove(id);     // second (or later) arrival: never unique again
            }
        }

        Optional<String> firstUnique() {
            return uniques.isEmpty() ? Optional.empty() : Optional.of(uniques.getFirst());   // Java 21 SequencedSet
        }
    }
    // @end

    // ---------------------------------------------------------------- tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static int bruteIndex(String s) {
        for (int i = 0; i < s.length(); i++) {
            int c = 0;
            for (int j = 0; j < s.length(); j++) if (s.charAt(j) == s.charAt(i)) c++;
            if (c == 1) return i;
        }
        return -1;
    }

    static Optional<String> bruteStream(List<String> events) {
        for (String e : events) {
            if (Collections.frequency(events, e) == 1) return Optional.of(e);
        }
        return Optional.empty();
    }

    public static void main(String[] args) {
        // Sample input/output of Problem 2: every row asserted exactly.
        check(firstUniqueCharIndex("leetcode") == 0, "table row 1");
        check(firstUniqueCharIndex("loveleetcode") == 2, "table row 2");
        check(firstUniqueCharIndex("aabb") == -1, "table row 3");
        check(firstUniqueCharIndex("z") == 0, "table row 4");
        check(firstUniqueCharIndex("") == -1, "table row 5");
        // Operation-sequence table (streaming version): every "Returns" cell asserted.
        FirstUniqueStream ops = new FirstUniqueStream();
        check(ops.firstUnique().isEmpty(), "op step 1");
        ops.add("alice");
        ops.add("bob");
        check(ops.firstUnique().equals(Optional.of("alice")), "op step 4");
        ops.add("alice");
        check(ops.firstUnique().equals(Optional.of("bob")), "op step 6");
        ops.add("carol");
        ops.add("bob");
        check(ops.firstUnique().equals(Optional.of("carol")), "op step 9");
        ops.add("alice");
        ops.add("carol");
        check(ops.firstUnique().isEmpty(), "op step 12");

        check(firstUniqueCharIndex("leetcode") == 0, "LC 387 ex1");
        check(firstUniqueCharIndex("loveleetcode") == 2, "LC 387 ex2");
        check(firstUniqueCharIndex("aabb") == -1, "LC 387 ex3");
        check(firstUniqueCharIndex("") == -1, "empty");
        check(firstUniqueCharIndex("z") == 0, "single");

        FirstUniqueStream f = new FirstUniqueStream();
        check(f.firstUnique().isEmpty(), "stream empty");
        f.add("alice");
        f.add("bob");
        check(f.firstUnique().equals(Optional.of("alice")), "alice first");
        f.add("alice");
        check(f.firstUnique().equals(Optional.of("bob")), "bob after alice repeats");
        f.add("carol");
        f.add("bob");
        check(f.firstUnique().equals(Optional.of("carol")), "carol");
        f.add("alice");                       // third time: stays excluded
        f.add("carol");
        check(f.firstUnique().isEmpty(), "none unique");

        Random rnd = new Random(9);
        for (int iter = 0; iter < 3000; iter++) {
            int n = rnd.nextInt(12);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) sb.append((char) ('a' + rnd.nextInt(5)));
            check(firstUniqueCharIndex(sb.toString()) == bruteIndex(sb.toString()), "random 387 " + sb);

            FirstUniqueStream s = new FirstUniqueStream();
            List<String> events = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                String id = "c" + rnd.nextInt(5);
                s.add(id);
                events.add(id);
                check(s.firstUnique().equals(bruteStream(events)), "random stream " + events);
            }
        }
        System.out.println("PASS Day02_FirstUnique (" + checks + " checks)");
    }
}
