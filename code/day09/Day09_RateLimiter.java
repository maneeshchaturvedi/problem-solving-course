import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;

/** 3.2 Per-API-key rate limiting: fixed window, sliding log, sliding counter, token bucket (+ concurrent). */
public class Day09_RateLimiter {

    // >>> rl-api
    /** One decision per request. The clock is injected so tests can control time exactly. */
    interface RateLimiter {
        boolean tryAcquire(String apiKey);
    }

    /** Test clock: time only moves when the test says so. */
    static final class FakeClock implements LongSupplier {
        private long nowMillis;
        FakeClock(long start) { nowMillis = start; }
        void advance(long ms) { nowMillis += ms; }
        void set(long ms) { nowMillis = ms; }
        @Override public long getAsLong() { return nowMillis; }
    }
    // <<< rl-api

    // >>> rl-fixed
    /** At most `limit` requests per aligned window [k*W, (k+1)*W). O(1) time and memory per key. */
    static final class FixedWindowLimiter implements RateLimiter {
        private static final class Window { long start = Long.MIN_VALUE; int count; }
        private final int limit;
        private final long windowMs;
        private final LongSupplier clock;
        private final Map<String, Window> windows = new HashMap<>();

        FixedWindowLimiter(int limit, long windowMs, LongSupplier clock) {
            if (limit < 0 || windowMs <= 0) throw new IllegalArgumentException();
            this.limit = limit; this.windowMs = windowMs; this.clock = clock;
        }

        @Override public boolean tryAcquire(String apiKey) {
            long now = clock.getAsLong();
            long start = now - Math.floorMod(now, windowMs);      // floorMod: correct for negative times too
            Window w = windows.computeIfAbsent(apiKey, k -> new Window());
            if (w.start != start) { w.start = start; w.count = 0; }   // new window: reset lazily
            if (w.count >= limit) return false;
            w.count++;
            return true;
        }
    }
    // <<< rl-fixed

    // >>> rl-log
    /** Exact: at most `limit` accepted requests in any window (now - W, now]. O(limit) memory per key. */
    static final class SlidingLogLimiter implements RateLimiter {
        private final int limit;
        private final long windowMs;
        private final LongSupplier clock;
        private final Map<String, ArrayDeque<Long>> logs = new HashMap<>();

        SlidingLogLimiter(int limit, long windowMs, LongSupplier clock) {
            if (limit < 0 || windowMs <= 0) throw new IllegalArgumentException();
            this.limit = limit; this.windowMs = windowMs; this.clock = clock;
        }

        @Override public boolean tryAcquire(String apiKey) {
            long now = clock.getAsLong();
            ArrayDeque<Long> log = logs.computeIfAbsent(apiKey, k -> new ArrayDeque<>());
            while (!log.isEmpty() && log.peekFirst() <= now - windowMs) log.pollFirst();   // expire
            if (log.size() >= limit) return false;             // rejected requests are NOT logged
            log.addLast(now);
            return true;
        }
    }
    // <<< rl-log

    // >>> rl-counter
    /**
     * Approximate sliding window using two fixed-window counters:
     *   estimate = prev * (W - elapsedInCurrent) / W + curr, accept if estimate < limit.
     * Multiplied through by W so everything stays in exact long arithmetic.
     */
    static final class SlidingCounterLimiter implements RateLimiter {
        private static final class Counters { long start = Long.MIN_VALUE; long prev; long curr; }
        private final int limit;
        private final long windowMs;
        private final LongSupplier clock;
        private final Map<String, Counters> counters = new HashMap<>();

        SlidingCounterLimiter(int limit, long windowMs, LongSupplier clock) {
            if (limit < 0 || windowMs <= 0) throw new IllegalArgumentException();
            this.limit = limit; this.windowMs = windowMs; this.clock = clock;
        }

        @Override public boolean tryAcquire(String apiKey) {
            long now = clock.getAsLong();
            long start = now - Math.floorMod(now, windowMs);
            Counters c = counters.computeIfAbsent(apiKey, k -> new Counters());
            if (c.start != start) {
                // Exactly one window later: current becomes previous. Further: both are empty.
                c.prev = (c.start == start - windowMs) ? c.curr : 0;
                c.curr = 0;
                c.start = start;
            }
            long elapsed = now - start;                        // in [0, W)
            if (c.prev * (windowMs - elapsed) + c.curr * windowMs >= (long) limit * windowMs) return false;
            c.curr++;
            return true;
        }
    }
    // <<< rl-counter

