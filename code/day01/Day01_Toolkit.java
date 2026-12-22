import java.util.*;
import java.util.stream.*;

/**
 * Day 1 — executable proof of every Java idiom and pitfall claimed in the Java-fluency part of Day 1.
 * Each check() is a claim made in the markdown.
 */
public class Day01_Toolkit {

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    public static void main(String[] args) {
        integerCachePitfall();
        overflow();
        comparators();
        mapIdioms();
        listFactories();
        iteration();
        strings();
        charArithmetic();
        arraysUtilities();
        dequeAsStackAndQueue();
        recordsAsKeys();
        System.out.println("Day01_Toolkit: PASS (" + checks + " checks)");
    }

    // 4.1 Boxed == compares references; only -128..127 are guaranteed cached.
    static void integerCachePitfall() {
        Integer a = 127, b = 127;
        check(a == b, "values in [-128,127] come from Integer cache");
        Integer c = Integer.valueOf(1000), d = Integer.valueOf(1000);
        check(c.equals(d), "equals compares values");
        Map<String, Integer> m = new HashMap<>();
        m.put("x", 1000); m.put("y", 1000);
        check(m.get("x").equals(m.get("y")), "always use equals (or intValue) for boxed values");
        check(m.get("x").intValue() == m.get("y").intValue(), "unboxing then == is fine");
        Integer auto = 127;
        check(auto == Integer.valueOf(127), "autoboxing calls Integer.valueOf, which returns the cached instance");
        check(m.get("x") != m.get("y"), "default JVM: 1000 is outside the cache, so == compares two distinct objects");
        boolean threw = false;
        try { int missing = m.get("missing"); check(missing == 0, "unreachable"); }
        catch (NullPointerException e) { threw = true; }
        check(threw, "unboxing a null Integer into an int throws NullPointerException");
    }

    // 4.2 int overflow is silent; use long or Math.*Exact.
    static void overflow() {
        int big = Integer.MAX_VALUE;
        check(big + 1 == Integer.MIN_VALUE, "int overflow wraps silently");
        long safe = (long) big + 1;
        check(safe == 2147483648L, "widen BEFORE the arithmetic");
        boolean threw = false;
        try { Math.addExact(big, 1); } catch (ArithmeticException e) { threw = true; }
        check(threw, "Math.addExact throws on overflow");
        int lo = 2_000_000_000, hi = 2_100_000_000;
        int mid = lo + (hi - lo) / 2;
        check(mid == 2_050_000_000, "overflow-safe midpoint");
        check((lo + hi) / 2 < 0, "(lo+hi)/2 overflows for large ints");
        check(Math.abs(Integer.MIN_VALUE) == Integer.MIN_VALUE, "abs(MIN_VALUE) is still negative");
        check(Math.floorMod(-7, 3) == 2 && (-7 % 3) == -1, "% keeps the sign of the dividend; floorMod does not");
        int x = 100_000;
        check((long) x * x == 10_000_000_000L, "cast one operand first: the multiply happens in long");
        check((long) (x * x) != 10_000_000_000L, "cast after the multiply: the int product has already wrapped");
        threw = false;
        try { Math.multiplyExact(x, x); } catch (ArithmeticException e) { threw = true; }
        check(threw, "Math.multiplyExact throws on overflow");
    }

    // 4.3 Comparators: never subtract; compose with comparing/thenComparing.
    record Ticket(String id, int priority, long createdAt) {}

