import java.util.*;

/** Practice P5: versioned workspace config (LC 1146 Snapshot Array, generalised to string keys + delete). */
public class Day09_SnapshotConfig {

    // >>> p5-snapshot
    /**
     * Each key keeps a TreeMap version -> value, written only when the key changes (copy-on-write per key,
     * not per snapshot). get(key, v) = floorEntry(v): O(log changes-to-key). snapshot() is O(1).
     * A delete is a tombstone (null value) so older snapshots still see the old value.
     */
    static final class SnapshotConfig {
        private final Map<String, TreeMap<Integer, String>> history = new HashMap<>();
        private int currentVersion = 0;                        // edits go into this (not yet taken) version

        void set(String key, String value) {
            Objects.requireNonNull(value, "use delete()");
            history.computeIfAbsent(key, k -> new TreeMap<>()).put(currentVersion, value);   // last write wins
        }

        void delete(String key) {
            TreeMap<Integer, String> versions = history.get(key);
            if (versions != null) versions.put(currentVersion, null);   // TreeMap permits null values
        }

        /** Freezes the current state; returns its id (0, 1, 2, ...). */
        int snapshot() { return currentVersion++; }

        Optional<String> get(String key, int snapshotId) {
            if (snapshotId < 0 || snapshotId >= currentVersion)
                throw new IllegalArgumentException("no snapshot " + snapshotId);
            TreeMap<Integer, String> versions = history.get(key);
            if (versions == null) return Optional.empty();
            Map.Entry<Integer, String> e = versions.floorEntry(snapshotId);
            return e == null ? Optional.empty() : Optional.ofNullable(e.getValue());
        }

        Optional<String> getCurrent(String key) {
            TreeMap<Integer, String> versions = history.get(key);
            return versions == null || versions.isEmpty() ? Optional.empty()
                    : Optional.ofNullable(versions.lastEntry().getValue());
        }
    }
    // <<< p5-snapshot

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static void scripted() {
        SnapshotConfig c = new SnapshotConfig();
        c.set("greeting", "Hi");
        check(c.snapshot() == 0, "snap 0");
        c.set("greeting", "Hello");
        c.set("greeting", "Hey");                              // overwritten within the same version
        c.set("sla", "5m");
        check(c.snapshot() == 1, "snap 1");
        c.delete("greeting");
        check(c.snapshot() == 2, "snap 2");
        check(c.get("greeting", 0).equals(Optional.of("Hi")), "v0");
        check(c.get("greeting", 1).equals(Optional.of("Hey")), "v1 last write wins");
        check(c.get("greeting", 2).isEmpty(), "v2 deleted");
        check(c.get("sla", 0).isEmpty() && c.get("sla", 2).equals(Optional.of("5m")), "sla");
        check(c.get("missing", 1).isEmpty(), "missing");
        c.set("greeting", "Yo");
        check(c.getCurrent("greeting").equals(Optional.of("Yo")) && c.get("greeting", 2).isEmpty(), "current");
        boolean threw = false;
        try { c.get("sla", 3); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "future snapshot rejected");
        // LC 1146 example: set(0,5), snap, set(0,6), get(0,0) = 5
        SnapshotConfig lc = new SnapshotConfig();
        lc.set("0", "5");
        int id = lc.snapshot();
        lc.set("0", "6");
        check(lc.get("0", id).equals(Optional.of("5")), "lc example");
    }

    static void randomCrossCheck(long seed) {
        Random rnd = new Random(seed);
        SnapshotConfig c = new SnapshotConfig();
        List<Map<String, String>> snaps = new ArrayList<>();   // oracle: full copy per snapshot
        Map<String, String> live = new HashMap<>();
        String[] keys = {"a", "b", "c"};
        for (int step = 0; step < 2000; step++) {
            int op = rnd.nextInt(10);
            String k = keys[rnd.nextInt(keys.length)];
            if (op < 4) {
                String v = "v" + rnd.nextInt(5);
                c.set(k, v);
                live.put(k, v);
            } else if (op < 5) {
                c.delete(k);
                live.remove(k);
            } else if (op < 7) {
                check(c.snapshot() == snaps.size(), "snapshot id");
                snaps.add(new HashMap<>(live));
            } else if (!snaps.isEmpty()) {
                int s = rnd.nextInt(snaps.size());
                check(c.get(k, s).equals(Optional.ofNullable(snaps.get(s).get(k))), "seed " + seed + " step " + step);
            }
            check(c.getCurrent(k).equals(Optional.ofNullable(live.get(k))), "current seed " + seed);
        }
    }

    /** Every row of the "Examples" table for P5, asserted in order. */
    static void docExamples() {
        SnapshotConfig c = new SnapshotConfig();
        c.set("theme", "dark");                                                               // 1
        check(c.snapshot() == 0, "ex2");                                                      // 2
        c.set("theme", "light");                                                              // 3
        c.set("lang", "en");
        check(c.snapshot() == 1, "ex4");                                                      // 4
        c.delete("theme");                                                                    // 5
        check(c.snapshot() == 2, "ex6");                                                      // 6
        check(c.get("theme", 0).equals(Optional.of("dark")), "ex7");                          // 7
        check(c.get("theme", 1).equals(Optional.of("light")), "ex8");                         // 8
        check(c.get("theme", 2).equals(Optional.empty()), "ex9");                             // 9
        check(c.get("lang", 0).equals(Optional.empty()), "ex10");                             // 10
        check(c.get("lang", 2).equals(Optional.of("en")), "ex11");                            // 11
        check(c.getCurrent("theme").equals(Optional.empty()), "ex12");                        // 12
        boolean threw = false;                                                                // 13
        try { c.get("theme", 3); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "ex13");
        c.set("theme", "x");                                                                  // 14
        c.set("theme", "y");
        check(c.snapshot() == 3 && c.get("theme", 3).equals(Optional.of("y"))
                && c.get("theme", 2).equals(Optional.empty()), "ex15");                       // 15
    }

    public static void main(String[] args) {
        docExamples();
        scripted();
        for (long seed = 1; seed <= 200; seed++) randomCrossCheck(seed);
        System.out.println("Day09_SnapshotConfig: all tests passed");
    }
}