    // >>> rl-bucket
    /**
     * Token bucket: holds up to `capacity` tokens; `refillTokens` are added every `refillPeriodMs`.
     * Refill is lazy (computed on access), on a grid anchored at the bucket's creation time.
     */
    static final class TokenBucketLimiter implements RateLimiter {
        private static final class Bucket {
            long tokens, lastRefill;
            Bucket(long tokens, long lastRefill) { this.tokens = tokens; this.lastRefill = lastRefill; }
        }
        private final long capacity, refillTokens, refillPeriodMs;
        private final LongSupplier clock;
        private final Map<String, Bucket> buckets = new HashMap<>();

        TokenBucketLimiter(long capacity, long refillTokens, long refillPeriodMs, LongSupplier clock) {
            if (capacity <= 0 || refillTokens <= 0 || refillPeriodMs <= 0) throw new IllegalArgumentException();
            this.capacity = capacity; this.refillTokens = refillTokens;
            this.refillPeriodMs = refillPeriodMs; this.clock = clock;
        }

        @Override public boolean tryAcquire(String apiKey) { return tryAcquire(apiKey, 1); }

        /** Weighted request (e.g. a bulk export costs 10). */
        boolean tryAcquire(String apiKey, long cost) {
            if (cost <= 0 || cost > capacity) throw new IllegalArgumentException("cost " + cost);
            long now = clock.getAsLong();
            Bucket b = buckets.computeIfAbsent(apiKey, k -> new Bucket(capacity, now));  // new keys start full
            refill(b, now);
            if (b.tokens < cost) return false;
            b.tokens -= cost;
            return true;
        }

        private void refill(Bucket b, long now) {
            long periods = (now - b.lastRefill) / refillPeriodMs;
            if (periods <= 0) return;                          // also tolerates a clock that stepped backwards
            b.lastRefill += periods * refillPeriodMs;          // stay on the grid: keep the partial period
            long periodsToFill = Math.ceilDiv(capacity - b.tokens, refillTokens);
            // Never compute periods * refillTokens blindly: after a long idle gap it can overflow.
            b.tokens = (periods >= periodsToFill) ? capacity : b.tokens + periods * refillTokens;
        }
    }
    // <<< rl-bucket

    // >>> rl-concurrent
    /**
     * Thread-safe token bucket: all state for a key changes inside ConcurrentHashMap.compute, which runs
     * atomically per key (different keys proceed in parallel). State is an immutable record.
     */
    static final class ConcurrentTokenBucketLimiter implements RateLimiter {
        private record Bucket(long tokens, long lastRefill) {}
        private final long capacity, refillTokens, refillPeriodMs;
        private final LongSupplier clock;
        private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

        ConcurrentTokenBucketLimiter(long capacity, long refillTokens, long refillPeriodMs, LongSupplier clock) {
            if (capacity <= 0 || refillTokens <= 0 || refillPeriodMs <= 0) throw new IllegalArgumentException();
            this.capacity = capacity; this.refillTokens = refillTokens;
            this.refillPeriodMs = refillPeriodMs; this.clock = clock;
        }

        @Override public boolean tryAcquire(String apiKey) {
            long now = clock.getAsLong();
            boolean[] granted = {false};                       // written only inside compute (same thread)
            buckets.compute(apiKey, (k, old) -> {
                Bucket b = (old == null) ? new Bucket(capacity, now) : refilled(old, now);
                if (b.tokens() == 0) return b;
                granted[0] = true;
                return new Bucket(b.tokens() - 1, b.lastRefill());
            });
            return granted[0];
        }

