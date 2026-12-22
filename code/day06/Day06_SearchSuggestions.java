import java.util.*;

public class Day06_SearchSuggestions {

    // @@begin sorted
    /** LC 1268 via sort + binary search. After each typed char, up to 3 lexicographically smallest matches. */
    static List<List<String>> suggestedProductsSorted(String[] products, String searchWord) {
        String[] sorted = products.clone();                  // don't mutate the caller's array
        Arrays.sort(sorted);
        List<List<String>> result = new ArrayList<>();
        StringBuilder prefix = new StringBuilder();
        int start = 0;
        for (int i = 0; i < searchWord.length(); i++) {
            prefix.append(searchWord.charAt(i));
            String p = prefix.toString();
            // Matches of p form a contiguous block starting at lowerBound(p). A longer prefix sorts
            // no earlier, so the search can resume from the previous start.
            start = lowerBound(sorted, start, p);
            List<String> top = new ArrayList<>(3);
            for (int j = start; j < sorted.length && top.size() < 3 && sorted[j].startsWith(p); j++) {
                top.add(sorted[j]);
            }
            result.add(top);
        }
        return result;
    }

    /** First index in [from, a.length) whose element is >= key. */
    private static int lowerBound(String[] a, int from, String key) {
        int lo = from, hi = a.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (a[mid].compareTo(key) < 0) lo = mid + 1;
            else hi = mid;
        }
        return lo;
    }
    // @@end sorted

    // @@begin trie
    /** LC 1268 via a trie whose nodes cache their 3 smallest words (insert in sorted order => first 3 win). */
    static List<List<String>> suggestedProductsTrie(String[] products, String searchWord) {
        final class Node {
            final Node[] next = new Node[26];
            final List<String> top = new ArrayList<>(3);
        }
        String[] sorted = products.clone();
        Arrays.sort(sorted);
        Node root = new Node();
        for (String product : sorted) {
            Node cur = root;
            for (int i = 0; i < product.length(); i++) {
                int c = product.charAt(i) - 'a';
                if (cur.next[c] == null) cur.next[c] = new Node();
                cur = cur.next[c];
                if (cur.top.size() < 3) cur.top.add(product);
            }
        }
        List<List<String>> result = new ArrayList<>();
        Node cur = root;
        for (int i = 0; i < searchWord.length(); i++) {
            if (cur != null) cur = cur.next[searchWord.charAt(i) - 'a'];
            result.add(cur == null ? new ArrayList<>() : new ArrayList<>(cur.top));   // once null, stays null
        }
        return result;
    }
    // @@end trie

    // @@begin ranked
    /**
     * Follow-up: rank words by usage, not alphabetically. Each node caches its top-k by
     * (uses desc, name asc). Correct because counts only ever INCREASE: a bump can only move the
     * bumped word up, so at each node on its path the top-k changes by at most "it enters, the
     * last one leaves". Nodes off the path are unaffected. Decrements/deletes would break this.
     */
    static final class RankedAutocomplete {
        private static final class Node {
            final Map<Character, Node> children = new HashMap<>();
            final List<String> top = new ArrayList<>();
        }

        private final Node root = new Node();
        private final Map<String, Integer> uses = new HashMap<>();
        private final int k;
        private final Comparator<String> byRank =
                Comparator.comparing((String m) -> uses.get(m)).reversed().thenComparing(Comparator.naturalOrder());

        RankedAutocomplete(int k) {
            this.k = k;
        }

        /** O(L * k log k) for a word of length L. */
        void recordUse(String word) {
            uses.merge(word, 1, Integer::sum);
            Node cur = root;
            refresh(cur, word);                                   // root answers the empty prefix
            for (int i = 0; i < word.length(); i++) {
                cur = cur.children.computeIfAbsent(word.charAt(i), c -> new Node());
                refresh(cur, word);
            }
        }

        private void refresh(Node node, String word) {
            node.top.remove(word);                                // O(k); list holds at most k+1
            node.top.add(word);
            node.top.sort(byRank);
            if (node.top.size() > k) node.top.remove(node.top.size() - 1);
        }

        /** O(P + k) for a prefix of length P. */
        List<String> suggest(String prefix) {
            Node cur = root;
            for (int i = 0; i < prefix.length() && cur != null; i++) cur = cur.children.get(prefix.charAt(i));
            return cur == null ? List.of() : List.copyOf(cur.top);
        }
    }
    // @@end ranked

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static List<List<String>> brute(String[] products, String searchWord) {
        List<List<String>> result = new ArrayList<>();
        for (int i = 1; i <= searchWord.length(); i++) {
            String p = searchWord.substring(0, i);
            List<String> matches = new ArrayList<>();
            for (String s : products) if (s.startsWith(p)) matches.add(s);
            Collections.sort(matches);
            result.add(new ArrayList<>(matches.subList(0, Math.min(3, matches.size()))));
        }
        return result;
    }

    static String randomWord(Random rnd, int maxLen) {
        int len = 1 + rnd.nextInt(maxLen);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) sb.append((char) ('a' + rnd.nextInt(3)));
        return sb.toString();
    }

    public static void main(String[] args) {
        String[] products = {"mobile", "mouse", "moneypot", "monitor", "mousepad"};
        List<List<String>> expected = List.of(
                List.of("mobile", "moneypot", "monitor"),
                List.of("mobile", "moneypot", "monitor"),
                List.of("mouse", "mousepad"),
                List.of("mouse", "mousepad"),
                List.of("mouse", "mousepad"));
        check(suggestedProductsSorted(products, "mouse").equals(expected), "LC ex1 sorted");
        check(suggestedProductsTrie(products, "mouse").equals(expected), "LC ex1 trie");
        check(products[0].equals("mobile"), "input not mutated");

        String[] havana = {"havana"};
        List<List<String>> h = List.of(List.of("havana"), List.of("havana"), List.of("havana"),
                List.of("havana"), List.of("havana"), List.of("havana"));
        check(suggestedProductsSorted(havana, "havana").equals(h) && suggestedProductsTrie(havana, "havana").equals(h), "ex2");

        String[] words = {"refund", "refundpartial", "reopen", "replylater", "resolve", "escalate"};
        List<List<String>> wantWords = List.of(
                List.of("refund", "refundpartial", "reopen"),
                List.of("refund", "refundpartial", "reopen"),
                List.of());
        check(suggestedProductsSorted(words, "rez").equals(wantWords), "words sorted");
        check(suggestedProductsTrie(words, "rez").equals(wantWords), "words trie (stays empty after a miss)");
        check(suggestedProductsSorted(new String[0], "ab").equals(List.of(List.of(), List.of())), "no products");
        check(suggestedProductsTrie(new String[0], "ab").equals(List.of(List.of(), List.of())), "no products trie");

        RankedAutocomplete ac = new RankedAutocomplete(2);
        for (String m : List.of("refund", "reopen", "refund", "resolve", "resolve", "resolve", "escalate")) ac.recordUse(m);
        check(ac.suggest("re").equals(List.of("resolve", "refund")), "ranked " + ac.suggest("re"));
        check(ac.suggest("").equals(List.of("resolve", "refund")), "ranked empty prefix");
        check(ac.suggest("reo").equals(List.of("reopen")), "ranked single");
        check(ac.suggest("x").isEmpty(), "ranked none");
        ac.recordUse("reopen");
        ac.recordUse("reopen");
        check(ac.suggest("re").equals(List.of("reopen", "resolve")), "ranked tie (3 vs 3) broken by name: " + ac.suggest("re"));

        Random rnd = new Random(1268);
        for (int iter = 0; iter < 5000; iter++) {
            int n = rnd.nextInt(12);
            Set<String> uniq = new HashSet<>();
            while (uniq.size() < n) uniq.add(randomWord(rnd, 5));
            String[] ps = uniq.toArray(new String[0]);
            String word = randomWord(rnd, 6);
            List<List<String>> want = brute(ps, word);
            check(suggestedProductsSorted(ps, word).equals(want), "random sorted");
            check(suggestedProductsTrie(ps, word).equals(want), "random trie");
        }
        for (int iter = 0; iter < 500; iter++) {
            int k = 1 + rnd.nextInt(4);
            RankedAutocomplete auto = new RankedAutocomplete(k);
            Map<String, Integer> counts = new HashMap<>();
            for (int op = 0; op < 60; op++) {
                String m = randomWord(rnd, 4);
                auto.recordUse(m);
                counts.merge(m, 1, Integer::sum);
                String w = randomWord(rnd, 3);
                String prefix = w.substring(0, rnd.nextInt(w.length() + 1));
                List<String> want = new ArrayList<>();
                for (String s : counts.keySet()) if (s.startsWith(prefix)) want.add(s);
                want.sort(Comparator.comparing((String s) -> counts.get(s)).reversed().thenComparing(Comparator.naturalOrder()));
                check(auto.suggest(prefix).equals(want.subList(0, Math.min(k, want.size()))), "random ranked");
            }
        }
        System.out.println("Day06_SearchSuggestions: ALL TESTS PASSED");
    }
}
