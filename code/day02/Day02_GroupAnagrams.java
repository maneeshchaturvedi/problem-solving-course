import java.util.*;

/** Problem 3: Group Anagrams (LeetCode 49). */
public class Day02_GroupAnagrams {

    // @begin sorted
    /** Key = the word's characters in sorted order. O(n * L log L). Works for any characters. */
    static List<List<String>> groupAnagrams(String[] words) {
        Map<String, List<String>> groups = new HashMap<>();
        for (String word : words) {
            groups.computeIfAbsent(sortedKey(word), k -> new ArrayList<>()).add(word);
        }
        return new ArrayList<>(groups.values());
    }

    static String sortedKey(String s) {
        char[] chars = s.toCharArray();
        Arrays.sort(chars);
        return new String(chars);
    }
    // @end

    // @begin counted
    /** Key = letter counts, e.g. "2#0#1#...". O(n * (L + 26)). Assumes words match [a-z]*. */
    static List<List<String>> groupAnagramsByCount(String[] words) {
        Map<String, List<String>> groups = new HashMap<>();
        for (String word : words) {
            groups.computeIfAbsent(countKey(word), k -> new ArrayList<>()).add(word);
        }
        return new ArrayList<>(groups.values());
    }

    static String countKey(String s) {
        int[] counts = new int[26];
        for (int i = 0; i < s.length(); i++) {
            counts[s.charAt(i) - 'a']++;
        }
        StringBuilder key = new StringBuilder(26 * 2);
        for (int c : counts) {
            key.append(c).append('#');   // separator: without it, counts {1,11} and {11,1} would collide
        }
        return key.toString();
    }
    // @end

    // ---------------------------------------------------------------- tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    /** Canonical form: each group sorted, groups sorted by their string form. */
    static List<String> canon(List<List<String>> groups) {
        List<String> out = new ArrayList<>();
        for (List<String> g : groups) {
            List<String> copy = new ArrayList<>(g);
            Collections.sort(copy);
            out.add(copy.toString());
        }
        Collections.sort(out);
        return out;
    }

    static String countKeyNoSeparator(String s) {
        int[] counts = new int[26];
        for (int i = 0; i < s.length(); i++) counts[s.charAt(i) - 'a']++;
        StringBuilder key = new StringBuilder();
        for (int c : counts) key.append(c);
        return key.toString();
    }

    static boolean isAnagram(String a, String b) {
        return sortedKey(a).equals(sortedKey(b));
    }

    /** O(n^2) brute: put each word in the first group whose representative is an anagram. */
    static List<List<String>> brute(String[] words) {
        List<List<String>> groups = new ArrayList<>();
        outer:
        for (String w : words) {
            for (List<String> g : groups) {
                if (isAnagram(g.get(0), w)) {
                    g.add(w);
                    continue outer;
                }
            }
            groups.add(new ArrayList<>(List.of(w)));
        }
        return groups;
    }

    public static void main(String[] args) {
        // Sample input/output of Problem 3: every row asserted exactly.
        // Group order is unspecified (HashMap), so compare as a set of groups; order INSIDE a group is input order.
        String[] row1 = {"eat", "tea", "tan", "ate", "nat", "bat"};
        Set<List<String>> row1Expected = Set.of(List.of("eat", "tea", "ate"), List.of("tan", "nat"), List.of("bat"));
        check(new HashSet<>(groupAnagrams(row1)).equals(row1Expected), "table row 1 sorted-key");
        check(new HashSet<>(groupAnagramsByCount(row1)).equals(row1Expected), "table row 1 count-key");
        String[] row2 = {"ab", "ab", "ba"};
        check(groupAnagrams(row2).equals(List.of(List.of("ab", "ab", "ba"))), "table row 2 sorted-key");
        check(groupAnagramsByCount(row2).equals(List.of(List.of("ab", "ab", "ba"))), "table row 2 count-key");
        check(groupAnagrams(new String[] {""}).equals(List.of(List.of(""))), "table row 3 sorted-key");
        check(groupAnagramsByCount(new String[] {""}).equals(List.of(List.of(""))), "table row 3 count-key");
        check(groupAnagrams(new String[] {"a"}).equals(List.of(List.of("a"))), "table row 4 sorted-key");
        check(groupAnagramsByCount(new String[] {"a"}).equals(List.of(List.of("a"))), "table row 4 count-key");
        check(groupAnagrams(new String[] {}).isEmpty(), "table row 5 sorted-key");
        check(groupAnagramsByCount(new String[] {}).isEmpty(), "table row 5 count-key");
        String[] row6 = {"a" + "b".repeat(11), "a".repeat(11) + "b"};
        Set<List<String>> row6Expected = Set.of(List.of(row6[0]), List.of(row6[1]));
        check(new HashSet<>(groupAnagrams(row6)).equals(row6Expected), "table row 6 sorted-key");
        check(new HashSet<>(groupAnagramsByCount(row6)).equals(row6Expected), "table row 6 count-key");

        String[] ex = {"eat", "tea", "tan", "ate", "nat", "bat"};
        List<String> expected = canon(List.of(List.of("bat"), List.of("nat", "tan"), List.of("ate", "eat", "tea")));
        check(canon(groupAnagrams(ex)).equals(expected), "LC example sorted-key");
        check(canon(groupAnagramsByCount(ex)).equals(expected), "LC example count-key");
        check(canon(groupAnagrams(new String[] {""})).equals(List.of("[]")), "empty string word");
        check(groupAnagrams(new String[] {}).isEmpty(), "no words");
        check(canon(groupAnagramsByCount(new String[] {"a"})).equals(List.of("[a]")), "single");
        check(canon(groupAnagrams(new String[] {"ab", "ab", "ba"})).equals(List.of("[ab, ab, ba]")), "duplicates kept");
        // separator matters: (a=1, b=11) and (a=11, b=1) both serialise to "111000..." without one
        String x = "a" + "b".repeat(11), y = "a".repeat(11) + "b";
        check(countKeyNoSeparator(x).equals(countKeyNoSeparator(y)), "without separator the keys collide");
        check(!countKey(x).equals(countKey(y)), "with separator they differ");
        check(groupAnagramsByCount(new String[] {x, y}).size() == 2, "count key separator");

        Random rnd = new Random(3);
        for (int iter = 0; iter < 3000; iter++) {
            int n = rnd.nextInt(10);
            String[] words = new String[n];
            for (int i = 0; i < n; i++) {
                int len = rnd.nextInt(4);
                StringBuilder sb = new StringBuilder();
                for (int j = 0; j < len; j++) sb.append((char) ('a' + rnd.nextInt(3)));
                words[i] = sb.toString();
            }
            List<String> b = canon(brute(words));
            check(canon(groupAnagrams(words)).equals(b), "random sorted-key " + Arrays.toString(words));
            check(canon(groupAnagramsByCount(words)).equals(b), "random count-key " + Arrays.toString(words));
        }
        System.out.println("PASS Day02_GroupAnagrams (" + checks + " checks)");
    }
}