        private Bucket refilled(Bucket b, long now) {
            long periods = (now - b.lastRefill()) / refillPeriodMs;
            if (periods <= 0) return b;                        // another thread may have used a later "now"
            long periodsToFill = Math.ceilDiv(capacity - b.tokens(), refillTokens);
            long tokens = (periods >= periodsToFill) ? capacity : b.tokens() + periods * refillTokens;
            return new Bucket(tokens, b.lastRefill() + periods * refillPeriodMs);
        }
    }
    // <<< rl-concurrent

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static void testFixedWindow() {
        FakeClock clock = new FakeClock(0);
        RateLimiter rl = new FixedWindowLimiter(3, 1000, clock);
        check(rl.tryAcquire("k") && rl.tryAcquire("k") && rl.tryAcquire("k"), "3 allowed");
        check(!rl.tryAcquire("k"), "4th rejected");
        check(rl.tryAcquire("other"), "keys independent");
        clock.set(999);
        check(!rl.tryAcquire("k"), "same window");
        clock.set(1000);
        check(rl.tryAcquire("k"), "new window");
        // Boundary burst: 3 at t=1999 and 3 at t=2000 -> 6 in 2 ms (the known weakness).
        FakeClock c2 = new FakeClock(1999);
        RateLimiter burst = new FixedWindowLimiter(3, 1000, c2);
        int ok = 0;
        for (int i = 0; i < 3; i++) if (burst.tryAcquire("k")) ok++;
        c2.set(2000);
        for (int i = 0; i < 3; i++) if (burst.tryAcquire("k")) ok++;
        check(ok == 6, "boundary burst allows 2x limit");
        // Negative time uses floorMod.
        FakeClock neg = new FakeClock(-1);
        RateLimiter n = new FixedWindowLimiter(1, 1000, neg);
        check(n.tryAcquire("k") && !n.tryAcquire("k"), "negative t");
        neg.set(0);
        check(n.tryAcquire("k"), "window [-1000,0) ended");
        // limit 0 rejects everything.
        check(!new FixedWindowLimiter(0, 10, clock).tryAcquire("k"), "limit 0");
    }

    static void testSlidingLog() {
        FakeClock clock = new FakeClock(0);
        RateLimiter rl = new SlidingLogLimiter(3, 1000, clock);
        check(rl.tryAcquire("k"), "t0");
        clock.set(300);
        check(rl.tryAcquire("k"), "t300");
        clock.set(600);
        check(rl.tryAcquire("k"), "t600");
        clock.set(999);
        check(!rl.tryAcquire("k"), "t999 full");
        clock.set(1000);
        check(rl.tryAcquire("k"), "t1000: t0 expired");
        check(!rl.tryAcquire("k"), "t1000 full again");
        // No boundary burst: 3 at 1999, then at 2000 still full.
        FakeClock c2 = new FakeClock(1999);
        RateLimiter s = new SlidingLogLimiter(3, 1000, c2);
        for (int i = 0; i < 3; i++) check(s.tryAcquire("k"), "burst " + i);
        c2.set(2000);
        check(!s.tryAcquire("k"), "no double burst");
        c2.set(2999);
        check(s.tryAcquire("k"), "expired at 2999");
    }

    static void testSlidingCounter() {
        FakeClock clock = new FakeClock(0);
        RateLimiter rl = new SlidingCounterLimiter(10, 1000, clock);
        for (int i = 0; i < 10; i++) check(rl.tryAcquire("k"), "fill " + i);
        check(!rl.tryAcquire("k"), "full");
        clock.set(1500);   // prev=10, elapsed=500 -> weight 0.5 -> estimate 5 + curr
        int ok = 0;
        while (rl.tryAcquire("k")) ok++;
        check(ok == 5, "half window frees half: " + ok);
        clock.set(3100);   // two windows later: both counters reset
        ok = 0;
        while (rl.tryAcquire("k")) ok++;
        check(ok == 10, "reset after gap " + ok);
    }

    static void testTokenBucket() {
        FakeClock clock = new FakeClock(0);
        TokenBucketLimiter tb = new TokenBucketLimiter(5, 1, 200, clock);   // 5 burst, 5 tokens / second
        for (int i = 0; i < 5; i++) check(tb.tryAcquire("k"), "burst " + i);
        check(!tb.tryAcquire("k"), "empty");
        clock.set(199);
        check(!tb.tryAcquire("k"), "not yet");
        clock.set(200);
        check(tb.tryAcquire("k"), "one token");
        check(!tb.tryAcquire("k"), "empty again");
        clock.set(350);
        check(!tb.tryAcquire("k"), "partial period");
        clock.set(400);
        check(tb.tryAcquire("k"), "grid kept partial progress");
        clock.set(1_000_000_000_000L);   // long idle: must saturate at capacity, no overflow
        for (int i = 0; i < 5; i++) check(tb.tryAcquire("k"), "refilled " + i);
        check(!tb.tryAcquire("k"), "capacity cap");
        // Huge refill rate: overflow guard.
        TokenBucketLimiter big = new TokenBucketLimiter(Long.MAX_VALUE / 2, Long.MAX_VALUE / 4, 1, clock);
        check(big.tryAcquire("k", Long.MAX_VALUE / 2), "drain big");
        clock.advance(1_000_000);
        check(big.tryAcquire("k", Long.MAX_VALUE / 2), "refill big without overflow");
        // Weighted.
        FakeClock c2 = new FakeClock(0);
        TokenBucketLimiter w = new TokenBucketLimiter(10, 2, 100, c2);
        check(w.tryAcquire("k", 7), "cost 7");
        check(!w.tryAcquire("k", 4), "only 3 left");
        c2.set(100);
        check(w.tryAcquire("k", 4), "3+2 = 5 >= 4");
    }

