import java.util.*;

public class Day07_WordLadder {

    // @@begin bfs
    /**
     * LC 127. Number of words in the shortest transformation sequence beginWord -> ... -> endWord,
     * changing one letter at a time, every intermediate word in wordList. 0 if impossible.
     * Neighbours are generated (L * 26 candidates) instead of comparing all pairs (N * L).
     * O(N * L * 26 * L) time: N words dequeued, L*26 candidates each, O(L) to build/hash each.
     */
    static int ladderLength(String beginWord, String endWord, List<String> wordList) {
        Set<String> unvisited = new HashSet<>(wordList);
        if (!unvisited.contains(endWord)) return 0;
        Deque<String> queue = new ArrayDeque<>();
        queue.offer(beginWord);
        unvisited.remove(beginWord);
        int length = 1;                                  // words in the sequence so far
        while (!queue.isEmpty()) {
            length++;
            for (int i = queue.size(); i > 0; i--) {
                char[] chars = queue.poll().toCharArray();
                for (int pos = 0; pos < chars.length; pos++) {
                    char original = chars[pos];
                    for (char ch = 'a'; ch <= 'z'; ch++) {
                        if (ch == original) continue;
                        chars[pos] = ch;
                        String candidate = new String(chars);
                        if (!unvisited.remove(candidate)) continue;   // remove() = check + mark visited
                        if (candidate.equals(endWord)) return length;
                        queue.offer(candidate);
                    }
                    chars[pos] = original;
                }
            }
        }
        return 0;
    }
    // @@end bfs

    // @@begin bidi
    /** Follow-up: bidirectional BFS. Always expand the smaller frontier; meet in the middle. */
    static int ladderLengthBidirectional(String beginWord, String endWord, List<String> wordList) {
        Set<String> dict = new HashSet<>(wordList);
        if (!dict.contains(endWord)) return 0;
        if (beginWord.equals(endWord)) return 1;
        Set<String> front = new HashSet<>(Set.of(beginWord));
        Set<String> back = new HashSet<>(Set.of(endWord));
        Set<String> visited = new HashSet<>(front);
        visited.addAll(back);
        int length = 1;
        while (!front.isEmpty() && !back.isEmpty()) {
            if (front.size() > back.size()) {            // expand the cheaper side
                Set<String> tmp = front;
                front = back;
                back = tmp;
            }
            length++;
            Set<String> nextFront = new HashSet<>();
            for (String word : front) {
                char[] chars = word.toCharArray();
                for (int pos = 0; pos < chars.length; pos++) {
                    char original = chars[pos];
                    for (char ch = 'a'; ch <= 'z'; ch++) {
                        if (ch == original) continue;
                        chars[pos] = ch;
                        String candidate = new String(chars);
                        if (back.contains(candidate)) return length;       // frontiers touch
                        if (dict.contains(candidate) && visited.add(candidate)) nextFront.add(candidate);
                    }
                    chars[pos] = original;
                }
            }
            front = nextFront;
        }
        return 0;
    }
    // @@end bidi

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static boolean oneApart(String a, String b) {
        if (a.length() != b.length()) return false;
        int diff = 0;
        for (int i = 0; i < a.length(); i++) if (a.charAt(i) != b.charAt(i)) diff++;
        return diff == 1;
    }

    /** Brute: explicit graph by pairwise comparison, plain BFS over indices. */
    static int brute(String begin, String end, List<String> list) {
        List<String> nodes = new ArrayList<>(new LinkedHashSet<>(list));
        if (!nodes.contains(end)) return 0;
        if (begin.equals(end)) return 1;
        nodes.remove(begin);
        nodes.add(0, begin);
        int n = nodes.size();
        int[] dist = new int[n];
        Arrays.fill(dist, -1);
        dist[0] = 1;
        Deque<Integer> q = new ArrayDeque<>();
        q.offer(0);
        while (!q.isEmpty()) {
            int u = q.poll();
            for (int v = 0; v < n; v++) {
                if (dist[v] == -1 && oneApart(nodes.get(u), nodes.get(v))) {
                    dist[v] = dist[u] + 1;
                    q.offer(v);
                }
            }
        }
        int e = nodes.indexOf(end);
        return dist[e] == -1 ? 0 : dist[e];
    }

    public static void main(String[] args) {
        List<String> words = List.of("hot", "dot", "dog", "lot", "log", "cog");
        check(ladderLength("hit", "cog", words) == 5, "LC ex1");
        check(ladderLengthBidirectional("hit", "cog", words) == 5, "LC ex1 bidi");
        List<String> noCog = List.of("hot", "dot", "dog", "lot", "log");
        check(ladderLength("hit", "cog", noCog) == 0 && ladderLengthBidirectional("hit", "cog", noCog) == 0, "LC ex2");
        check(ladderLength("hot", "dot", List.of("dot")) == 2, "one step");
        check(ladderLength("a", "c", List.of("a", "b", "c")) == 2, "single letter");
        check(ladderLengthBidirectional("hot", "dot", List.of("dot")) == 2, "one step bidi");
        check(ladderLengthBidirectional("a", "c", List.of("a", "b", "c")) == 2, "single letter bidi");

        Random rnd = new Random(127);
        for (int iter = 0; iter < 3000; iter++) {
            int len = 1 + rnd.nextInt(3);
            int n = rnd.nextInt(15);
            List<String> list = new ArrayList<>();
            for (int i = 0; i < n; i++) list.add(randomWord(rnd, len));
            String begin = randomWord(rnd, len);
            String end = rnd.nextBoolean() && !list.isEmpty() ? list.get(rnd.nextInt(list.size())) : randomWord(rnd, len);
            if (begin.equals(end)) continue;              // LC guarantees beginWord != endWord
            int expected = brute(begin, end, list);
            check(ladderLength(begin, end, list) == expected, "random bfs " + begin + " " + end + " " + list);
            check(ladderLengthBidirectional(begin, end, list) == expected, "random bidi");
        }
        System.out.println("Day07_WordLadder: ALL TESTS PASSED");
    }

    static String randomWord(Random rnd, int len) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) sb.append((char) ('a' + rnd.nextInt(3)));
        return sb.toString();
    }
}
