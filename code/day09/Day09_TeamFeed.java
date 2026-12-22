import java.util.*;

/** 3.4 Teammate notes feed (LC 355 Design Twitter) + time-range retrieval. */
public class Day09_TeamFeed {

    // >>> feed-model
    /** seq is a global arrival counter: a deterministic tie-break when two posts share a timestamp. */
    record Post(int postId, int authorId, long timestamp, long seq) {}

    /** Oldest first. Every per-user list is kept sorted by this. */
    static final Comparator<Post> CHRONOLOGICAL =
            Comparator.comparingLong(Post::timestamp).thenComparingLong(Post::seq);

    interface Feed {
        void post(int userId, int postId, long timestamp);
        void follow(int followerId, int followeeId);
        void unfollow(int followerId, int followeeId);
        List<Integer> getNewsFeed(int userId);                  // newest first, at most FEED_SIZE
        List<Integer> getPostsBetween(int userId, long from, long to);   // inclusive, oldest first
    }

    static final int FEED_SIZE = 10;
    // <<< feed-model

    // >>> feed-v1
    /** v1: collect everything relevant, sort, cut. O(P log P) per feed read. Correct and the test oracle. */
    static final class NaiveFeed implements Feed {
        private final List<Post> posts = new ArrayList<>();
        private final Map<Integer, Set<Integer>> following = new HashMap<>();
        private long seq = 0;

        @Override public void post(int userId, int postId, long timestamp) {
            posts.add(new Post(postId, userId, timestamp, seq++));
        }

        @Override public void follow(int followerId, int followeeId) {
            if (followerId != followeeId) following.computeIfAbsent(followerId, k -> new HashSet<>()).add(followeeId);
        }

        @Override public void unfollow(int followerId, int followeeId) {
            Set<Integer> s = following.get(followerId);
            if (s != null) s.remove(followeeId);
        }

        @Override public List<Integer> getNewsFeed(int userId) {
            Set<Integer> sources = new HashSet<>(following.getOrDefault(userId, Set.of()));
            sources.add(userId);
            List<Post> relevant = new ArrayList<>();
            for (Post p : posts) if (sources.contains(p.authorId())) relevant.add(p);
            relevant.sort(CHRONOLOGICAL.reversed());
            List<Integer> feed = new ArrayList<>();
            for (int i = 0; i < Math.min(FEED_SIZE, relevant.size()); i++) feed.add(relevant.get(i).postId());
            return feed;
        }

        @Override public List<Integer> getPostsBetween(int userId, long from, long to) {
            List<Post> hits = new ArrayList<>();
            for (Post p : posts) {
                if (p.authorId() == userId && p.timestamp() >= from && p.timestamp() <= to) hits.add(p);
            }
            hits.sort(CHRONOLOGICAL);
            List<Integer> ids = new ArrayList<>();
            for (Post p : hits) ids.add(p.postId());
            return ids;
        }
    }
    // <<< feed-v1

    // >>> feed-v2
    /**
     * v2: per-user chronological lists. Feed = k-way merge from the newest end of each source list with a
     * max-heap of cursors: O(F log F) to seed + O(log F) per emitted post. Range query = two binary searches.
     */
    static final class MergedFeed implements Feed {
        private final Map<Integer, List<Post>> postsByUser = new HashMap<>();   // each sorted CHRONOLOGICAL
        private final Map<Integer, Set<Integer>> following = new HashMap<>();
        private long seq = 0;

        /** A position inside one user's list, walking backwards (newest to oldest). */
        private static final class Cursor {
            final List<Post> posts;
            int index;
            Cursor(List<Post> posts) { this.posts = posts; this.index = posts.size() - 1; }
            Post current() { return posts.get(index); }
        }

