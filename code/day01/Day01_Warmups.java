import java.util.*;
import java.util.stream.*;

/** Day 1 warm-ups: five small, practical problems that exercise the Java toolkit end to end. */
public class Day01_Warmups {

    // >>> w1
    record Conversation(String id, String assignee, String status) {}

    /**
     * Problem 1. Open-load report: "assignee: count" for OPEN conversations,
     * sorted by count DESC, then assignee ASC. Unassigned (null assignee) is excluded.
     */
    static List<String> openLoadReport(List<Conversation> conversations) {
        Map<String, Integer> openByAssignee = new HashMap<>();
        for (Conversation c : conversations) {
            if (c == null || c.assignee() == null) continue;       // skip nulls and unassigned
            if (!"open".equalsIgnoreCase(c.status())) continue;    // null-safe: constant first
            openByAssignee.merge(c.assignee(), 1, Integer::sum);
        }
        List<Map.Entry<String, Integer>> rows = new ArrayList<>(openByAssignee.entrySet());
        rows.sort(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                .thenComparing(Map.Entry.comparingByKey()));
        List<String> report = new ArrayList<>(rows.size());
        for (Map.Entry<String, Integer> row : rows) report.add(row.getKey() + ": " + row.getValue());
        return report;
    }
    // <<< w1

    // >>> w2
    /**
     * Problem 2. Run-length encoding for a message of letters only: "aaabcc" -> "a3bc2".
     * A run of length 1 is written without a count. Counts may be multi-digit.
     */
    static String encode(String s) {
        if (s == null || s.isEmpty()) return "";
        StringBuilder out = new StringBuilder();
        int runStart = 0;
        for (int i = 1; i <= s.length(); i++) {
            // close the current run at end-of-input or when the character changes
            if (i == s.length() || s.charAt(i) != s.charAt(runStart)) {
                out.append(s.charAt(runStart));
                int len = i - runStart;
                if (len > 1) out.append(len);
                runStart = i;
            }
        }
        return out.toString();
    }

