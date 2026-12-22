import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.NavigableMap;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;

/** Verifies every Java API behaviour claimed in day-05 notes (not solution code). */
public class Day05_ApiFacts {
    private static int checks = 0;

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
        checks++;
    }

    record Person(String name, int age) { }

    public static void main(String[] args) {
        // PriorityQueue: min-heap by default, iteration order is the array (heap) order, not sorted.
        PriorityQueue<Integer> pq = new PriorityQueue<>();
        for (int x : new int[] {5, 1, 4, 2, 3}) pq.offer(x);
        check(pq.toString().equals("[1, 2, 4, 5, 3]"), "iteration/toString shows heap array order");
        check(pq.peek() == 1, "min-heap root");
        List<Integer> polled = new ArrayList<>();
        while (!pq.isEmpty()) polled.add(pq.poll());
        check(polled.equals(List.of(1, 2, 3, 4, 5)), "poll order sorted");
        PriorityQueue<Integer> maxHeap = new PriorityQueue<>(Comparator.reverseOrder());
        maxHeap.addAll(List.of(3, 9, 1));
        check(maxHeap.peek() == 9, "reverseOrder -> max-heap");
        check(pq.poll() == null && pq.peek() == null, "empty poll/peek return null");
        boolean threw = false;
        try { pq.remove(); } catch (java.util.NoSuchElementException e) { threw = true; }
        check(threw, "empty remove() throws");
        threw = false;
        try { pq.offer(null); } catch (NullPointerException e) { threw = true; }
        check(threw, "PriorityQueue rejects null");
        PriorityQueue<Integer> dup = new PriorityQueue<>(List.of(2, 2, 1));
        check(dup.remove(Integer.valueOf(2)) && dup.size() == 2, "remove(Object) removes one occurrence");

        // Comparator pitfalls.
        Comparator<Integer> subtraction = (a, b) -> a - b;
        check(subtraction.compare(Integer.MIN_VALUE, 1) > 0, "a - b overflows: MIN_VALUE judged > 1");
        check(Integer.compare(Integer.MIN_VALUE, 1) < 0, "Integer.compare is correct");
        List<Person> people = new ArrayList<>(List.of(new Person("bo", 30), new Person("al", 30), new Person("cy", 25)));
        people.sort(Comparator.comparingInt(Person::age).thenComparing(Person::name).reversed());
        check(people.stream().map(Person::name).toList().equals(List.of("bo", "al", "cy")),
            "reversed() at the end flips the name tie-break too");
        people.sort(Comparator.comparingInt(Person::age).reversed().thenComparing(Person::name));
        check(people.stream().map(Person::name).toList().equals(List.of("al", "bo", "cy")),
            "reversed() before thenComparing flips age only");
        people.sort(Comparator.comparing(Person::age, Comparator.reverseOrder()).thenComparing(Person::name));
        check(people.stream().map(Person::name).toList().equals(List.of("al", "bo", "cy")),
            "per-key reverseOrder is equivalent and clearer");

        // Stability of object sorts (TimSort).
        List<Person> stable = new ArrayList<>(List.of(new Person("z", 1), new Person("y", 0), new Person("x", 1)));
        stable.sort(Comparator.comparingInt(Person::age));
        check(stable.stream().map(Person::name).toList().equals(List.of("y", "z", "x")), "List.sort is stable");

        // Collections.binarySearch / Arrays.binarySearch return -(insertionPoint) - 1 when absent.
        List<Integer> sorted = List.of(10, 20, 30);
        check(Collections.binarySearch(sorted, 20) == 1, "found index");
        check(Collections.binarySearch(sorted, 25) == -3, "absent: -(2) - 1");
        check(Collections.binarySearch(sorted, 5) == -1, "absent before start: -(0) - 1");
        check(Collections.binarySearch(sorted, 99) == -4, "absent after end: -(3) - 1");
        int r = Arrays.binarySearch(new int[] {10, 20, 30}, 25);
        check(-r - 1 == 2, "decode insertion point");

        // TreeMap navigation.
        TreeMap<Integer, String> tm = new TreeMap<>();
        for (int k : new int[] {10, 20, 30, 40}) tm.put(k, "v" + k);
        check(tm.floorKey(25) == 20 && tm.floorKey(20) == 20 && tm.floorKey(5) == null, "floorKey <=");
        check(tm.ceilingKey(25) == 30 && tm.ceilingKey(30) == 30 && tm.ceilingKey(45) == null, "ceilingKey >=");
        check(tm.lowerKey(20) == 10 && tm.higherKey(20) == 30, "lower < / higher >");
        check(tm.headMap(30).keySet().equals(Set.of(10, 20)), "headMap(to) is exclusive");
        check(tm.headMap(30, true).keySet().equals(Set.of(10, 20, 30)), "headMap(to, true) inclusive");
        check(tm.tailMap(20).keySet().equals(Set.of(20, 30, 40)), "tailMap(from) is inclusive");
        SortedMap<Integer, String> sub = tm.subMap(20, 40);
        check(sub.keySet().equals(Set.of(20, 30)), "subMap [from, to)");
        tm.put(25, "v25");
        check(sub.containsKey(25), "subMap is a live view");
        threw = false;
        try { sub.put(50, "x"); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "view rejects out-of-range keys");
        NavigableMap<Integer, String> desc = tm.descendingMap();
        check(desc.firstKey() == 40, "descendingMap");
        check(tm.pollFirstEntry().getKey() == 10 && tm.firstKey() == 20, "pollFirstEntry removes");
        check(tm.firstEntry().getKey() == 20 && tm.lastEntry().getKey() == 40, "first/lastEntry");

        // Comparator inconsistent with equals silently merges elements.
        TreeSet<String> byLength = new TreeSet<>(Comparator.comparingInt(String::length));
        byLength.addAll(List.of("ann", "bob", "carla"));
        check(byLength.size() == 2 && byLength.contains("zzz"), "TreeSet dedups by comparator: bob lost, zzz \"found\"");

        // PriorityQueue(Collection) builds by heapify; poll order still sorted.
        PriorityQueue<Integer> built = new PriorityQueue<>(Arrays.asList(9, 8, 7, 6, 5, 4, 3, 2, 1));
        check(built.peek() == 1, "heapified");
        System.out.println("Day05_ApiFacts: all " + checks + " checks passed");
    }
}