        @Override public void post(int userId, int postId, long timestamp) {
            Post p = new Post(postId, userId, timestamp, seq++);
            List<Post> list = postsByUser.computeIfAbsent(userId, k -> new ArrayList<>());
            if (list.isEmpty() || CHRONOLOGICAL.compare(list.get(list.size() - 1), p) <= 0) {
                list.add(p);                                       // common case: in order, amortised O(1)
            } else {
                int r = Collections.binarySearch(list, p, CHRONOLOGICAL);   // never found: seq is unique
                list.add(-r - 1, p);                               // late arrival: O(n) shift, still correct
            }
        }

        @Override public void follow(int followerId, int followeeId) {
            if (followerId != followeeId) following.computeIfAbsent(followerId, k -> new HashSet<>()).add(followeeId);
        }

        @Override public void unfollow(int followerId, int followeeId) {
            Set<Integer> s = following.get(followerId);
            if (s != null) s.remove(followeeId);
        }

        @Override public List<Integer> getNewsFeed(int userId) {
            PriorityQueue<Cursor> heap =
                    new PriorityQueue<>((a, b) -> CHRONOLOGICAL.compare(b.current(), a.current()));  // newest on top
            addSource(heap, userId);
            for (int followee : following.getOrDefault(userId, Set.of())) addSource(heap, followee);
            List<Integer> feed = new ArrayList<>(FEED_SIZE);
            while (!heap.isEmpty() && feed.size() < FEED_SIZE) {
                Cursor c = heap.poll();                            // out of the heap BEFORE we mutate it
                feed.add(c.current().postId());
                if (c.index > 0) {
                    c.index--;
                    heap.add(c);                                   // re-insert with its new key
                }
            }
            return feed;
        }

        private void addSource(PriorityQueue<Cursor> heap, int userId) {
            List<Post> list = postsByUser.get(userId);
            if (list != null && !list.isEmpty()) heap.add(new Cursor(list));
        }

        @Override public List<Integer> getPostsBetween(int userId, long from, long to) {
            List<Post> list = postsByUser.getOrDefault(userId, List.of());
            if (from > to || list.isEmpty()) return List.of();
            int lo = firstAtOrAfter(list, from);
            int hi = (to == Long.MAX_VALUE) ? list.size() : firstAtOrAfter(list, to + 1);   // exclusive
            List<Integer> ids = new ArrayList<>(Math.max(0, hi - lo));
            for (int i = lo; i < hi; i++) ids.add(list.get(i).postId());
            return ids;
        }

