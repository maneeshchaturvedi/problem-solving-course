import java.util.*;

/** Problem 4: Top K Frequent Elements (LeetCode 347; LeetCode 692 for the deterministic tie-break variant). */
public class Day02_TopKFrequent {

    // @begin bucket
    /** Bucket sort by frequency: O(n) time, O(n) space. Order among equal counts is unspecified. */
    static List<String> topKFrequentBucket(List<String> words, int k) {
        List<String> result = new ArrayList<>();
        if (words == null || k <= 0) {
            return result;
        }
        Map<String, Integer> freq = new HashMap<>();
        for (String word : words) {
            freq.merge(word, 1, Integer::sum);
        }
        // buckets.get(f) holds the words occurring exactly f times; 1 <= f <= n
        List<List<String>> buckets = new ArrayList<>(words.size() + 1);
        for (int f = 0; f <= words.size(); f++) {
            buckets.add(new ArrayList<>());
        }
        for (Map.Entry<String, Integer> e : freq.entrySet()) {
            buckets.get(e.getValue()).add(e.getKey());
        }
        for (int f = words.size(); f >= 1 && result.size() < k; f--) {
            for (String word : buckets.get(f)) {
                if (result.size() == k) {
                    break;
                }
                result.add(word);
            }
        }
        return result;
    }
    // @end

    // @begin heap
    /** Size-k min-heap keyed by count: O(n + d log k) time, O(d + k) space (d = distinct words). */
    static List<String> topKFrequentHeap(List<String> words, int k) {
        List<String> result = new ArrayList<>();
        if (words == null || k <= 0) {
            return result;
        }
        Map<String, Integer> freq = new HashMap<>();
        for (String word : words) {
            freq.merge(word, 1, Integer::sum);
        }
        // The root is the weakest of the current top k, so it is the one to evict.
        PriorityQueue<Map.Entry<String, Integer>> minHeap =
            new PriorityQueue<>(Comparator.comparingInt(Map.Entry::getValue));
        for (Map.Entry<String, Integer> e : freq.entrySet()) {
            minHeap.offer(e);
            if (minHeap.size() > k) {
                minHeap.poll();
            }
        }
        while (!minHeap.isEmpty()) {
            result.add(minHeap.poll().getKey());
        }
        Collections.reverse(result);   // most frequent first
        return result;
    }
    // @end

