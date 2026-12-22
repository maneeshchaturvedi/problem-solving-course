import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class Day05_SortByFrequency {

    // <snippet frequencySort>
    /** LC 451 via bucket sort on frequency: O(n) time. Equal counts come out in arbitrary (HashMap) order. */
    static String frequencySort(String s) {
        Map<Character, Integer> counts = new HashMap<>();
        for (int i = 0; i < s.length(); i++) counts.merge(s.charAt(i), 1, Integer::sum);
        List<List<Character>> byCount = new ArrayList<>(s.length() + 1);   // index = frequency
        for (int f = 0; f <= s.length(); f++) byCount.add(new ArrayList<>());
        counts.forEach((ch, count) -> byCount.get(count).add(ch));
        StringBuilder out = new StringBuilder(s.length());
        for (int f = s.length(); f >= 1; f--) {
            for (char ch : byCount.get(f)) out.append(String.valueOf(ch).repeat(f));
        }
        return out.toString();
    }
    // </snippet>

    // <snippet frequencySortDeterministic>
    /** Comparator version with a total order (count desc, then char asc): O(n + d log d), deterministic output. */
    static String frequencySortDeterministic(String s) {
        Map<Character, Integer> counts = new HashMap<>();
        for (int i = 0; i < s.length(); i++) counts.merge(s.charAt(i), 1, Integer::sum);
        List<Map.Entry<Character, Integer>> entries = new ArrayList<>(counts.entrySet());
        entries.sort(Map.Entry.<Character, Integer>comparingByValue().reversed()
                              .thenComparing(Map.Entry.comparingByKey()));
        StringBuilder out = new StringBuilder(s.length());
        for (Map.Entry<Character, Integer> e : entries) out.append(String.valueOf(e.getKey()).repeat(e.getValue()));
        return out.toString();
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    /** Valid answer: same multiset, each char contiguous, block lengths non-increasing. */
    static boolean valid(String in, String out) {
        if (in.length() != out.length()) return false;
        Map<Character, Integer> a = new HashMap<>(), b = new HashMap<>();
        for (char c : in.toCharArray()) a.merge(c, 1, Integer::sum);
        for (char c : out.toCharArray()) b.merge(c, 1, Integer::sum);
        if (!a.equals(b)) return false;
        int prevLen = Integer.MAX_VALUE;
        int i = 0;
        java.util.Set<Character> seen = new java.util.HashSet<>();
        while (i < out.length()) {
            char c = out.charAt(i);
            int j = i;
            while (j < out.length() && out.charAt(j) == c) j++;
            if (!seen.add(c)) return false;          // char appears in two blocks
            if (j - i > prevLen) return false;
            prevLen = j - i;
            i = j;
        }
        return true;
    }

    public static void main(String[] args) {
        check(valid("tree", frequencySort("tree")), "LC ex1");
        check(frequencySortDeterministic("tree").equals("eert"), "LC ex1 deterministic");
        check(frequencySortDeterministic("cccaaa").equals("aaaccc"), "LC ex2 deterministic");
        check(frequencySortDeterministic("Aabb").equals("bbAa"), "LC ex3 case-sensitive");
        check(frequencySort("").equals(""), "empty");
        check(frequencySortDeterministic("").equals(""), "empty deterministic");
        check(valid("cccaaa", frequencySort("cccaaa")) && valid("Aabb", frequencySort("Aabb")), "bucket ex2/ex3 valid");
        // The walkthrough traces the bucket version on "tree": with Character keys, HashMap iterates r, t, e on JDK 21,
        // so bucket 1 is [r, t] and the output is "eert". (Iteration order is an implementation detail, not a contract.)
        check(frequencySort("tree").equals("eert"), "bucket walkthrough output on JDK 21");
        Random rnd = new Random(451);
        String alpha = "aAbB1 z";
        for (int t = 0; t < 20_000; t++) {
            StringBuilder sb = new StringBuilder();
            int n = rnd.nextInt(25);
            for (int i = 0; i < n; i++) sb.append(alpha.charAt(rnd.nextInt(alpha.length())));
            String s = sb.toString();
            check(valid(s, frequencySort(s)), "random bucket");
            check(valid(s, frequencySortDeterministic(s)), "random comparator");
        }
        System.out.println("Day05_SortByFrequency: all " + checks + " checks passed");
    }
}