    /** Brute-force oracle: keeps every accepted timestamp for one key. */
    static final class Oracle {
        final List<Long> accepted = new ArrayList<>();
        long countIn(long fromInclusive, long toInclusive) {
            long c = 0;
            for (long t : accepted) if (t >= fromInclusive && t <= toInclusive) c++;
            return c;
        }
    }

    static void randomCrossCheck(long seed) {
        Random rnd = new Random(seed);
        int limit = 1 + rnd.nextInt(5);
        long w = 1 + rnd.nextInt(50);
        FakeClock clock = new FakeClock(rnd.nextInt(100) - 50);
        RateLimiter fixed = new FixedWindowLimiter(limit, w, clock);
        RateLimiter log = new SlidingLogLimiter(limit, w, clock);
        RateLimiter counter = new SlidingCounterLimiter(limit, w, clock);
        long cap = 1 + rnd.nextInt(6), refill = 1 + rnd.nextInt(3), period = 1 + rnd.nextInt(20);
        TokenBucketLimiter bucket = new TokenBucketLimiter(cap, refill, period, clock);
        Oracle oFixed = new Oracle(), oLog = new Oracle(), oCounter = new Oracle();
        // token bucket oracle: step through every grid boundary
        long oTokens = -1, oLast = 0;
        for (int step = 0; step < 2000; step++) {
            if (rnd.nextInt(3) == 0) clock.advance(rnd.nextInt((int) w * 2 + 1));
            long now = clock.getAsLong();

            long fStart = now - Math.floorMod(now, w);
            boolean expFixed = oFixed.countIn(fStart, now) < limit;
            boolean gotFixed = fixed.tryAcquire("k");
            check(expFixed == gotFixed, "fixed seed " + seed);
            if (gotFixed) oFixed.accepted.add(now);

            boolean expLog = oLog.countIn(now - w + 1, now) < limit;
            boolean gotLog = log.tryAcquire("k");
            check(expLog == gotLog, "log seed " + seed);
            if (gotLog) oLog.accepted.add(now);

            long prev = oCounter.countIn(fStart - w, fStart - 1), curr = oCounter.countIn(fStart, now);
            boolean expCounter = prev * (w - (now - fStart)) + curr * w < (long) limit * w;
            boolean gotCounter = counter.tryAcquire("k");
            check(expCounter == gotCounter, "counter seed " + seed);
            if (gotCounter) oCounter.accepted.add(now);

            if (oTokens < 0) { oTokens = cap; oLast = now; }
            while (oLast + period <= now) { oLast += period; oTokens = Math.min(cap, oTokens + refill); }
            boolean expBucket = oTokens >= 1;
            check(expBucket == bucket.tryAcquire("k"), "bucket seed " + seed);
            if (expBucket) oTokens--;

            // Invariant check of the exact limiter: never more than `limit` accepted in any W-window.
            check(oLog.countIn(now - w + 1, now) <= limit, "log invariant");
        }
    }

