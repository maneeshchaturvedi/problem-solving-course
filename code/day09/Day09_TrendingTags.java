import java.util.*;

/** 3.8 Trending conversation tags in the last 5 minutes (sliding window counts + top-k heap). */
public class Day09_TrendingTags {

    // >>> trending-model
    record TagCount(String tag, int count) {}

    /** Most used first; ties by tag name ascending (deterministic). */
    static final Comparator<TagCount> RANKING =
            Comparator.comparingInt(TagCount::count).reversed().thenComparing(TagCount::tag);

    static final long WINDOW_SECONDS = 5 * 60;
    // <<< trending-model

    // >>> trending-exact
    /**
     * Exact counts over (now - W, now]. Every hit is kept in a FIFO deque until it expires, so memory is
     * O(hits in window). Assumes record() timestamps are non-decreasing.
     */
    static final class TrendingTags {
        private record Hit(String tag, long timestamp) {}
        private final long windowSeconds;
        private final ArrayDeque<Hit> hits = new ArrayDeque<>();
        private final Map<String, Integer> counts = new HashMap<>();   // only tags with count > 0
        private long latest = Long.MIN_VALUE;

        TrendingTags(long windowSeconds) { this.windowSeconds = windowSeconds; }

        void record(String tag, long timestamp) {
            if (timestamp < latest) throw new IllegalArgumentException("out-of-order timestamp " + timestamp);
            latest = timestamp;
            evict(timestamp);
            hits.addLast(new Hit(tag, timestamp));
            counts.merge(tag, 1, Integer::sum);
        }

        /** O(E + U log k): E = expired hits, U = distinct live tags. */
        List<TagCount> topK(int k, long now) {
            if (k <= 0) return List.of();
            evict(now);
            PriorityQueue<TagCount> heap = new PriorityQueue<>(RANKING.reversed());   // weakest kept on top
            for (Map.Entry<String, Integer> e : counts.entrySet()) {
                heap.add(new TagCount(e.getKey(), e.getValue()));
                if (heap.size() > k) heap.poll();
            }
            List<TagCount> top = new ArrayList<>(heap);
            top.sort(RANKING);
            return top;
        }

        private void evict(long now) {
            while (!hits.isEmpty() && hits.peekFirst().timestamp() <= now - windowSeconds) {
                Hit h = hits.pollFirst();
                counts.computeIfPresent(h.tag(), (t, c) -> c == 1 ? null : c - 1);   // drop zeros: keeps U small
            }
        }
    }
    // <<< trending-exact

    // >>> trending-bucketed
    /**
     * Bucketed: one small count map per `bucketSeconds` slice instead of one deque entry per hit. Memory is
     * O(buckets x distinct tags per bucket), independent of traffic. A bucket is dropped only when all of
     * it is outside the window, so counts can include up to one bucket of extra history (over-count only).
     * With bucketSeconds = 1 and integer timestamps it is exact.
     */
    static final class BucketedTrendingTags {
        private static final class Bucket {
            final long start;
            final Map<String, Integer> counts = new HashMap<>();
            Bucket(long start) { this.start = start; }
        }
        private final long windowSeconds, bucketSeconds;
        private final ArrayDeque<Bucket> buckets = new ArrayDeque<>();
        private final Map<String, Integer> totals = new HashMap<>();

        BucketedTrendingTags(long windowSeconds, long bucketSeconds) {
            this.windowSeconds = windowSeconds;
            this.bucketSeconds = bucketSeconds;
        }

        void record(String tag, long timestamp) {
            evict(timestamp);
            long start = timestamp - Math.floorMod(timestamp, bucketSeconds);
            if (buckets.isEmpty() || buckets.peekLast().start < start) buckets.addLast(new Bucket(start));
            else if (buckets.peekLast().start > start) throw new IllegalArgumentException("out-of-order bucket");
            buckets.peekLast().counts.merge(tag, 1, Integer::sum);
            totals.merge(tag, 1, Integer::sum);
        }

        List<TagCount> topK(int k, long now) {
            if (k <= 0) return List.of();
            evict(now);
            PriorityQueue<TagCount> heap = new PriorityQueue<>(RANKING.reversed());
            for (Map.Entry<String, Integer> e : totals.entrySet()) {
                heap.add(new TagCount(e.getKey(), e.getValue()));
                if (heap.size() > k) heap.poll();
            }
            List<TagCount> top = new ArrayList<>(heap);
            top.sort(RANKING);
            return top;
        }

        private void evict(long now) {
            // The last second a bucket covers is start + bucketSeconds - 1; drop it once that is expired.
            while (!buckets.isEmpty() && buckets.peekFirst().start + bucketSeconds - 1 <= now - windowSeconds) {
                for (Map.Entry<String, Integer> e : buckets.pollFirst().counts.entrySet()) {
                    totals.computeIfPresent(e.getKey(), (t, c) -> c.equals(e.getValue()) ? null : c - e.getValue());
                }
            }
        }
    }
    // <<< trending-bucketed

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static void scripted() {
        TrendingTags t = new TrendingTags(WINDOW_SECONDS);
        t.record("billing", 0);
        t.record("bug", 10);
        t.record("billing", 20);
        t.record("login", 30);
        t.record("bug", 100);
        t.record("bug", 200);
        check(t.topK(2, 200).equals(List.of(new TagCount("bug", 3), new TagCount("billing", 2))), "top2");
        // At 300, the hit at 0 expires (window is (0, 300]).
        check(t.topK(3, 300).equals(List.of(new TagCount("bug", 3), new TagCount("billing", 1),
                new TagCount("login", 1))), "expiry + tie by name " + t.topK(3, 300));
        check(t.topK(10, 10_000).isEmpty(), "all expired");
        check(t.topK(0, 10_000).isEmpty(), "k=0");
        boolean threw = false;
        try { t.record("x", 5); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "out of order rejected");
    }

