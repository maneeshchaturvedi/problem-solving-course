import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;

public class Day05_TopKFrequentWords {

    // <snippet WordCount>
    record WordCount(String word, int count) { }

    private static Map<String, Integer> countWords(String[] words) {
        Map<String, Integer> counts = new HashMap<>();
        for (String word : words) counts.merge(word, 1, Integer::sum);
        return counts;
    }
    // </snippet>

    // <snippet topKSort>
    /** Simple first version: sort all distinct words. O(n + d log d). Order: count desc, then word asc. */
    static List<String> topKBySorting(String[] words, int k) {
        List<WordCount> all = new ArrayList<>();
        countWords(words).forEach((word, count) -> all.add(new WordCount(word, count)));
        all.sort(Comparator.comparingInt(WordCount::count).reversed()   // reverses ONLY the count key
                           .thenComparing(WordCount::word));             // ties: lexicographically smaller first
        List<String> result = new ArrayList<>();
        for (int i = 0; i < Math.min(k, all.size()); i++) result.add(all.get(i).word());
        return result;
    }
    // </snippet>

    // <snippet topKHeap>
    /** Size-k heap version: O(n + d log k) time, O(d + k) space (d = distinct words). */
    static List<String> topKFrequent(String[] words, int k) {
        if (k <= 0) return List.of();
        // Root must be the WORST of the current top k: lowest count; among equal counts, the LARGEST word.
        Comparator<WordCount> worstFirst = Comparator.comparingInt(WordCount::count)
                                                    .thenComparing(WordCount::word, Comparator.reverseOrder());
        PriorityQueue<WordCount> heap = new PriorityQueue<>(worstFirst);
        for (Map.Entry<String, Integer> e : countWords(words).entrySet()) {
            heap.offer(new WordCount(e.getKey(), e.getValue()));
            if (heap.size() > k) heap.poll();               // evict the worst; heap never exceeds k + 1
        }
        List<String> result = new ArrayList<>(heap.size());
        while (!heap.isEmpty()) result.add(heap.poll().word());  // worst -> best
        Collections.reverse(result);                             // best -> worst
        return result;
    }
    // </snippet>

    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        String[] ex1 = {"i", "love", "leetcode", "i", "love", "coding"};
        check(topKFrequent(ex1, 2).equals(List.of("i", "love")), "LC ex1");
        String[] ex2 = {"the", "day", "is", "sunny", "the", "the", "the", "sunny", "is", "is"};
        check(topKFrequent(ex2, 4).equals(List.of("the", "is", "sunny", "day")), "LC ex2");
        String[] tie = {"pear", "plum", "pear", "plum", "apple", "apple"};
        check(topKFrequent(tie, 2).equals(List.of("apple", "pear")), "all-tie: lexicographic");
        check(topKBySorting(tie, 2).equals(List.of("apple", "pear")), "all-tie sorting");
        check(topKFrequent(new String[] {}, 3).isEmpty(), "empty");
        check(topKFrequent(new String[] {"a", "b"}, 5).equals(List.of("a", "b")), "k > distinct");
        check(topKFrequent(new String[] {"a"}, 0).isEmpty(), "k = 0");
        // The classic bug: reversing the whole chain also reverses the tie-break.
        List<WordCount> buggy = new ArrayList<>(List.of(new WordCount("a", 1), new WordCount("b", 1)));
        buggy.sort(Comparator.comparingInt(WordCount::count).thenComparing(WordCount::word).reversed());
        check(buggy.get(0).word().equals("b"), "whole-chain reversed() puts 'b' before 'a' (the bug)");
        Random rnd = new Random(692);
        for (int t = 0; t < 20_000; t++) {
            int n = rnd.nextInt(30);
            String[] w = new String[n];
            for (int i = 0; i < n; i++) w[i] = String.valueOf((char) ('a' + rnd.nextInt(6))) + (rnd.nextBoolean() ? "" : "x");
            int k = rnd.nextInt(14);
            check(topKFrequent(w, k).equals(topKBySorting(w, k)), "random heap vs sort");
        }
        System.out.println("Day05_TopKFrequentWords: all " + checks + " checks passed");
    }
}