    static void comparators() {
        int[][] pairs = {{Integer.MIN_VALUE, 0}, {1, 0}};
        Comparator<int[]> broken = (x, y) -> x[0] - y[0];                 // overflows
        Comparator<int[]> correct = (x, y) -> Integer.compare(x[0], y[0]);
        check(broken.compare(pairs[0], pairs[1]) > 0, "subtraction comparator misorders MIN_VALUE vs 1");
        check(correct.compare(pairs[0], pairs[1]) < 0, "Integer.compare orders correctly");
        int[] lo = {Integer.MIN_VALUE}, zero = {0}, one = {1};
        check(broken.compare(lo, zero) < 0 && broken.compare(zero, one) < 0 && broken.compare(lo, one) > 0,
                "subtraction comparator is not transitive: MIN < 0 < 1 but MIN > 1");

        List<Ticket> tickets = new ArrayList<>(List.of(
                new Ticket("t3", 1, 30), new Ticket("t1", 2, 20),
                new Ticket("t2", 2, 10), new Ticket("t4", 1, 30)));
        // priority DESC, then createdAt ASC, then id ASC (total order => deterministic output)
        Comparator<Ticket> order = Comparator.comparingInt(Ticket::priority).reversed()
                .thenComparingLong(Ticket::createdAt)
                .thenComparing(Ticket::id);
        tickets.sort(order);
        check(tickets.stream().map(Ticket::id).toList().equals(List.of("t2", "t1", "t3", "t4")),
                "multi-key comparator");

        List<Ticket> again = new ArrayList<>(tickets);
        Comparator<Ticket> wholeChainReversed = Comparator.comparingInt(Ticket::priority)
                .thenComparingLong(Ticket::createdAt).reversed();
        again.sort(wholeChainReversed);
        check(again.get(0).id().equals("t1") && again.get(1).id().equals("t2"),
                "reversed() at the end reverses every key built before it (createdAt becomes DESC too)");
        Comparator<Ticket> keyOnly = Comparator.comparing(Ticket::priority, Comparator.reverseOrder())
                .thenComparingLong(Ticket::createdAt).thenComparing(Ticket::id);
        again.sort(keyOnly);
        check(again.equals(tickets), "comparing(key, reverseOrder()) reverses just that key");

        TreeSet<Ticket> byPriorityOnly = new TreeSet<>(Comparator.comparingInt(Ticket::priority));
        byPriorityOnly.addAll(tickets);
        check(byPriorityOnly.size() == 2, "TreeSet treats compare == 0 as a duplicate and silently drops it");
        TreeSet<Ticket> total = new TreeSet<>(order);
        total.addAll(tickets);
        check(total.size() == 4, "ending the chain with a unique key keeps every element");

        PriorityQueue<Integer> maxHeap = new PriorityQueue<>(Comparator.reverseOrder());
        maxHeap.addAll(List.of(3, 9, 1));
        check(maxHeap.poll() == 9, "max-heap via reverseOrder");

        PriorityQueue<Integer> pq = new PriorityQueue<>(List.of(5, 1, 4, 2, 3));
        check(pq.peek() == 1, "the head is the minimum");
        check(!new ArrayList<>(pq).equals(List.of(1, 2, 3, 4, 5)), "PriorityQueue iteration order is NOT sorted");
    }

    // 4.4 Map idioms.
    static void mapIdioms() {
        String[] tags = {"billing", "bug", "billing", "refund", "bug", "billing"};
        Map<String, Integer> freq = new HashMap<>();
        for (String t : tags) freq.merge(t, 1, Integer::sum);
        check(freq.get("billing") == 3 && freq.get("bug") == 2, "merge counts");
        check(freq.getOrDefault("missing", 0) == 0, "getOrDefault");

        Map<String, List<String>> byAssignee = new HashMap<>();
        byAssignee.computeIfAbsent("alice", k -> new ArrayList<>()).add("c1");
        byAssignee.computeIfAbsent("alice", k -> new ArrayList<>()).add("c2");
        check(byAssignee.get("alice").equals(List.of("c1", "c2")), "computeIfAbsent multimap");

        // merge returning null removes the entry: decrement-and-delete in one line
        freq.merge("refund", -1, (oldV, delta) -> oldV + delta == 0 ? null : oldV + delta);
        check(!freq.containsKey("refund"), "merge -> null removes key");

        TreeMap<Integer, String> tm = new TreeMap<>(Map.of(10, "a", 20, "b", 30, "c"));
        check(tm.floorKey(25) == 20 && tm.ceilingKey(25) == 30, "TreeMap floor/ceiling");
        check(tm.floorKey(5) == null, "floorKey returns null when absent — unbox carefully");
        check(tm.headMap(20).size() == 1 && tm.headMap(20, true).size() == 2, "headMap exclusive by default");
        check(tm.tailMap(20).size() == 2 && tm.subMap(10, 30).size() == 2, "tailMap inclusive, subMap half-open");
        boolean threw = false;
        try { int k = tm.floorKey(5); check(k == 0, "unreachable"); }
        catch (NullPointerException e) { threw = true; }
        check(threw, "unboxing a null floorKey into an int throws NullPointerException");
    }