        /** Lower bound: smallest index whose timestamp >= t (list.size() if none). */
        private static int firstAtOrAfter(List<Post> list, long t) {
            int lo = 0, hi = list.size();                          // invariant: answer in [lo, hi]
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (list.get(mid).timestamp() < t) lo = mid + 1;
                else hi = mid;
            }
            return lo;
        }
    }
    // <<< feed-v2

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static void scripted(Feed f) {
        // LC 355 example with explicit timestamps.
        f.post(1, 5, 1);
        check(f.getNewsFeed(1).equals(List.of(5)), "1");
        f.follow(1, 2);
        f.post(2, 6, 2);
        check(f.getNewsFeed(1).equals(List.of(6, 5)), "2");
        f.unfollow(1, 2);
        check(f.getNewsFeed(1).equals(List.of(5)), "3");
        // Unknown user, self-follow ignored, unfollow of non-followee is a no-op.
        check(f.getNewsFeed(99).isEmpty(), "unknown user");
        f.follow(1, 1);
        f.unfollow(1, 42);
        check(f.getNewsFeed(1).equals(List.of(5)), "self-follow");
        // More than 10 posts; ties on timestamp resolved by arrival order (later = newer).
        for (int i = 0; i < 12; i++) f.post(3, 100 + i, 10);
        f.follow(1, 3);
        check(f.getNewsFeed(1).equals(List.of(111, 110, 109, 108, 107, 106, 105, 104, 103, 102)), "ties " + f.getNewsFeed(1));
        // Late (out-of-order) post lands in the right place.
        f.post(2, 7, 0);
        f.post(2, 8, 5);
        check(f.getPostsBetween(2, 0, 5).equals(List.of(7, 6, 8)), "range " + f.getPostsBetween(2, 0, 5));
        check(f.getPostsBetween(2, 3, 4).isEmpty(), "empty range");
        check(f.getPostsBetween(2, 5, 1).isEmpty(), "inverted range");
        check(f.getPostsBetween(2, Long.MIN_VALUE, Long.MAX_VALUE).equals(List.of(7, 6, 8)), "full range");
        check(f.getPostsBetween(3, 10, 10).size() == 12, "inclusive bounds");
    }

    /** The hand-trace from the notes. */
    static void traceExample(Feed f) {
        f.post(1, 'A', 1);
        f.post(2, 'B', 3);
        f.post(3, 'E', 4);
        f.post(1, 'C', 5);
        f.post(2, 'D', 7);
        f.follow(1, 2);
        f.follow(1, 3);
        check(f.getNewsFeed(1).equals(List.of((int) 'D', (int) 'C', (int) 'E', (int) 'B', (int) 'A')), "trace");
    }

    static void randomCrossCheck(long seed) {
        Random rnd = new Random(seed);
        Feed ref = new NaiveFeed(), fast = new MergedFeed();
        int users = 1 + rnd.nextInt(6);
        int postId = 0;
        for (int step = 0; step < 1500; step++) {
            int op = rnd.nextInt(10);
            int u = rnd.nextInt(users), v = rnd.nextInt(users);
            if (op < 4) {
                long ts = rnd.nextInt(60);                       // many ties and out-of-order posts
                ref.post(u, postId, ts);
                fast.post(u, postId, ts);
                postId++;
            } else if (op < 6) {
                ref.follow(u, v);
                fast.follow(u, v);
            } else if (op < 7) {
                ref.unfollow(u, v);
                fast.unfollow(u, v);
            } else if (op < 9) {
                check(ref.getNewsFeed(u).equals(fast.getNewsFeed(u)), "feed seed " + seed + " step " + step);
            } else {
                long a = rnd.nextInt(70) - 5, b = rnd.nextInt(70) - 5;
                check(ref.getPostsBetween(u, a, b).equals(fast.getPostsBetween(u, a, b)), "range seed " + seed);
            }
        }
    }

    /** Every row of the "Examples" table in section 3.4, asserted in order. */
    static void docExamples(Feed f, String name) {
        f.post(1, 5, 1);                                                            // 1
        check(f.getNewsFeed(1).equals(List.of(5)), name + " ex2");                  // 2
        f.follow(1, 2);                                                             // 3
        f.post(2, 6, 2);                                                            // 4
        check(f.getNewsFeed(1).equals(List.of(6, 5)), name + " ex5");               // 5
        f.post(2, 7, 2);                                                            // 6
        check(f.getNewsFeed(1).equals(List.of(7, 6, 5)), name + " ex7");            // 7
        f.post(1, 8, 0);                                                            // 8
        check(f.getPostsBetween(1, 0, 1).equals(List.of(8, 5)), name + " ex9");     // 9
        check(f.getPostsBetween(2, 2, 2).equals(List.of(6, 7)), name + " ex10");    // 10
        check(f.getPostsBetween(1, 5, 0).equals(List.of()), name + " ex11");        // 11
        f.unfollow(1, 2);                                                           // 12
        check(f.getNewsFeed(1).equals(List.of(5, 8)), name + " ex13");              // 13
        f.follow(1, 1);                                                             // 14
        check(f.getNewsFeed(1).equals(List.of(5, 8)), name + " ex14");
        check(f.getNewsFeed(99).equals(List.of()), name + " ex15");                 // 15
    }

    public static void main(String[] args) {
        docExamples(new NaiveFeed(), "v1");
        docExamples(new MergedFeed(), "v2");
        scripted(new NaiveFeed());
        scripted(new MergedFeed());
        traceExample(new MergedFeed());
        for (long seed = 1; seed <= 100; seed++) randomCrossCheck(seed);
        System.out.println("Day09_TeamFeed: all tests passed");
    }
}