    // @begin deterministic
    /** LeetCode 692 flavour: ties broken alphabetically, output ordered by (count desc, word asc). */
    static List<String> topKFrequentDeterministic(List<String> words, int k) {
        List<String> result = new ArrayList<>();
        if (words == null || k <= 0) {
            return result;
        }
        Map<String, Integer> freq = new HashMap<>();
        for (String word : words) {
            freq.merge(word, 1, Integer::sum);
        }
        // "Worst first" ordering for the min-heap: lower count first; on equal count, alphabetically LATER first.
        Comparator<Map.Entry<String, Integer>> worstFirst =
            Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue)
                      .thenComparing(Map.Entry::getKey, Comparator.reverseOrder());
        PriorityQueue<Map.Entry<String, Integer>> minHeap = new PriorityQueue<>(worstFirst);
        for (Map.Entry<String, Integer> e : freq.entrySet()) {
            minHeap.offer(e);
            if (minHeap.size() > k) {
                minHeap.poll();
            }
        }
        while (!minHeap.isEmpty()) {
            result.add(minHeap.poll().getKey());
        }
        Collections.reverse(result);
        return result;
    }
    // @end

    // ---------------------------------------------------------------- tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    /** Valid top-k answer: right size, distinct, and no excluded word is strictly more frequent than an included one. */
    static void checkValidTopK(List<String> words, int k, List<String> got, String label) {
        Map<String, Integer> freq = new HashMap<>();
        for (String t : words) freq.merge(t, 1, Integer::sum);
        int expectedSize = Math.max(0, Math.min(k, freq.size()));
        check(got.size() == expectedSize, label + " size");
        check(new HashSet<>(got).size() == got.size(), label + " distinct");
        int minIncluded = Integer.MAX_VALUE;
        for (String g : got) {
            check(freq.containsKey(g), label + " exists");
            minIncluded = Math.min(minIncluded, freq.get(g));
        }
        for (Map.Entry<String, Integer> e : freq.entrySet()) {
            if (!got.contains(e.getKey())) check(e.getValue() <= minIncluded, label + " excluded not better");
        }
        for (int i = 1; i < got.size(); i++) {
            check(freq.get(got.get(i - 1)) >= freq.get(got.get(i)), label + " ordered by count desc");
        }
    }

    static List<String> deterministicBrute(List<String> words, int k) {
        Map<String, Integer> freq = new HashMap<>();
        for (String t : words) freq.merge(t, 1, Integer::sum);
        List<String> keys = new ArrayList<>(freq.keySet());
        keys.sort(Comparator.<String>comparingInt(freq::get).reversed().thenComparing(Comparator.naturalOrder()));
        return new ArrayList<>(keys.subList(0, Math.max(0, Math.min(k, keys.size()))));
    }

    public static void main(String[] args) {
        // Sample input/output of Problem 4: every row asserted exactly.
        List<String> sample = List.of("apple", "apple", "apple", "kiwi", "kiwi", "fig");
        for (int row = 1; row <= 4; row++) {
            List<String> words = row == 4 ? List.of("a") : sample;
            int k = switch (row) { case 1 -> 2; case 2 -> 10; case 3 -> 0; default -> 1; };
            List<String> expected = switch (row) {
                case 1 -> List.of("apple", "kiwi");
                case 2 -> List.of("apple", "kiwi", "fig");
                case 3 -> List.of();
                default -> List.of("a");
            };
            check(topKFrequentBucket(words, k).equals(expected), "table row " + row + " bucket");
            check(topKFrequentHeap(words, k).equals(expected), "table row " + row + " heap");
            check(topKFrequentDeterministic(words, k).equals(expected), "table row " + row + " deterministic");
        }
        List<String> tie = List.of("b", "a", "c", "a", "b");
        check(topKFrequentDeterministic(tie, 2).equals(List.of("a", "b")), "table row 5 deterministic");
        check(new HashSet<>(topKFrequentBucket(tie, 2)).equals(Set.of("a", "b")), "table row 5 bucket (any order)");
        check(new HashSet<>(topKFrequentHeap(tie, 2)).equals(Set.of("a", "b")), "table row 5 heap (any order)");
        check(topKFrequentDeterministic(List.of("z", "y", "x"), 2).equals(List.of("x", "y")), "table row 6 deterministic");

        List<String> ex = List.of("apple", "apple", "apple", "kiwi", "kiwi", "fig");
        check(topKFrequentBucket(ex, 2).equals(List.of("apple", "kiwi")), "bucket example");
        check(topKFrequentHeap(ex, 2).equals(List.of("apple", "kiwi")), "heap example");
        check(topKFrequentDeterministic(ex, 2).equals(List.of("apple", "kiwi")), "deterministic example");
        check(topKFrequentBucket(List.of(), 3).isEmpty() && topKFrequentHeap(List.of(), 3).isEmpty(), "empty");
        check(topKFrequentBucket(List.of("a"), 1).equals(List.of("a")), "single");
        check(topKFrequentHeap(ex, 0).isEmpty() && topKFrequentBucket(ex, -1).isEmpty(), "k <= 0");
        check(topKFrequentBucket(ex, 10).size() == 3 && topKFrequentHeap(ex, 10).size() == 3, "k > distinct");
        check(topKFrequentBucket(null, 1).isEmpty(), "null");
        check(topKFrequentDeterministic(List.of("b", "a", "c", "a", "b"), 2).equals(List.of("a", "b")), "tie alphabetical");
        check(topKFrequentDeterministic(List.of("z", "y", "x"), 2).equals(List.of("x", "y")), "all ties");

        Random rnd = new Random(4);
        for (int iter = 0; iter < 5000; iter++) {
            int n = rnd.nextInt(25);
            List<String> words = new ArrayList<>();
            for (int i = 0; i < n; i++) words.add("t" + rnd.nextInt(6));
            int k = rnd.nextInt(8);
            checkValidTopK(words, k, topKFrequentBucket(words, k), "bucket");
            checkValidTopK(words, k, topKFrequentHeap(words, k), "heap");
            check(topKFrequentDeterministic(words, k).equals(deterministicBrute(words, k)), "deterministic vs brute " + words + " k=" + k);
        }
        System.out.println("PASS Day02_TopKFrequent (" + checks + " checks)");
    }
}
