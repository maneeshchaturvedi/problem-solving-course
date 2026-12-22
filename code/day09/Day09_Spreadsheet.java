import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Practice P4: spreadsheet cells with =A1+B2-3 formulas; evaluate all, flag cycles. */
public class Day09_Spreadsheet {

    // >>> p4-sheet
    /**
     * A cell holds an integer literal ("42", "-7") or a formula ("=A1+B2-3"): terms joined by + or -, each
     * term an integer or a cell reference. Unset cells count as 0. A cell that is on a cycle, or depends
     * (transitively) on one, evaluates to "#CYCLE". DFS with three colours + memoisation: O(cells + refs).
     */
    static final class Spreadsheet {
        private record Term(int sign, String ref, long constant) {}   // ref == null -> constant term

        private static final Pattern CELL = Pattern.compile("[A-Z]+[1-9][0-9]*");
        private static final Pattern TERM = Pattern.compile("([+-])?\\s*([A-Z]+[1-9][0-9]*|[0-9]+)\\s*");
        private static final String CYCLE = "#CYCLE";

        private final Map<String, List<Term>> cells = new HashMap<>();

        void set(String cell, String input) {
            if (!CELL.matcher(cell).matches()) throw new IllegalArgumentException("bad cell " + cell);
            cells.put(cell, parse(input.strip()));             // parse at write time: fail fast, evaluate fast
        }

        private static List<Term> parse(String input) {
            boolean formula = input.startsWith("=");
            String expr = formula ? input.substring(1).strip() : input;
            List<Term> terms = new ArrayList<>();
            Matcher m = TERM.matcher(expr);
            int pos = 0;
            while (pos < expr.length()) {
                if (!m.find(pos) || m.start() != pos) throw new IllegalArgumentException("bad formula: " + input);
                if (m.group(1) == null && !terms.isEmpty()) throw new IllegalArgumentException("missing operator: " + input);
                int sign = "-".equals(m.group(1)) ? -1 : 1;
                String token = m.group(2);
                terms.add(Character.isLetter(token.charAt(0))
                        ? new Term(sign, token, 0)
                        : new Term(sign, null, Long.parseLong(token)));
                pos = m.end();
            }
            if (terms.isEmpty()) throw new IllegalArgumentException("empty input");
            if (!formula && (terms.size() != 1 || terms.get(0).ref() != null))
                throw new IllegalArgumentException("a plain value must be one integer (formulas start with '='): " + input);
            return terms;
        }

        /** Every set cell -> its value as a string, or "#CYCLE". Sorted by cell name for stable output. */
        Map<String, String> evaluateAll() {
            Map<String, Long> value = new HashMap<>();         // BLACK with a value
            Set<String> broken = new HashSet<>();              // BLACK with #CYCLE
            Set<String> onStack = new HashSet<>();             // GRAY
            Map<String, String> out = new TreeMap<>();
            for (String cell : cells.keySet()) {
                Long v = eval(cell, value, broken, onStack);
                out.put(cell, v == null ? CYCLE : Long.toString(v));
            }
            return out;
        }

        /** @return the value, or null if the cell is on / depends on a cycle. */
        private Long eval(String cell, Map<String, Long> value, Set<String> broken, Set<String> onStack) {
            if (value.containsKey(cell)) return value.get(cell);
            if (broken.contains(cell)) return null;
            if (!onStack.add(cell)) return null;               // GRAY again: back edge = cycle
            List<Term> terms = cells.getOrDefault(cell, List.of());   // unset cell: empty sum = 0
            long sum = 0;
            boolean ok = true;
            for (Term t : terms) {
                if (t.ref() == null) { sum += t.sign() * t.constant(); continue; }
                Long v = eval(t.ref(), value, broken, onStack);
                if (v == null) ok = false;                     // keep going: still colour everything reachable
                else sum += t.sign() * v;
            }
            onStack.remove(cell);
            if (ok) value.put(cell, sum);
            else broken.add(cell);
            return ok ? sum : null;
        }
    }
    // <<< p4-sheet

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static void scripted() {
        Spreadsheet s = new Spreadsheet();
        s.set("A1", "5");
        s.set("B1", "=A1+2");
        s.set("C1", "=A1 + B1 - 1");
        s.set("D1", "=Z9+C1");                                 // Z9 unset -> 0
        s.set("E1", "-3");
        check(s.evaluateAll().equals(Map.of("A1", "5", "B1", "7", "C1", "11", "D1", "11", "E1", "-3")),
                "basic " + s.evaluateAll());
        s.set("A1", "=C1");                                    // A1 -> C1 -> A1, B1 : cycle
        Map<String, String> r = s.evaluateAll();
        check(r.equals(Map.of("A1", "#CYCLE", "B1", "#CYCLE", "C1", "#CYCLE", "D1", "#CYCLE", "E1", "-3")),
                "cycle " + r);
        Spreadsheet self = new Spreadsheet();
        self.set("A1", "=A1+1");
        self.set("B1", "=1+2+3");
        check(self.evaluateAll().equals(Map.of("A1", "#CYCLE", "B1", "6")), "self loop");
        for (String bad : new String[] {"", "=", "=A1+", "=A1 B1", "A1", "=a1", "1+2", "=A0", "=+"}) {
            boolean threw = false;
            try { new Spreadsheet().set("A1", bad); } catch (IllegalArgumentException e) { threw = true; }
            check(threw, "should reject '" + bad + "'");
        }
        Spreadsheet neg = new Spreadsheet();
        neg.set("A1", "=-B1-4");
        neg.set("B1", "10");
        check(neg.evaluateAll().get("A1").equals("-14"), "leading minus");
    }

