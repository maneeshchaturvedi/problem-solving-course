import java.util.*;

/** 3.5 In-memory key-value store with nested transactions and O(1) COUNT. */
public class Day09_KeyValueStore {

    // >>> kv-store
    /**
     * Undo-log design. `data` is always the live view, so GET and COUNT are O(1) at any nesting depth.
     * Each open transaction owns an undo log: key -> value before the transaction first touched it
     * (null = key was absent). ROLLBACK replays one log; COMMIT (commits all) just discards the logs.
     */
    static final class TransactionalStore {
        private final Map<String, String> data = new HashMap<>();
        private final Map<String, Integer> valueCounts = new HashMap<>();      // value -> #keys holding it
        private final Deque<Map<String, String>> undoLogs = new ArrayDeque<>(); // top = innermost transaction

        String get(String key) { return data.get(key); }

        int count(String value) { return valueCounts.getOrDefault(value, 0); }

        void set(String key, String value) {
            Objects.requireNonNull(value);
            rememberOriginal(key);
            write(key, value);
        }

        void delete(String key) {
            rememberOriginal(key);
            write(key, null);
        }

        void begin() { undoLogs.push(new HashMap<>()); }

        /** @return false if there is no open transaction. */
        boolean rollback() {
            if (undoLogs.isEmpty()) return false;
            for (Map.Entry<String, String> e : undoLogs.pop().entrySet()) write(e.getKey(), e.getValue());
            return true;
        }

        /** Commits ALL open transactions. @return false if there is none. */
        boolean commit() {
            if (undoLogs.isEmpty()) return false;
            undoLogs.clear();                                  // changes are already in `data`
            return true;
        }

        int depth() { return undoLogs.size(); }

        /** Only the FIRST touch of a key inside a transaction matters: that is the value to restore. */
        private void rememberOriginal(String key) {
            Map<String, String> log = undoLogs.peek();
            if (log != null && !log.containsKey(key)) log.put(key, data.get(key));   // HashMap allows null values
        }

        /** The single mutation point: keeps valueCounts consistent with data. value == null means delete. */
        private void write(String key, String value) {
            String old = (value == null) ? data.remove(key) : data.put(key, value);
            if (old != null) valueCounts.computeIfPresent(old, (v, c) -> c == 1 ? null : c - 1);
            if (value != null) valueCounts.merge(value, 1, Integer::sum);
        }
    }
    // <<< kv-store

    // >>> kv-interpreter
    /** Line-oriented command interpreter. Returns the line to print, or null for commands with no output. */
    static final class Interpreter {
        private final TransactionalStore store = new TransactionalStore();

        String execute(String line) {
            String[] t = line.trim().split("\\s+");
            String cmd = t[0].toUpperCase(Locale.ROOT);
            int arity = switch (cmd) {
                case "SET" -> 3;
                case "GET", "DELETE", "COUNT" -> 2;
                case "BEGIN", "ROLLBACK", "COMMIT" -> 1;
                default -> -1;
            };
            if (arity == -1 || t[0].isEmpty()) return "ERROR unknown command: " + line.trim();
            if (t.length != arity) return "ERROR usage: " + cmd + " expects " + (arity - 1) + " argument(s)";
            return switch (cmd) {
                case "SET" -> { store.set(t[1], t[2]); yield null; }
                case "GET" -> Objects.requireNonNullElse(store.get(t[1]), "NULL");
                case "DELETE" -> { store.delete(t[1]); yield null; }
                case "COUNT" -> Integer.toString(store.count(t[1]));
                case "BEGIN" -> { store.begin(); yield null; }
                case "ROLLBACK" -> store.rollback() ? null : "NO TRANSACTION";
                case "COMMIT" -> store.commit() ? null : "NO TRANSACTION";
                default -> throw new IllegalStateException(cmd);
            };
        }

        List<String> run(List<String> script) {
            List<String> out = new ArrayList<>();
            for (String line : script) {
                if (line.isBlank()) continue;
                String r = execute(line);
                if (r != null) out.add(r);
            }
            return out;
        }
    }
    // <<< kv-interpreter

    // >>> kv-reference
    /** Alternative (and test oracle): snapshot the whole map on BEGIN. O(n) BEGIN, O(n) COUNT. */
    static final class SnapshotStore {
        private Map<String, String> data = new HashMap<>();
        private final Deque<Map<String, String>> snapshots = new ArrayDeque<>();

        String get(String key) { return data.get(key); }
        int count(String value) {
            int c = 0;
            for (String v : data.values()) if (v.equals(value)) c++;
            return c;
        }
        void set(String key, String value) { data.put(key, value); }
        void delete(String key) { data.remove(key); }
        void begin() { snapshots.push(new HashMap<>(data)); }
        boolean rollback() {
            if (snapshots.isEmpty()) return false;
            data = snapshots.pop();
            return true;
        }
        boolean commit() {
            if (snapshots.isEmpty()) return false;
            snapshots.clear();
            return true;
        }
    }
    // <<< kv-reference

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static void expect(List<String> script, List<String> expected, String name) {
        List<String> got = new Interpreter().run(script);
        check(got.equals(expected), name + ": got " + got + " expected " + expected);
    }