    // 4.5 List factories and their traps.
    static void listFactories() {
        List<Integer> fixed = Arrays.asList(1, 2, 3);
        fixed.set(0, 9);                                                   // allowed: write-through
        boolean threw = false;
        try { fixed.add(4); } catch (UnsupportedOperationException e) { threw = true; }
        check(threw, "Arrays.asList is fixed-size");

        List<Integer> immutable = List.of(1, 2, 3);
        threw = false;
        try { immutable.set(0, 9); } catch (UnsupportedOperationException e) { threw = true; }
        check(threw, "List.of is immutable");
        threw = false;
        try { List.of(1, null); } catch (NullPointerException e) { threw = true; }
        check(threw, "List.of rejects nulls");

        List<Integer> nums = new ArrayList<>(List.of(5, 6, 7));
        nums.remove(Integer.valueOf(5));                                   // remove by value
        nums.remove(0);                                                    // remove by index
        check(nums.equals(List.of(7)), "remove(Object) vs remove(int index)");

        int[] prim = {3, 1, 2};
        List<Integer> boxed = Arrays.stream(prim).boxed().collect(Collectors.toList());
        check(boxed.equals(List.of(3, 1, 2)), "int[] -> List<Integer>");
        int[] back = boxed.stream().mapToInt(Integer::intValue).toArray();
        check(Arrays.equals(back, prim), "List<Integer> -> int[]");

        threw = false;
        try { Stream.of(1, 2).toList().add(3); } catch (UnsupportedOperationException e) { threw = true; }
        check(threw, "stream.toList() is unmodifiable");
        List<Integer> backing = new ArrayList<>(List.of(1));
        List<Integer> view = Collections.unmodifiableList(backing);
        backing.add(2);
        check(view.size() == 2, "unmodifiableList is a read-only VIEW: changes to the backing list show through");
    }