    /** Oracle: a cell is broken iff it can reach a node that lies on a cycle; others by fixed-point iteration. */
    static Map<String, String> brute(Map<String, List<String>> refs, Map<String, Long> constants, List<String> names) {
        Map<String, Set<String>> reach = new HashMap<>();
        for (String c : names) {
            Set<String> seen = new HashSet<>();
            Deque<String> st = new ArrayDeque<>(refs.getOrDefault(c, List.of()));
            while (!st.isEmpty()) {
                String x = st.pop();
                if (seen.add(x)) st.addAll(refs.getOrDefault(x, List.of()));
            }
            reach.put(c, seen);
        }
        Map<String, Long> val = new HashMap<>();
        for (String c : names) val.put(c, 0L);
        for (int round = 0; round <= names.size(); round++) {
            Map<String, Long> next = new HashMap<>();
            for (String c : names) {
                long v = constants.getOrDefault(c, 0L);
                for (String x : refs.getOrDefault(c, List.of())) v += val.getOrDefault(x, 0L);
                next.put(c, v);
            }
            val = next;
        }
        Map<String, String> out = new TreeMap<>();
        for (String c : names) {
            boolean broken = false;
            for (String x : reach.get(c)) if (reach.get(x).contains(x)) broken = true;
            out.put(c, broken ? "#CYCLE" : Long.toString(val.get(c)));
        }
        return out;
    }

    static void randomCrossCheck(long seed) {
        Random rnd = new Random(seed);
        int n = 1 + rnd.nextInt(8);
        List<String> names = new ArrayList<>();
        for (int i = 1; i <= n; i++) names.add("A" + i);
        Spreadsheet s = new Spreadsheet();
        Map<String, List<String>> refs = new HashMap<>();
        Map<String, Long> constants = new HashMap<>();
        for (String c : names) {
            StringBuilder f = new StringBuilder("=");
            long k = rnd.nextInt(10);
            f.append(k);
            constants.put(c, k);
            List<String> r = new ArrayList<>();
            int terms = rnd.nextInt(3);
            for (int t = 0; t < terms; t++) {
                String target = "A" + (1 + rnd.nextInt(n + 1));   // may reference an unset cell
                f.append('+').append(target);
                if (names.contains(target)) r.add(target);
            }
            refs.put(c, r);
            s.set(c, f.toString());
        }
        check(s.evaluateAll().equals(brute(refs, constants, names)), "seed " + seed + " " + s.evaluateAll());
    }

    /** Every row of the "Examples" table for P4, asserted in order. */
    static void docExamples() {
        Spreadsheet s = new Spreadsheet();
        s.set("A1", "5");                                                                     // 1
        s.set("B1", "=A1+3");                                                                 // 2
        s.set("C1", "=B1 - A1 - 10");                                                         // 3
        check(s.evaluateAll().toString().equals("{A1=5, B1=8, C1=-7}"), "ex4 " + s.evaluateAll());      // 4
        s.set("D1", "=Z9+2");                                                                 // 5
        check(s.evaluateAll().get("D1").equals("2") && !s.evaluateAll().containsKey("Z9"), "ex5");
        s.set("E1", "=F1");                                                                   // 6
        s.set("F1", "=E1+1");
        s.set("G1", "=F1+A1");
        Map<String, String> r = s.evaluateAll();
        check(r.equals(Map.of("A1", "5", "B1", "8", "C1", "-7", "D1", "2",
                "E1", "#CYCLE", "F1", "#CYCLE", "G1", "#CYCLE")), "ex6 " + r);
        check(r.toString().equals("{A1=5, B1=8, C1=-7, D1=2, E1=#CYCLE, F1=#CYCLE, G1=#CYCLE}"), "ex6 order " + r);
        boolean threw = false;                                                                // 7
        try { s.set("H1", "=A1 B1"); } catch (IllegalArgumentException e) { threw = true; }
        check(threw && !s.evaluateAll().containsKey("H1"), "ex7");
        threw = false;                                                                        // 8
        try { s.set("a1", "5"); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "ex8");
        s.set("A1", "=A1");                                                                   // 9
        Map<String, String> r2 = s.evaluateAll();
        check(r2.toString().equals("{A1=#CYCLE, B1=#CYCLE, C1=#CYCLE, D1=2, E1=#CYCLE, F1=#CYCLE, G1=#CYCLE}"),
                "ex9 " + r2);
    }

    public static void main(String[] args) {
        docExamples();
        scripted();
        for (long seed = 1; seed <= 2000; seed++) randomCrossCheck(seed);
        System.out.println("Day09_Spreadsheet: all tests passed");
    }
}
