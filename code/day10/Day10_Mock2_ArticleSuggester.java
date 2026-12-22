import java.util.*;

/** Day 10 — Mock 2: suggest help-center articles for a customer message (keyword relevance). */
public class Day10_Mock2_ArticleSuggester {

    // >>> mock2-shared
    static final Set<String> STOP_WORDS = Set.of("a", "an", "the", "is", "to", "of", "and", "or",
            "in", "on", "for", "my", "i", "it", "how", "do", "can", "you", "me", "with");
    static final int TITLE_WEIGHT = 2;

    /** R2: lowercase, split on anything that is not a letter or digit, drop blanks and stop words. */
    static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        if (text == null) return tokens;
        for (String raw : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (!raw.isEmpty() && !STOP_WORDS.contains(raw)) tokens.add(raw);
        }
        return tokens;
    }

    /** weighted term frequency: each title occurrence counts TITLE_WEIGHT, each body occurrence 1. */
    static Map<String, Integer> weightedTermFrequency(String title, String body) {
        Map<String, Integer> tf = new HashMap<>();
        for (String t : tokenize(title)) tf.merge(t, TITLE_WEIGHT, Integer::sum);
        for (String t : tokenize(body)) tf.merge(t, 1, Integer::sum);
        return tf;
    }

    record Suggestion(int articleId, double score) {}

    /** R4 order: score DESC, then id ASC. */
    static final Comparator<Suggestion> BEST_FIRST =
            Comparator.comparingDouble(Suggestion::score).reversed().thenComparingInt(Suggestion::articleId);

    interface Suggester {
        void upsertArticle(int id, String title, String body);   // R1 (+ R5 update)
        void removeArticle(int id);                              // R5
        List<Integer> suggest(String message, int k);            // R3, R4
    }
    // <<< mock2-shared

    // >>> mock2-v1
    /** v1: store articles; score every article per query. O(A * Q) per suggest. */
    static final class ScanSuggester implements Suggester {
        private final Map<Integer, Map<String, Integer>> tfByArticle = new HashMap<>();

        public void upsertArticle(int id, String title, String body) {
            tfByArticle.put(id, weightedTermFrequency(title, body));
        }

        public void removeArticle(int id) { tfByArticle.remove(id); }

        public List<Integer> suggest(String message, int k) {
            Set<String> terms = new LinkedHashSet<>(tokenize(message));    // repeated query words count once
            int n = tfByArticle.size();
            List<Suggestion> scored = new ArrayList<>();
            for (Map.Entry<Integer, Map<String, Integer>> a : tfByArticle.entrySet()) {
                double score = 0;
                for (String term : terms) {
                    Integer tf = a.getValue().get(term);
                    if (tf == null) continue;
                    int df = 0;                                              // O(A) — the bottleneck
                    for (Map<String, Integer> other : tfByArticle.values()) if (other.containsKey(term)) df++;
                    score += tf * idf(n, df);
                }
                if (score > 0) scored.add(new Suggestion(a.getKey(), score));
            }
            scored.sort(BEST_FIRST);
            List<Integer> ids = new ArrayList<>();
            for (int i = 0; i < Math.min(k, scored.size()); i++) ids.add(scored.get(i).articleId());
            return ids;
        }
    }

    /** Smoothed idf: always > 0, rarer terms weigh more. ln(1 + N/df). */
    static double idf(int totalArticles, int docFrequency) {
        return Math.log(1.0 + (double) totalArticles / docFrequency);
    }
    // <<< mock2-v1

    // >>> mock2-v2
    /**
     * v2: inverted index term -> (articleId -> weighted tf). df(term) = postings.size() in O(1).
     * suggest touches only articles sharing at least one term, then a size-k min-heap.
     */
    static final class IndexedSuggester implements Suggester {
        private final Map<String, Map<Integer, Integer>> postings = new HashMap<>();
        private final Map<Integer, Map<String, Integer>> tfByArticle = new HashMap<>(); // for removal

        public void upsertArticle(int id, String title, String body) {
            removeArticle(id);                                           // update = remove + add
            Map<String, Integer> tf = weightedTermFrequency(title, body);
            tfByArticle.put(id, tf);
            tf.forEach((term, count) -> postings.computeIfAbsent(term, t -> new HashMap<>()).put(id, count));
        }

        public void removeArticle(int id) {
            Map<String, Integer> tf = tfByArticle.remove(id);
            if (tf == null) return;
            for (String term : tf.keySet()) {
                Map<Integer, Integer> list = postings.get(term);
                list.remove(id);
                if (list.isEmpty()) postings.remove(term);               // keep df exact, no leaks
            }
        }

        public List<Integer> suggest(String message, int k) {
            if (k <= 0) return new ArrayList<>();
            int n = tfByArticle.size();
            Map<Integer, Double> scores = new HashMap<>();
            for (String term : new LinkedHashSet<>(tokenize(message))) {
                Map<Integer, Integer> list = postings.get(term);
                if (list == null) continue;
                double w = idf(n, list.size());
                list.forEach((articleId, tf) -> scores.merge(articleId, tf * w, Double::sum));
            }
            // size-k heap whose head is the WORST kept suggestion
            PriorityQueue<Suggestion> heap = new PriorityQueue<>(BEST_FIRST.reversed());
            scores.forEach((id, s) -> {
                heap.offer(new Suggestion(id, s));
                if (heap.size() > k) heap.poll();
            });
            List<Suggestion> best = new ArrayList<>(heap);
            best.sort(BEST_FIRST);
            List<Integer> ids = new ArrayList<>(best.size());
            for (Suggestion s : best) ids.add(s.articleId());
            return ids;
        }
    }
    // <<< mock2-v2

    // ------------------------------------------------------------------ tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    public static void main(String[] args) {
        check(tokenize("How do I RESET my password?!").equals(List.of("reset", "password")), "tokenize");
        check(tokenize("").isEmpty() && tokenize(null).isEmpty(), "tokenize empty");
        for (Suggester s : List.of(new ScanSuggester(), new IndexedSuggester())) scripted(s);
        randomized();
        System.out.println("Day10_Mock2_ArticleSuggester: PASS (" + checks + " checks)");
    }

    static void scripted(Suggester s) {
        s.upsertArticle(1, "Reset your password", "Go to settings and click reset password.");
        s.upsertArticle(2, "Billing FAQ", "Invoices, refunds and your billing password portal.");
        s.upsertArticle(3, "Two-factor login", "Set up login codes for your account.");
        // "password": art1 tf = 2 (title) + 1 (body) = 3; art2 tf = 1. "reset": art1 tf = 2 + 1 = 3.
        check(s.suggest("I can't reset my password", 3).equals(List.of(1, 2)), "rank by tf*idf");
        check(s.suggest("login login login", 5).equals(List.of(3)), "repeated query terms count once");
        check(s.suggest("the and of", 5).isEmpty(), "only stop words");
        check(s.suggest("password", 1).equals(List.of(1)), "k limits");
        check(s.suggest("password", 0).isEmpty(), "k = 0");
        s.upsertArticle(1, "Shipping times", "Parcels arrive in 3 days.");   // update removes old terms
        check(s.suggest("reset password", 3).equals(List.of(2)), "update replaces content");
        s.removeArticle(2);
        s.removeArticle(99);
        check(s.suggest("reset password", 3).isEmpty(), "removed");
    }

    static void randomized() {
        Random rnd = new Random(20);
        String[] vocab = {"reset", "password", "billing", "refund", "login", "export", "csv", "the", "api", "rate"};
        for (int trial = 0; trial < 300; trial++) {
            Suggester slow = new ScanSuggester(), fast = new IndexedSuggester();
            for (int op = 0; op < 60; op++) {
                int id = rnd.nextInt(12);
                if (rnd.nextInt(5) == 0) { slow.removeArticle(id); fast.removeArticle(id); continue; }
                if (rnd.nextInt(3) > 0) {
                    String title = words(rnd, vocab, 3), body = words(rnd, vocab, 8);
                    slow.upsertArticle(id, title, body); fast.upsertArticle(id, title, body);
                } else {
                    String q = words(rnd, vocab, 4);
                    int k = rnd.nextInt(5);
                    check(slow.suggest(q, k).equals(fast.suggest(q, k)), "v2 matches v1: " + q);
                }
            }
        }
    }

    static String words(Random rnd, String[] vocab, int max) {
        StringBuilder sb = new StringBuilder();
        int n = rnd.nextInt(max + 1);
        for (int i = 0; i < n; i++) sb.append(vocab[rnd.nextInt(vocab.length)]).append(rnd.nextBoolean() ? " " : ", ");
        return sb.toString();
    }
}