    // 4.6 Iteration and modification.
    static void iteration() {
        List<Integer> xs = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6));
        boolean threw = false;
        try {
            for (Integer x : xs) if (x % 2 == 0) xs.remove(x);
        } catch (ConcurrentModificationException e) { threw = true; }
        check(threw, "structural modification during for-each is fail-fast");

        xs = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6));
        xs.removeIf(x -> x % 2 == 0);
        check(xs.equals(List.of(1, 3, 5)), "removeIf");

        Map<String, Integer> m = new HashMap<>(Map.of("a", 1, "b", 2, "c", 3));
        m.entrySet().removeIf(e -> e.getValue() > 1);
        check(m.equals(Map.of("a", 1)), "remove from map while iterating via entrySet().removeIf");
    }

    // 4.7 Strings.
    static void strings() {
        String a = "hello", b = new String("hello");
        check(a != b && a.equals(b), "== is identity, equals is value");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3; i++) sb.append(i).append(',');
        sb.setLength(sb.length() - 1);                                     // drop trailing comma
        check(sb.toString().equals("0,1,2"), "StringBuilder + setLength");
        check(String.join(",", List.of("x", "y")).equals("x,y"), "String.join");
        check(Arrays.equals("a  b ".trim().split("\\s+"), new String[]{"a", "b"}), "split on regex runs");
        check(Arrays.equals("a,b,,".split(","), new String[]{"a", "b"}), "split drops trailing empties");
        check("a,b,,".split(",", -1).length == 4, "limit -1 keeps trailing empties");
        check(Arrays.equals("a|b".split("|"), new String[]{"a", "|", "b"}), "unescaped | is regex alternation of empties: splits between every char");
        check("a.b".split(".").length == 0 && "a.b".split("\\.").length == 2, "unescaped . matches everything");
        check(Arrays.equals("".split("\\s+"), new String[]{""}), "\"\".split(...) returns one empty string, not zero strings");
        check(Arrays.equals(" a b".split("\\s+"), new String[]{"", "a", "b"}), "a leading separator yields a leading empty string: trim first");
        check(!"TITLE".toLowerCase(Locale.forLanguageTag("tr")).equals("title")
                && "TITLE".toLowerCase(Locale.ROOT).equals("title"), "default-locale lowercasing is locale-sensitive");
        check("abc".substring(1, 2).equals("b"), "substring [begin, end)");
        check("Hello".chars().filter(Character::isUpperCase).count() == 1, "chars() stream");
        char[] cs = "dcba".toCharArray();
        Arrays.sort(cs);
        check(new String(cs).equals("abcd"), "sort chars -> canonical key");
        check(String.valueOf(42).equals("42") && Integer.parseInt("-42") == -42, "int <-> String");
        check("x".repeat(3).equals("xxx") && " ".isBlank(), "repeat / isBlank (Java 11)");
    }

    // 4.8 char arithmetic.
    static void charArithmetic() {
        int[] counts = new int[26];
        for (char c : "banana".toCharArray()) counts[c - 'a']++;
        check(counts['a' - 'a'] == 3 && counts['n' - 'a'] == 2, "int[26] counting");
        check('7' - '0' == 7, "digit char -> int");
        check((char) ('a' + 2) == 'c', "int -> char needs a cast");
        check('a' + 1 == 98, "char arithmetic promotes to int");
        check(Character.isLetterOrDigit('_') == false, "Character helpers");
        check(Character.toLowerCase('Q') == 'q', "toLowerCase");
    }

    // 4.9 Arrays utilities.
    static void arraysUtilities() {
        int[] dist = new int[4];
        Arrays.fill(dist, Integer.MAX_VALUE);
        check(dist[3] == Integer.MAX_VALUE, "Arrays.fill");
        int[][] grid = new int[2][3];
        for (int[] row : grid) Arrays.fill(row, -1);
        check(grid[1][2] == -1, "fill a 2-D array row by row");
        int[] copy = Arrays.copyOfRange(new int[]{1, 2, 3, 4}, 1, 3);
        check(Arrays.equals(copy, new int[]{2, 3}), "copyOfRange [from, to)");
        int[][] intervals = {{5, 6}, {1, 3}, {2, 4}};
        Arrays.sort(intervals, Comparator.comparingInt(iv -> iv[0]));
        check(intervals[0][0] == 1 && intervals[2][0] == 5, "sort 2-D array by first column");
        int[] sorted = {1, 3, 5, 7};
        check(Arrays.binarySearch(sorted, 5) == 2, "binarySearch found");
        check(Arrays.binarySearch(sorted, 4) == -3, "binarySearch missing -> -(insertionPoint)-1");
        check(Arrays.toString(new int[]{1, 2}).equals("[1, 2]"), "Arrays.toString for debugging");
        check(!new int[]{1}.equals(new int[]{1}) && Arrays.equals(new int[]{1}, new int[]{1}),
                "arrays use identity equals; use Arrays.equals");
    }

    // 4.10 Deque as stack and as queue.
    static void dequeAsStackAndQueue() {
        Deque<Integer> stack = new ArrayDeque<>();
        stack.push(1); stack.push(2);
        check(stack.peek() == 2 && stack.pop() == 2, "push/pop/peek operate on the head");
        Deque<Integer> queue = new ArrayDeque<>();
        queue.offer(1); queue.offer(2);
        check(queue.poll() == 1, "offer at tail, poll from head");
        check(new ArrayDeque<Integer>().poll() == null, "poll on empty returns null");
        boolean threw = false;
        try { new ArrayDeque<Integer>().pop(); } catch (NoSuchElementException e) { threw = true; }
        check(threw, "pop on empty throws");
        threw = false;
        try { new ArrayDeque<Integer>().offer(null); } catch (NullPointerException e) { threw = true; }
        check(threw, "ArrayDeque rejects null");

        Stack<Integer> legacy = new Stack<>();
        Deque<Integer> modern = new ArrayDeque<>();
        for (int i = 1; i <= 3; i++) { legacy.push(i); modern.push(i); }
        check(new ArrayList<>(legacy).equals(List.of(1, 2, 3)), "Stack iterates bottom-to-top");
        check(new ArrayList<>(modern).equals(List.of(3, 2, 1)), "ArrayDeque used as a stack iterates top-to-bottom");
    }

    // 4.11 Records give value semantics — ideal composite keys. Arrays do not.
    record Cell(int row, int col) {}

    static void recordsAsKeys() {
        Set<Cell> seen = new HashSet<>();
        seen.add(new Cell(1, 2));
        check(seen.contains(new Cell(1, 2)), "record equals/hashCode by components");
        Set<int[]> broken = new HashSet<>();
        broken.add(new int[]{1, 2});
        check(!broken.contains(new int[]{1, 2}), "int[] as key uses identity: never do this");
        Set<List<Integer>> ok = new HashSet<>();
        ok.add(List.of(1, 2));
        check(ok.contains(List.of(1, 2)), "List<Integer> works as a value key");
        Set<Long> packed = new HashSet<>();
        packed.add(((long) 1 << 32) | (2 & 0xffffffffL));
        check(packed.contains(((long) 1 << 32) | (2 & 0xffffffffL)), "pack two ints into a long key");

        List<Integer> key = new ArrayList<>(List.of(1));
        Set<List<Integer>> keyed = new HashSet<>();
        keyed.add(key);
        key.add(2);                                                        // mutate while inside the set
        check(!keyed.contains(key) && keyed.size() == 1, "a mutated key is stranded under its old hash");
    }
}
