import java.util.*;

/** Day 10 — Mock 3: earliest slot where at least m of k teammates are free for d minutes. */
public class Day10_Mock3_TeamAvailability {

    // >>> mock3-solution
    /** Half-open interval [start, end) in minutes since midnight. */
    record Interval(int start, int end) {}

    /**
     * Returns the earliest [s, s+d) inside [workStart, workEnd) during which at least `m` of the
     * teammates are free, or Optional.empty() if none exists.
     * busyByTeammate.get(i) = teammate i's busy intervals: unsorted, possibly overlapping.
     */
    static Optional<Interval> earliestSlot(List<List<Interval>> busyByTeammate,
                                           int workStart, int workEnd, int d, int m) {
        int k = busyByTeammate.size();
        if (d <= 0 || m < 0 || m > k || workEnd - workStart < d) return Optional.empty();

        // 1) Sweep events. Each teammate's intervals are MERGED first, otherwise two overlapping
        //    meetings of the same person would count them as "busy twice".
        TreeMap<Integer, Integer> delta = new TreeMap<>();               // time -> change in #busy
        for (List<Interval> busy : busyByTeammate) {
            for (Interval iv : mergeClipped(busy, workStart, workEnd)) {
                delta.merge(iv.start(), 1, Integer::sum);
                delta.merge(iv.end(), -1, Integer::sum);
            }
        }
        delta.putIfAbsent(workEnd, 0);                                   // sentinel closes last stretch

        // 2) Walk boundaries; between consecutive boundaries the busy count is constant.
        int busyNow = 0;
        int cursor = workStart;           // start of the current segment
        Integer freeSince = null;         // start of the current run of "enough people free"
        for (Map.Entry<Integer, Integer> e : delta.entrySet()) {
            int t = e.getKey();
            if (t > cursor) {                                            // segment [cursor, t)
                boolean enoughFree = k - busyNow >= m;
                if (enoughFree && freeSince == null) freeSince = cursor;
                if (!enoughFree) freeSince = null;
                if (freeSince != null && t - freeSince >= d) {
                    return Optional.of(new Interval(freeSince, freeSince + d));
                }
                cursor = t;
            }
            busyNow += e.getValue();
        }
        return Optional.empty();
    }

    /** Sort, clip to [lo, hi), and merge overlapping or touching intervals of ONE teammate. */
    static List<Interval> mergeClipped(List<Interval> intervals, int lo, int hi) {
        List<Interval> sorted = new ArrayList<>();
        for (Interval iv : intervals) {
            int s = Math.max(iv.start(), lo), e = Math.min(iv.end(), hi);
            if (s < e) sorted.add(new Interval(s, e));                   // drop empty / outside
        }
        sorted.sort(Comparator.comparingInt(Interval::start));
        List<Interval> merged = new ArrayList<>();
        for (Interval iv : sorted) {
            if (!merged.isEmpty() && iv.start() <= merged.get(merged.size() - 1).end()) {
                Interval last = merged.remove(merged.size() - 1);
                merged.add(new Interval(last.start(), Math.max(last.end(), iv.end())));
            } else {
                merged.add(iv);
            }
        }
        return merged;
    }
    // <<< mock3-solution

    // >>> mock3-brute
    /** Brute force for small ranges: check every minute against every busy interval. O(W * (k + B)) for W minutes, B intervals. */
    static Optional<Interval> earliestSlotBrute(List<List<Interval>> busyByTeammate,
                                                int workStart, int workEnd, int d, int m) {
        int k = busyByTeammate.size();
        if (d <= 0 || m < 0 || m > k || workEnd - workStart < d) return Optional.empty();
        int run = 0;
        for (int minute = workStart; minute < workEnd; minute++) {
            int free = 0;
            for (List<Interval> busy : busyByTeammate) {
                boolean isBusy = false;
                for (Interval iv : busy) if (iv.start() <= minute && minute < iv.end()) { isBusy = true; break; }
                if (!isBusy) free++;
            }
            run = free >= m ? run + 1 : 0;
            if (run == d) return Optional.of(new Interval(minute - d + 1, minute + 1));
        }
        return Optional.empty();
    }
    // <<< mock3-brute

    // ------------------------------------------------------------------ tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    static Interval iv(int s, int e) { return new Interval(s, e); }

    public static void main(String[] args) {
        // Example from the notes: work 9:00-17:00 = [540, 1020)
        List<List<Interval>> team = List.of(
                List.of(iv(540, 600), iv(570, 660)),       // alice: overlapping meetings -> busy 9:00-11:00
                List.of(iv(600, 630), iv(720, 780)),       // bob
                List.of(iv(540, 570), iv(660, 690)));      // carol
        check(earliestSlot(team, 540, 1020, 30, 3).equals(Optional.of(iv(690, 720))), "all 3 free, 30 min");
        check(earliestSlot(team, 540, 1020, 30, 2).equals(Optional.of(iv(570, 600))), "any 2 free, 30 min");
        check(earliestSlot(team, 540, 1020, 60, 3).equals(Optional.of(iv(780, 840))), "all 3 free, 60 min");
        check(earliestSlot(team, 540, 1020, 481, 0).isEmpty(), "longer than the workday");
        check(earliestSlot(team, 540, 1020, 480, 0).equals(Optional.of(iv(540, 1020))), "m = 0");
        check(earliestSlot(List.of(), 0, 10, 5, 0).equals(Optional.of(iv(0, 5))), "no teammates, m = 0");
        check(earliestSlot(team, 540, 1020, 30, 4).isEmpty(), "m > k");
        check(earliestSlot(List.of(List.of(iv(0, 5)), List.of(iv(5, 10))), 0, 10, 1, 2).isEmpty(),
                "back-to-back meetings leave no gap");
        check(earliestSlot(List.of(List.of(iv(0, 5), iv(5, 10))), 0, 12, 2, 1).equals(Optional.of(iv(10, 12))),
                "touching intervals merge; slot at the end");
        check(earliestSlot(List.of(List.of(iv(-100, 3), iv(20, 5000))), 0, 30, 10, 1).equals(Optional.of(iv(3, 13))),
                "clipping to working hours");

        Random rnd = new Random(30);
        for (int t = 0; t < 20000; t++) {
            int k = rnd.nextInt(4), lo = rnd.nextInt(10), hi = lo + rnd.nextInt(40);
            List<List<Interval>> busy = new ArrayList<>();
            for (int i = 0; i < k; i++) {
                List<Interval> mine = new ArrayList<>();
                int c = rnd.nextInt(5);
                for (int j = 0; j < c; j++) {
                    int s = rnd.nextInt(60) - 5;
                    mine.add(iv(s, s + rnd.nextInt(12)));                        // may be empty
                }
                busy.add(mine);
            }
            int d = rnd.nextInt(12), m = rnd.nextInt(k + 2);
            check(earliestSlot(busy, lo, hi, d, m).equals(earliestSlotBrute(busy, lo, hi, d, m)),
                    "sweep matches brute force, trial " + t);
        }
        System.out.println("Day10_Mock3_TeamAvailability: PASS (" + checks + " checks)");
    }
}