    static void testConcurrent() throws InterruptedException {
        FakeClock clock = new FakeClock(0);   // time frozen: exactly `capacity` grants must succeed
        ConcurrentTokenBucketLimiter rl = new ConcurrentTokenBucketLimiter(500, 1, 1000, clock);
        AtomicInteger granted = new AtomicInteger();
        int threads = 8;
        CountDownLatch start = new CountDownLatch(1), done = new CountDownLatch(threads);
        for (int t = 0; t < threads; t++) {
            new Thread(() -> {
                try {
                    start.await();
                    for (int i = 0; i < 1000; i++) if (rl.tryAcquire("hot-key")) granted.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            }).start();
        }
        start.countDown();
        done.await();
        check(granted.get() == 500, "concurrent grants " + granted.get());
        // Single-threaded semantics match the plain bucket.
        FakeClock c = new FakeClock(0);
        ConcurrentTokenBucketLimiter a = new ConcurrentTokenBucketLimiter(3, 1, 10, c);
        TokenBucketLimiter b = new TokenBucketLimiter(3, 1, 10, c);
        Random rnd = new Random(7);
        for (int i = 0; i < 5000; i++) {
            c.advance(rnd.nextInt(8));
            check(a.tryAcquire("k") == b.tryAcquire("k"), "concurrent == plain at " + i);
        }
    }

    /** Every row of the "Examples" table in section 3.2, asserted in order. */
    static void docExamples() {
        FakeClock clock = new FakeClock(0);
        RateLimiter log = new SlidingLogLimiter(3, 1000, clock);
        check(log.tryAcquire("k"), "ex1");                                          // 1: t=0
        clock.set(300);
        check(log.tryAcquire("k"), "ex2");                                          // 2: t=300
        clock.set(600);
        check(log.tryAcquire("k"), "ex3");                                          // 3: t=600
        clock.set(999);
        check(!log.tryAcquire("k"), "ex4");                                         // 4: t=999
        check(log.tryAcquire("other"), "ex5");                                      // 5: other key
        clock.set(1000);
        check(log.tryAcquire("k"), "ex6");                                          // 6: t=1000
        check(!log.tryAcquire("k"), "ex7");                                         // 7: t=1000 again

        FakeClock fc = new FakeClock(1999);
        RateLimiter fixed = new FixedWindowLimiter(3, 1000, fc);
        RateLimiter log2 = new SlidingLogLimiter(3, 1000, fc);
        for (int i = 0; i < 3; i++) check(fixed.tryAcquire("k"), "ex8 " + i);       // 8: t=1999 x3
        for (int i = 0; i < 3; i++) check(log2.tryAcquire("k"), "ex8 log " + i);
        fc.set(2000);
        for (int i = 0; i < 3; i++) check(fixed.tryAcquire("k"), "ex9 " + i);       // 9: t=2000 x3 (2x burst)
        check(!log2.tryAcquire("k"), "ex10");                                       // 10: log refuses

        FakeClock cc = new FakeClock(0);
        RateLimiter counter = new SlidingCounterLimiter(10, 1000, cc);
        for (int i = 0; i < 10; i++) check(counter.tryAcquire("k"), "ex11 " + i);   // 11: 10 at t=0
        check(!counter.tryAcquire("k"), "ex11 full");
        cc.set(1500);
        int ok = 0;
        while (counter.tryAcquire("k")) ok++;
        check(ok == 5, "ex12 " + ok);                                               // 12: 5 more at t=1500

        FakeClock tc = new FakeClock(0);
        TokenBucketLimiter bucket = new TokenBucketLimiter(5, 1, 200, tc);
        for (int i = 0; i < 5; i++) check(bucket.tryAcquire("k"), "ex13 " + i);     // 13: burst of 5
        check(!bucket.tryAcquire("k"), "ex14");                                     // 14: 6th rejected
        tc.set(200);
        check(bucket.tryAcquire("k"), "ex15");                                      // 15: one token
        tc.set(350);
        check(!bucket.tryAcquire("k"), "ex16");                                     // 16
        tc.set(400);
        check(bucket.tryAcquire("k"), "ex17");                                      // 17: partial kept

        FakeClock wc = new FakeClock(0);
        TokenBucketLimiter weighted = new TokenBucketLimiter(10, 2, 100, wc);
        check(weighted.tryAcquire("k", 7), "ex18");                                 // 18
        check(!weighted.tryAcquire("k", 4), "ex19");                                // 19
        wc.set(100);
        check(weighted.tryAcquire("k", 4), "ex20");                                 // 20
        check(!new FixedWindowLimiter(0, 1000, wc).tryAcquire("k"), "ex21");        // 21: limit 0
    }

    public static void main(String[] args) throws InterruptedException {
        docExamples();
        testFixedWindow();
        testSlidingLog();
        testSlidingCounter();
        testTokenBucket();
        for (long seed = 1; seed <= 300; seed++) randomCrossCheck(seed);
        testConcurrent();
        System.out.println("Day09_RateLimiter: all tests passed");
    }
}
