import java.util.*;

/** LC 253 Meeting Rooms II: minimum rooms so no meeting waits; plus an explicit room assignment. */
public class Day03_MeetingRooms {

    // @begin heap
    /**
     * intervals[i] = [start, end), half-open, start < end: a room freed at t can host a meeting starting at t.
     * Sort by start; a min-heap holds the end times of meetings in progress. O(n log n) time, O(n) space.
     */
    static int minRoomsHeap(int[][] intervals) {
        int[][] byStart = intervals.clone();
        Arrays.sort(byStart, Comparator.comparingInt(c -> c[0]));
        PriorityQueue<Integer> endTimes = new PriorityQueue<>();
        int maxBusy = 0;
        for (int[] c : byStart) {
            while (!endTimes.isEmpty() && endTimes.peek() <= c[0]) {
                endTimes.poll();                   // those rooms are free by the time c starts
            }
            endTimes.offer(c[1]);
            maxBusy = Math.max(maxBusy, endTimes.size());
        }
        return maxBusy;
    }
    // @end

    // @begin sweep
    /** Sweep line: +1 at each start, -1 at each end; at equal times process ends first (half-open). O(n log n). */
    static int minRoomsSweep(int[][] intervals) {
        int[][] events = new int[intervals.length * 2][];
        int e = 0;
        for (int[] c : intervals) {
            events[e++] = new int[] {c[0], +1};
            events[e++] = new int[] {c[1], -1};
        }
        // time ascending; tie: -1 before +1, so a meeting ending at t frees its room for one starting at t
        Arrays.sort(events, Comparator.<int[]>comparingInt(ev -> ev[0]).thenComparingInt(ev -> ev[1]));
        int busy = 0, maxBusy = 0;
        for (int[] ev : events) {
            busy += ev[1];
            maxBusy = Math.max(maxBusy, busy);
        }
        return maxBusy;
    }
    // @end

    // @begin twoarrays
    /** Same sweep with two sorted primitive arrays (no event objects, no comparator). O(n log n). */
    static int minRoomsTwoArrays(int[][] intervals) {
        int n = intervals.length;
        int[] starts = new int[n], ends = new int[n];
        for (int i = 0; i < n; i++) {
            starts[i] = intervals[i][0];
            ends[i] = intervals[i][1];
        }
        Arrays.sort(starts);
        Arrays.sort(ends);
        int busy = 0, maxBusy = 0, j = 0;
        for (int start : starts) {
            while (ends[j] <= start) {     // in bounds: with start < end, fewer than n ends can be <= any start
                busy--;
                j++;
            }
            busy++;
            maxBusy = Math.max(maxBusy, busy);
        }
        return maxBusy;
    }
    // @end

    // @begin assign
    /**
     * Assign rooms explicitly. Returns roomFor[i] for intervals[i], room ids 0..(minRooms-1),
     * reusing the lowest-numbered free room. O(n log n).
     */
    static int[] assignRooms(int[][] intervals) {
        int n = intervals.length;
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) {
            order[i] = i;
        }
        Arrays.sort(order, Comparator.comparingInt(i -> intervals[i][0]));
        PriorityQueue<Integer> freeRooms = new PriorityQueue<>();
        // busy entries: {endTime, roomId}, earliest end first
        PriorityQueue<int[]> busy = new PriorityQueue<>(Comparator.comparingInt(b -> b[0]));
        int[] roomFor = new int[n];
        int nextNewRoom = 0;
        for (int idx : order) {
            int start = intervals[idx][0];
            while (!busy.isEmpty() && busy.peek()[0] <= start) {
                freeRooms.offer(busy.poll()[1]);
            }
            int room = freeRooms.isEmpty() ? nextNewRoom++ : freeRooms.poll();
            roomFor[idx] = room;
            busy.offer(new int[] {intervals[idx][1], room});
        }
        return roomFor;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    /** Max overlap must occur at some start time: count meetings active at each start. */
    static int brute(int[][] cs) {
        int best = 0;
        for (int[] c : cs) {
            int t = c[0], active = 0;
            for (int[] d : cs) if (d[0] <= t && t < d[1]) active++;
            best = Math.max(best, active);
        }
        return best;
    }

    static void checkAll(int[][] cs, int expected, String label) {
        check(minRoomsHeap(cs) == expected, label + " heap");
        check(minRoomsSweep(cs) == expected, label + " sweep");
        check(minRoomsTwoArrays(cs) == expected, label + " two arrays");
        int[] rooms = assignRooms(cs);
        int used = 0;
        for (int a : rooms) used = Math.max(used, a + 1);
        check(used == expected, label + " assignment uses the minimum");
        for (int i = 0; i < cs.length; i++)
            for (int j = i + 1; j < cs.length; j++)
                if (rooms[i] == rooms[j]) check(cs[i][1] <= cs[j][0] || cs[j][1] <= cs[i][0], label + " no double booking");
    }

    public static void main(String[] args) {
        // Sample inputs/outputs of Problem 9 in the chapter: every row asserted exactly.
        // checkAll asserts the heap, sweep and two-array counts, and that assignRooms uses exactly that many rooms.
        checkAll(new int[][] {{0, 30}, {5, 10}, {15, 20}}, 2, "table row 1");
        checkAll(new int[][] {{7, 10}, {2, 4}}, 1, "table row 2");
        checkAll(new int[][] {{1, 5}, {5, 10}}, 1, "table row 3");
        checkAll(new int[][] {{1, 10}, {2, 3}, {3, 4}, {4, 5}}, 2, "table row 4");
        checkAll(new int[][] {{1, 2}, {1, 2}, {1, 2}}, 3, "table row 5");
        checkAll(new int[][] {}, 0, "table row 6");
        check(Arrays.equals(assignRooms(new int[][] {{0, 30}, {5, 10}, {15, 20}}), new int[] {0, 1, 1}), "table row 7");

        checkAll(new int[][] {{0, 30}, {5, 10}, {15, 20}}, 2, "LC ex1");
        checkAll(new int[][] {{7, 10}, {2, 4}}, 1, "LC ex2");
        checkAll(new int[][] {{1, 5}, {5, 10}}, 1, "back-to-back is one room");
        checkAll(new int[][] {}, 0, "empty");
        checkAll(new int[][] {{1, 2}, {1, 2}, {1, 2}}, 3, "identical");
        checkAll(new int[][] {{1, 10}, {2, 3}, {3, 4}, {4, 5}}, 2, "chain inside a long one");
        Random rnd = new Random(37);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(9);
            int[][] cs = new int[n][];
            for (int i = 0; i < n; i++) {
                int s = rnd.nextInt(15);
                cs[i] = new int[] {s, s + 1 + rnd.nextInt(6)};
            }
            checkAll(cs, brute(cs), "random " + Arrays.deepToString(cs));
        }
        System.out.println("PASS Day03_MeetingRooms (" + checks + " checks)");
    }
}