    static String decode(String encoded) {
        if (encoded == null || encoded.isEmpty()) return "";
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < encoded.length()) {
            char c = encoded.charAt(i++);
            if (Character.isDigit(c)) throw new IllegalArgumentException("count without a character at " + (i - 1));
            int count = 0;
            while (i < encoded.length() && Character.isDigit(encoded.charAt(i))) {
                count = Math.addExact(Math.multiplyExact(count, 10), encoded.charAt(i++) - '0');
            }
            int times = count == 0 ? 1 : count;
            for (int k = 0; k < times; k++) out.append(c);         // portable (StringBuilder.repeat is Java 21+)
        }
        return out.toString();
    }
    // <<< w2

    // >>> w3
    record Customer(String email, String name, long lastSeen) {}

    /**
     * Problem 3. Merge two customer exports. Emails match case-insensitively after trimming.
     * On conflict keep the record with the larger lastSeen; on a tie keep the one from `primary`.
     * Output sorted by normalised email. Records with a blank email are dropped.
     */
    static List<Customer> mergeCustomers(List<Customer> primary, List<Customer> secondary) {
        Map<String, Customer> byEmail = new HashMap<>();
        for (List<Customer> source : List.of(primary, secondary)) {   // order encodes tie priority
            for (Customer c : source) {
                if (c == null || c.email() == null || c.email().isBlank()) continue;
                String key = c.email().trim().toLowerCase(Locale.ROOT);
                Customer normalised = new Customer(key, c.name(), c.lastSeen());
                // strictly-greater keeps the earlier (primary) record on ties
                byEmail.merge(key, normalised, (kept, incoming) ->
                        incoming.lastSeen() > kept.lastSeen() ? incoming : kept);
            }
        }
        List<Customer> merged = new ArrayList<>(byEmail.values());
        merged.sort(Comparator.comparing(Customer::email));
        return merged;
    }
    // <<< w3

    // >>> w4
    /**
     * Problem 4. Reverse the order of words; collapse runs of spaces; trim ends (LeetCode 151).
     * Manual scan: O(n) time, no regex. Words are maximal runs of non-space characters.
     */
    static String reverseWords(String s) {
        StringBuilder out = new StringBuilder();
        int end = s.length() - 1;
        while (end >= 0) {
            while (end >= 0 && s.charAt(end) == ' ') end--;         // skip spaces from the right
            if (end < 0) break;
            int start = end;
            while (start >= 0 && s.charAt(start) != ' ') start--;   // start = index before the word
            if (out.length() > 0) out.append(' ');
            out.append(s, start + 1, end + 1);
            end = start;
        }
        return out.toString();
    }

    /** The one-liner you would mention first; fine unless the interviewer asks for no regex. */
    static String reverseWordsSimple(String s) {
        List<String> words = new ArrayList<>(Arrays.asList(s.trim().split("\\s+")));
        if (words.size() == 1 && words.get(0).isEmpty()) return "";
        Collections.reverse(words);
        return String.join(" ", words);
    }
    // <<< w4

    // >>> w5
    /**
     * Problem 5. Average first-response time per teammate.
     * Input lines: "conversationId,EVENT,epochSeconds,actor" with EVENT in {OPENED, REPLY}.
     * Lines may be out of order and may be malformed (skip them, count them).
     * The first REPLY at or after OPENED is credited to its actor. Conversations
     * with no reply, or with no OPENED event, are ignored.
     */
    record ResponseReport(SortedMap<String, Double> avgSecondsByTeammate, int skippedLines) {}
    private record Reply(long at, String actor) {}

    static ResponseReport averageFirstResponse(List<String> lines) {
        Map<String, Long> openedAt = new HashMap<>();
        int skipped = 0;

        // Pass 1: parse, validate, keep only what the answer needs.
        Map<String, List<Reply>> replies = new HashMap<>();
        for (String line : lines) {
            String[] f = line == null ? new String[0] : line.split(",", -1);
            if (f.length != 4 || f[0].isBlank()) { skipped++; continue; }
            long ts;
            try { ts = Long.parseLong(f[2].trim()); } catch (NumberFormatException e) { skipped++; continue; }
            String conv = f[0].trim(), event = f[1].trim(), actor = f[3].trim();
            switch (event) {
                case "OPENED" -> openedAt.merge(conv, ts, Math::min);           // earliest OPENED wins
                case "REPLY" -> {
                    if (actor.isEmpty()) { skipped++; continue; }
                    replies.computeIfAbsent(conv, k -> new ArrayList<>()).add(new Reply(ts, actor));
                }
                default -> skipped++;
            }
        }

        // Pass 2: per conversation, the earliest reply at or after OPENED.
        // (Two passes because lines are out of order: OPENED may arrive after its replies.)
        Map<String, long[]> sumAndCount = new HashMap<>();                     // actor -> [sum, count]
        for (Map.Entry<String, Long> e : openedAt.entrySet()) {
            long opened = e.getValue();
            Reply first = null;
            for (Reply r : replies.getOrDefault(e.getKey(), List.of())) {
                if (r.at() >= opened && (first == null || r.at() < first.at())) first = r;
            }
            if (first == null) continue;                                       // never answered
            long[] acc = sumAndCount.computeIfAbsent(first.actor(), a -> new long[2]);
            acc[0] += first.at() - opened;
            acc[1]++;
        }

        SortedMap<String, Double> avg = new TreeMap<>();
        sumAndCount.forEach((actor, acc) -> avg.put(actor, (double) acc[0] / acc[1]));
        return new ResponseReport(avg, skipped);
    }
    // <<< w5

    // ------------------------------------------------------------------ tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    public static void main(String[] args) {
        testW1(); testW2(); testW3(); testW4(); testW5();
        System.out.println("Day01_Warmups: PASS (" + checks + " checks)");
    }

    static void testW1() {
        List<Conversation> cs = Arrays.asList(
                new Conversation("c1", "bob", "open"), new Conversation("c2", "alice", "open"),
                new Conversation("c3", "bob", "closed"), new Conversation("c4", "alice", "OPEN"),
                new Conversation("c5", "carol", "open"), new Conversation("c6", null, "open"),
                null, new Conversation("c7", "bob", "open"), new Conversation("c8", "dave", null));
        check(openLoadReport(cs).equals(List.of("alice: 2", "bob: 2", "carol: 1")), "W1 example");
        check(openLoadReport(List.of()).isEmpty(), "W1 empty");
        check(openLoadReport(List.of(new Conversation("c1", "zed", "closed"))).isEmpty(), "W1 example 3");
        check(openLoadReport(List.of(new Conversation("c1", "amy", "open"), new Conversation("c2", "ben", "open"),
                new Conversation("c3", "ben", "open"))).equals(List.of("ben: 2", "amy: 1")), "W1 example 2");

        Random rnd = new Random(1);
        String[] names = {"a", "b", "c", "d", "e"};
        String[] statuses = {"open", "closed", "snoozed"};
        for (int t = 0; t < 2000; t++) {
            List<Conversation> in = new ArrayList<>();
            int n = rnd.nextInt(30);
            for (int i = 0; i < n; i++)
                in.add(new Conversation("c" + i, names[rnd.nextInt(names.length)], statuses[rnd.nextInt(3)]));
            // brute force: stream grouping, then sort
            Map<String, Long> g = in.stream().filter(c -> c.status().equals("open"))
                    .collect(Collectors.groupingBy(Conversation::assignee, Collectors.counting()));
            List<String> expected = g.entrySet().stream()
                    .sorted((x, y) -> x.getValue().equals(y.getValue())
                            ? x.getKey().compareTo(y.getKey()) : Long.compare(y.getValue(), x.getValue()))
                    .map(e -> e.getKey() + ": " + e.getValue()).toList();
            check(openLoadReport(in).equals(expected), "W1 random");
        }
    }

    static void testW2() {
        check(encode("aaabcc").equals("a3bc2"), "W2 encode example");
        check(decode("a3bc2").equals("aaabcc"), "W2 decode example");
        check(encode("").isEmpty() && decode("").isEmpty(), "W2 empty");
        check(encode("z").equals("z"), "W2 single");
        check(encode("abc").equals("abc"), "W2 example 2");
        check(encode("z".repeat(12)).equals("z12"), "W2 example 3");
        check(decode("x12").equals("x".repeat(12)), "W2 multi-digit count");
        check(encode("q".repeat(100)).equals("q100"), "W2 long run");
        boolean threw = false;
        try { decode("3a"); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "W2 malformed input rejected");
        Random rnd = new Random(2);
        for (int t = 0; t < 5000; t++) {
            StringBuilder sb = new StringBuilder();
            int n = rnd.nextInt(40);
            for (int i = 0; i < n; i++) sb.append((char) ('a' + rnd.nextInt(3)));
            String s = sb.toString();
            check(decode(encode(s)).equals(s), "W2 round trip " + s);
            check(encode(s).length() <= Math.max(0, 2 * s.length()), "W2 bound");
        }
    }

    static void testW3() {
        List<Customer> a = List.of(new Customer(" Ann@X.com ", "Ann", 10),
                new Customer("bob@x.com", "Bob", 5), new Customer("", "Nobody", 1));
        List<Customer> b = List.of(new Customer("ann@x.com", "Ann B", 20),
                new Customer("BOB@x.com", "Bobby", 5), new Customer("cy@x.com", "Cy", 1));
        List<Customer> m = mergeCustomers(a, b);
        check(m.equals(List.of(new Customer("ann@x.com", "Ann B", 20),
                new Customer("bob@x.com", "Bob", 5),               // tie -> primary wins
                new Customer("cy@x.com", "Cy", 1))), "W3 example");
        check(mergeCustomers(List.of(), List.of()).isEmpty(), "W3 empty");
        check(mergeCustomers(List.of(new Customer("a@x.com", "A", 1)), List.of())
                .equals(List.of(new Customer("a@x.com", "A", 1))), "W3 example 2");
    }

    static void testW4() {
        check(reverseWords("  the sky  is blue ").equals("blue is sky the"), "W4 example");
        check(reverseWords("").isEmpty() && reverseWords("   ").isEmpty(), "W4 blank");
        check(reverseWords("one").equals("one"), "W4 single");
        check(reverseWords("a good   example").equals("example good a"), "W4 example 2");
        Random rnd = new Random(4);
        for (int t = 0; t < 5000; t++) {
            StringBuilder sb = new StringBuilder();
            int n = rnd.nextInt(25);
            for (int i = 0; i < n; i++) sb.append(rnd.nextInt(3) == 0 ? ' ' : (char) ('a' + rnd.nextInt(3)));
            String s = sb.toString();
            check(reverseWords(s).equals(reverseWordsSimple(s)), "W4 random '" + s + "'");
        }
    }

    static void testW5() {
        List<String> lines = List.of(
                "c1,OPENED,100,customer",
                "c1,REPLY,160,alice",
                "c1,REPLY,130,bob",           // out of order: bob replied first
                "c2,REPLY,250,alice",
                "c2,OPENED,200,customer",
                "c3,OPENED,300,customer",     // never replied: ignored
                "c4,REPLY,50,carol",          // never opened: ignored
                "garbage",
                "c5,OPENED,notANumber,x",
                "c6,CLOSED,1,x",
                "c7,REPLY,1,");
        ResponseReport r = averageFirstResponse(lines);
        check(r.avgSecondsByTeammate().equals(new TreeMap<>(Map.of("alice", 50.0, "bob", 30.0))), "W5 averages");
        check(r.skippedLines() == 4, "W5 skipped count");
        check(averageFirstResponse(List.of()).avgSecondsByTeammate().isEmpty(), "W5 empty");
        ResponseReport before = averageFirstResponse(List.of("c1,OPENED,100,x", "c1,REPLY,90,al", "c1,REPLY,110,bo"));
        check(before.avgSecondsByTeammate().equals(new TreeMap<>(Map.of("bo", 10.0))), "W5 reply before open ignored");
    }
}