    static void scripted() {
        expect(List.of("SET a 10", "GET a", "DELETE a", "GET a"), List.of("10", "NULL"), "basic");
        expect(List.of("SET a 10", "SET b 10", "COUNT 10", "COUNT 20", "DELETE a", "COUNT 10", "SET b 30", "COUNT 10"),
                List.of("2", "0", "1", "0"), "count");
        expect(List.of("BEGIN", "SET a 10", "GET a", "BEGIN", "SET a 20", "GET a", "ROLLBACK", "GET a", "ROLLBACK",
                "GET a"), List.of("10", "20", "10", "NULL"), "nested rollback");
        expect(List.of("BEGIN", "SET a 30", "BEGIN", "SET a 40", "COMMIT", "GET a", "ROLLBACK"),
                List.of("40", "NO TRANSACTION"), "commit all");
        expect(List.of("SET a 50", "BEGIN", "GET a", "SET a 60", "BEGIN", "DELETE a", "GET a", "ROLLBACK", "GET a",
                "COMMIT", "GET a"), List.of("50", "NULL", "60", "60"), "delete in txn");
        expect(List.of("SET a 10", "BEGIN", "COUNT 10", "BEGIN", "DELETE a", "COUNT 10", "ROLLBACK", "COUNT 10"),
                List.of("1", "0", "1"), "count across rollback");
        expect(List.of("SET a 10", "BEGIN", "SET a 20", "BEGIN", "DELETE a", "SET b 20", "COUNT 20", "ROLLBACK",
                "COUNT 20", "GET a", "ROLLBACK", "GET a"), List.of("1", "1", "20", "10"), "hand-trace");
        expect(List.of("ROLLBACK", "COMMIT"), List.of("NO TRANSACTION", "NO TRANSACTION"), "no txn");
        expect(List.of("BEGIN", "SET a 1", "SET a 2", "SET a 3", "ROLLBACK", "GET a", "COUNT 1", "COUNT 3"),
                List.of("NULL", "0", "0"), "first touch wins");
        expect(List.of("BEGIN", "DELETE ghost", "ROLLBACK", "GET ghost"), List.of("NULL"), "delete absent");
        expect(List.of("get a", "FOO", "SET a", "  "), List.of("NULL", "ERROR unknown command: FOO",
                "ERROR usage: SET expects 2 argument(s)"), "errors and case");
    }

    static void randomCrossCheck(long seed) {
        Random rnd = new Random(seed);
        TransactionalStore s = new TransactionalStore();
        SnapshotStore ref = new SnapshotStore();
        String[] keys = {"a", "b", "c", "d"};
        String[] vals = {"1", "2", "3"};
        for (int step = 0; step < 3000; step++) {
            int op = rnd.nextInt(10);
            String k = keys[rnd.nextInt(keys.length)], v = vals[rnd.nextInt(vals.length)];
            switch (op) {
                case 0, 1, 2 -> { s.set(k, v); ref.set(k, v); }
                case 3 -> { s.delete(k); ref.delete(k); }
                case 4, 5 -> { s.begin(); ref.begin(); }
                case 6, 7 -> check(s.rollback() == ref.rollback(), "rollback");
                case 8 -> check(s.commit() == ref.commit(), "commit");
                default -> { }
            }
            for (String key : keys) check(Objects.equals(s.get(key), ref.get(key)), "get " + key + " seed " + seed);
            for (String val : vals) check(s.count(val) == ref.count(val), "count " + val + " seed " + seed);
        }
    }

    /** Every row of the "Examples" table in section 3.5: command -> exact printed line (null = no output). */
    static void docExamples() {
        String[][] rows = {
            {"SET a 10", null}, {"BEGIN", null}, {"SET a 20", null}, {"BEGIN", null},
            {"DELETE a", null}, {"SET b 20", null}, {"COUNT 20", "1"}, {"ROLLBACK", null},
            {"COUNT 20", "1"}, {"GET a", "20"}, {"GET b", "NULL"}, {"ROLLBACK", null},
            {"GET a", "10"}, {"ROLLBACK", "NO TRANSACTION"}, {"BEGIN", null}, {"SET c 5", null},
            {"BEGIN", null}, {"SET c 6", null}, {"COMMIT", null}, {"ROLLBACK", "NO TRANSACTION"},
            {"GET c", "6"}, {"COUNT 5", "0"}, {"FOO", "ERROR unknown command: FOO"},
        };
        Interpreter in = new Interpreter();
        for (int i = 0; i < rows.length; i++) {
            String got = in.execute(rows[i][0]);
            check(Objects.equals(got, rows[i][1]), "ex" + (i + 1) + " " + rows[i][0] + " -> " + got);
        }
    }

    public static void main(String[] args) {
        docExamples();
        scripted();
        for (long seed = 1; seed <= 200; seed++) randomCrossCheck(seed);
        System.out.println("Day09_KeyValueStore: all tests passed");
    }
}
