import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

// <snippet HitCounter>
/** Hits in the last 300 s, i.e. timestamps in (t - 300, t]. Calls arrive in non-decreasing timestamp order. */
final class HitCounter {
    private static final int WINDOW_SECONDS = 300;
    private final Deque<Integer> hitTimes = new ArrayDeque<>();   // non-decreasing; head = oldest

    void hit(int timestamp) {
        hitTimes.offerLast(timestamp);
    }

    int getHits(int timestamp) {
        while (!hitTimes.isEmpty() && hitTimes.peekFirst() <= timestamp - WINDOW_SECONDS) {
            hitTimes.pollFirst();                 // expired forever, because time never goes backwards
        }
        return hitTimes.size();
    }
}
// </snippet>

// <snippet BucketedHitCounter>
/** Same contract with O(window) memory regardless of hit rate: one bucket per second, reused modulo 300. */
final class BucketedHitCounter {
    private static final int WINDOW_SECONDS = 300;
    private final int[] bucketSecond = new int[WINDOW_SECONDS];  // which second the bucket currently holds
    private final int[] bucketHits = new int[WINDOW_SECONDS];

    void hit(int timestamp) {
        int b = Math.floorMod(timestamp, WINDOW_SECONDS);
        if (bucketSecond[b] != timestamp) {       // bucket holds a stale second: recycle it
            bucketSecond[b] = timestamp;
            bucketHits[b] = 0;
        }
        bucketHits[b]++;
    }

    int getHits(int timestamp) {
        int total = 0;
        for (int b = 0; b < WINDOW_SECONDS; b++) {
            if (timestamp - bucketSecond[b] < WINDOW_SECONDS) total += bucketHits[b];
        }
        return total;
    }
}
// </snippet>

public class Day04_HitCounter {
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    public static void main(String[] args) {
        HitCounter q = new HitCounter();
        BucketedHitCounter b = new BucketedHitCounter();
        for (int ts : new int[] {1, 2, 3}) { q.hit(ts); b.hit(ts); }
        check(q.getHits(4) == 3 && b.getHits(4) == 3, "LC get 4");
        q.hit(300); b.hit(300);
        check(q.getHits(300) == 4 && b.getHits(300) == 4, "LC get 300");
        check(q.getHits(301) == 3 && b.getHits(301) == 3, "LC get 301");
        check(q.getHits(599) == 1 && b.getHits(599) == 1, "only the hit at 300 is inside (299, 599]");
        check(q.getHits(600) == 0 && b.getHits(600) == 0, "hit at 300 expires at 600: window is (300, 600]");
        HitCounter empty = new HitCounter();
        check(empty.getHits(1000) == 0 && new BucketedHitCounter().getHits(1000) == 0, "empty");
        BucketedHitCounter burst = new BucketedHitCounter();
        for (int i = 0; i < 100_000; i++) burst.hit(42);
        check(burst.getHits(42) == 100_000 && burst.getHits(341) == 100_000 && burst.getHits(342) == 0, "burst");

        Random rnd = new Random(362);
        for (int t = 0; t < 1_000; t++) {
            HitCounter hq = new HitCounter();
            BucketedHitCounter hb = new BucketedHitCounter();
            List<Integer> all = new ArrayList<>();
            int now = 1 + rnd.nextInt(5);
            for (int op = 0; op < 400; op++) {
                now += rnd.nextInt(10) == 0 ? rnd.nextInt(700) : rnd.nextInt(4);
                if (rnd.nextBoolean()) {
                    hq.hit(now);
                    hb.hit(now);
                    all.add(now);
                } else {
                    int expected = 0;
                    for (int ts : all) if (ts > now - 300 && ts <= now) expected++;
                    check(hq.getHits(now) == expected, "random queue");
                    check(hb.getHits(now) == expected, "random bucketed");
                }
            }
        }
        System.out.println("Day04_HitCounter: all " + checks + " checks passed");
    }
}
