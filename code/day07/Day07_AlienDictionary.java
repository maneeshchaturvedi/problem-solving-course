import java.util.*;

public class Day07_AlienDictionary {

    // @@begin solution
    /**
     * LC 269 (stretch). words are sorted in an unknown alphabet order. Return any letter order
     * consistent with them (containing every letter that appears), or "" if none exists.
     * Each adjacent pair yields at most one constraint: at the first differing position,
     * w1[j] comes before w2[j]. Then topological sort (Kahn). O(C) where C = total characters.
     */
    static String alienOrder(String[] words) {
        Map<Character, Set<Character>> after = new HashMap<>();   // Set: ignore repeated constraints
        Map<Character, Integer> indegree = new HashMap<>();
        for (String w : words) {
            for (char c : w.toCharArray()) {
                after.putIfAbsent(c, new HashSet<>());
                indegree.putIfAbsent(c, 0);
            }
        }
        for (int i = 0; i + 1 < words.length; i++) {
            String w1 = words[i], w2 = words[i + 1];
            int len = Math.min(w1.length(), w2.length());
            int j = 0;
            while (j < len && w1.charAt(j) == w2.charAt(j)) j++;
            if (j == len) {
                if (w1.length() > w2.length()) return "";   // "abc" before "ab": impossible in any order
                continue;                                   // w1 is a prefix of w2: no information
            }
            char before = w1.charAt(j), later = w2.charAt(j);
            if (after.get(before).add(later)) indegree.merge(later, 1, Integer::sum);
        }
        Deque<Character> ready = new ArrayDeque<>();
        for (Map.Entry<Character, Integer> e : indegree.entrySet()) {
            if (e.getValue() == 0) ready.offer(e.getKey());
        }
        StringBuilder order = new StringBuilder();
        while (!ready.isEmpty()) {
            char c = ready.poll();
            order.append(c);
            for (char next : after.get(c)) {
                if (indegree.merge(next, -1, Integer::sum) == 0) ready.offer(next);
            }
        }
        return order.length() == indegree.size() ? order.toString() : "";   // leftover => cycle
    }
    // @@end solution

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static boolean sortedUnder(String[] words, String order) {
        int[] rank = new int[128];
        Arrays.fill(rank, -1);
        for (int i = 0; i < order.length(); i++) rank[order.charAt(i)] = i;
        for (String w : words) for (char c : w.toCharArray()) if (rank[c] < 0) return false;
        for (int i = 0; i + 1 < words.length; i++) {
            String a = words[i], b = words[i + 1];
            int j = 0;
            while (j < Math.min(a.length(), b.length()) && a.charAt(j) == b.charAt(j)) j++;
            if (j == Math.min(a.length(), b.length())) {
                if (a.length() > b.length()) return false;
            } else if (rank[a.charAt(j)] > rank[b.charAt(j)]) {
                return false;
            }
        }
        return true;
    }

    static void permute(List<Character> letters, int k, String[] words, boolean[] found) {
        if (found[0]) return;
        if (k == letters.size()) {
            StringBuilder sb = new StringBuilder();
            for (char c : letters) sb.append(c);
            if (sortedUnder(words, sb.toString())) found[0] = true;
            return;
        }
        for (int i = k; i < letters.size(); i++) {
            Collections.swap(letters, k, i);
            permute(letters, k + 1, words, found);
            Collections.swap(letters, k, i);
        }
    }

    static boolean bruteExists(String[] words) {
        Set<Character> set = new TreeSet<>();
        for (String w : words) for (char c : w.toCharArray()) set.add(c);
        boolean[] found = {false};
        permute(new ArrayList<>(set), 0, words, found);
        return found[0];
    }

    public static void main(String[] args) {
        String[] ex1 = {"wrt", "wrf", "er", "ett", "rftt"};
        check(alienOrder(ex1).equals("wertf"), "LC ex1 (unique order): " + alienOrder(ex1));
        check(alienOrder(new String[] {"z", "x"}).equals("zx"), "LC ex2");
        check(alienOrder(new String[] {"z", "x", "z"}).isEmpty(), "LC ex3 cycle");
        check(alienOrder(new String[] {"abc", "ab"}).isEmpty(), "prefix violation");
        String single = alienOrder(new String[] {"ab", "ab"});
        check(single.length() == 2 && sortedUnder(new String[] {"ab"}, single), "duplicates, no constraints");
        check(alienOrder(new String[] {"z"}).equals("z"), "single word");

        Random rnd = new Random(269);
        int valid = 0;
        for (int iter = 0; iter < 4000; iter++) {
            int n = 1 + rnd.nextInt(6);
            String[] words = new String[n];
            for (int i = 0; i < n; i++) {
                int len = 1 + rnd.nextInt(3);
                StringBuilder sb = new StringBuilder();
                for (int j = 0; j < len; j++) sb.append((char) ('a' + rnd.nextInt(4)));
                words[i] = sb.toString();
            }
            if (rnd.nextBoolean()) {                           // half the time: sort under a random alphabet
                List<Character> alpha = new ArrayList<>(List.of('a', 'b', 'c', 'd'));
                Collections.shuffle(alpha, rnd);
                String alphabet = "" + alpha.get(0) + alpha.get(1) + alpha.get(2) + alpha.get(3);
                Arrays.sort(words, (x, y) -> {
                    for (int j = 0; j < Math.min(x.length(), y.length()); j++) {
                        if (x.charAt(j) != y.charAt(j)) {
                            return Integer.compare(alphabet.indexOf(x.charAt(j)), alphabet.indexOf(y.charAt(j)));
                        }
                    }
                    return Integer.compare(x.length(), y.length());
                });
            }
            String got = alienOrder(words);
            boolean exists = bruteExists(words);
            if (exists) {
                valid++;
                check(!got.isEmpty() && sortedUnder(words, got), "valid input: order must work " + Arrays.toString(words));
                check(got.chars().distinct().count() == got.length(), "no repeated letters");
            } else {
                check(got.isEmpty(), "invalid input must return empty: " + Arrays.toString(words) + " -> " + got);
            }
        }
        check(valid > 1500, "enough valid cases " + valid);
        System.out.println("Day07_AlienDictionary: ALL TESTS PASSED");
    }
}