    static List<TagCount> brute(List<Object[]> all, int k, long now, long window) {
        Map<String, Integer> c = new HashMap<>();
        for (Object[] h : all) {
            long ts = (Long) h[1];
            if (ts > now - window && ts <= now) c.merge((String) h[0], 1, Integer::sum);
        }
        List<TagCount> l = new ArrayList<>();
        for (Map.Entry<String, Integer> e : c.entrySet()) l.add(new TagCount(e.getKey(), e.getValue()));
        l.sort(RANKING);
        return l.subList(0, Math.min(k, l.size()));
    }

    static void randomCrossCheck(long seed) {
        Random rnd = new Random(seed);
        long window = 1 + rnd.nextInt(60);
        long bucketSize = 1 + rnd.nextInt(10);
        TrendingTags exact = new TrendingTags(window);
        BucketedTrendingTags perSecond = new BucketedTrendingTags(window, 1);
        BucketedTrendingTags coarse = new BucketedTrendingTags(window, bucketSize);
        List<Object[]> all = new ArrayList<>();
        String[] tags = {"a", "b", "c", "d", "e"};
        long now = rnd.nextInt(100) - 50;
        for (int step = 0; step < 2000; step++) {
            now += rnd.nextInt(4);
            if (rnd.nextInt(3) > 0) {
                String tag = tags[rnd.nextInt(tags.length)];
                exact.record(tag, now);
                perSecond.record(tag, now);
                coarse.record(tag, now);
                all.add(new Object[] {tag, now});
            } else {
                int k = rnd.nextInt(6);
                List<TagCount> expected = brute(all, k, now, window);
                check(exact.topK(k, now).equals(expected), "exact seed " + seed);
                check(perSecond.topK(k, now).equals(expected), "per-second seed " + seed);
                // Coarse buckets: every count is between the exact window and the window widened by one bucket.
                List<TagCount> lower = brute(all, 99, now, window), upper = brute(all, 99, now, window + bucketSize - 1);
                List<TagCount> approx = coarse.topK(99, now);
                check(approx.size() >= lower.size(), "coarse never drops a live tag seed " + seed);
                for (TagCount tc : approx) {
                    int lo = 0, hi = 0;
                    for (TagCount x : lower) if (x.tag().equals(tc.tag())) lo = x.count();
                    for (TagCount x : upper) if (x.tag().equals(tc.tag())) hi = x.count();
                    check(tc.count() >= lo && tc.count() <= hi, "coarse bounds seed " + seed);
                }
            }
        }
    }

    /** Every row of the "Examples" table in section 3.8, asserted in order (exact and 1-s bucketed). */
    static void docExamples() {
        TrendingTags t = new TrendingTags(WINDOW_SECONDS);
        BucketedTrendingTags b = new BucketedTrendingTags(WINDOW_SECONDS, 1);
        String[] tags = {"billing", "bug", "billing", "login", "bug", "bug"};
        long[] times = {0, 10, 20, 30, 100, 200};
        for (int i = 0; i < tags.length; i++) { t.record(tags[i], times[i]); b.record(tags[i], times[i]); }  // 1-6
        List<TagCount> r7 = List.of(new TagCount("bug", 3), new TagCount("billing", 2));
        check(t.topK(2, 200).equals(r7) && b.topK(2, 200).equals(r7), "ex7");                          // 7
        List<TagCount> r8 = List.of(new TagCount("bug", 3), new TagCount("billing", 1), new TagCount("login", 1));
        check(t.topK(3, 300).equals(r8) && b.topK(3, 300).equals(r8), "ex8 " + t.topK(3, 300));       // 8
        check(t.topK(0, 300).equals(List.of()) && b.topK(0, 300).equals(List.of()), "ex9");            // 9
        List<TagCount> r10 = List.of(new TagCount("bug", 2), new TagCount("billing", 1), new TagCount("login", 1));
        check(t.topK(5, 310).equals(r10) && b.topK(5, 310).equals(r10), "ex10 " + t.topK(5, 310));    // 10
        check(t.topK(3, 1000).equals(List.of()) && b.topK(3, 1000).equals(List.of()), "ex11");         // 11
        boolean threw = false;                                                                        // 12
        try { t.record("bug", 150); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "ex12");
    }

    public static void main(String[] args) {
        docExamples();
        scripted();
        for (long seed = 1; seed <= 200; seed++) randomCrossCheck(seed);
        System.out.println("Day09_TrendingTags: all tests passed");
    }
}
