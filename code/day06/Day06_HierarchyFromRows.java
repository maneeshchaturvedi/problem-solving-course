import java.util.*;

public class Day06_HierarchyFromRows {

    // @@begin model
    /** One flat row as it comes out of a table: a node id, an optional parent id, and a title. */
    record Row(int id, Integer parentId, String title) {}

    record Hierarchy(
            Map<Integer, Row> byId,
            Map<Integer, List<Integer>> children,   // parent id -> child ids, sorted
            List<Integer> roots,                    // parentId == null
            List<Integer> orphans,                  // parentId refers to a row that does not exist
            List<Integer> unreachable) {}           // on a parent cycle, or hanging below one
    // @@end model

    // @@begin build
    static Hierarchy build(List<Row> rows) {
        Map<Integer, Row> byId = new HashMap<>();
        for (Row row : rows) {
            if (byId.putIfAbsent(row.id(), row) != null) {
                throw new IllegalArgumentException("Duplicate id " + row.id());
            }
        }

        Map<Integer, List<Integer>> children = new HashMap<>();
        List<Integer> roots = new ArrayList<>();
        List<Integer> orphans = new ArrayList<>();
        for (Row row : rows) {
            Integer parent = row.parentId();
            if (parent == null) {
                roots.add(row.id());
            } else if (!byId.containsKey(parent)) {
                orphans.add(row.id());           // policy: surface as top-level, flagged
            } else {
                children.computeIfAbsent(parent, k -> new ArrayList<>()).add(row.id());
            }
        }
        // Deterministic output. A real system would sort by a "position" column instead of id.
        roots.sort(null);
        orphans.sort(null);
        children.values().forEach(list -> list.sort(null));

        // Every row has exactly one parent, so anything NOT reachable from a root or an orphan
        // must be on a parent cycle (e.g. 7 -> 8 -> 7) or inside a subtree hanging off one.
        Set<Integer> reached = new HashSet<>();
        Deque<Integer> stack = new ArrayDeque<>(roots);
        stack.addAll(orphans);
        while (!stack.isEmpty()) {
            int id = stack.pop();
            reached.add(id);
            for (int child : children.getOrDefault(id, List.of())) stack.push(child);
        }
        List<Integer> unreachable = new ArrayList<>();
        for (Row row : rows) {
            if (!reached.contains(row.id())) unreachable.add(row.id());
        }
        unreachable.sort(null);
        return new Hierarchy(byId, children, roots, orphans, unreachable);
    }
    // @@end build

    // @@begin render
    private record Frame(int id, int depth) {}

    /** Indented outline, pre-order, iterative so a 100k-deep chain cannot overflow the stack. */
    static String render(Hierarchy h) {
        List<Integer> tops = new ArrayList<>(h.roots());
        tops.addAll(h.orphans());
        Deque<Frame> stack = new ArrayDeque<>();
        for (int i = tops.size() - 1; i >= 0; i--) stack.push(new Frame(tops.get(i), 0));

        StringBuilder sb = new StringBuilder();
        while (!stack.isEmpty()) {
            Frame frame = stack.pop();
            Row row = h.byId().get(frame.id());
            sb.append("  ".repeat(frame.depth())).append(row.title());
            if (frame.depth() == 0 && row.parentId() != null) {
                sb.append(" [orphan: parent ").append(row.parentId()).append(" missing]");
            }
            sb.append('\n');
            List<Integer> kids = h.children().getOrDefault(frame.id(), List.of());
            for (int i = kids.size() - 1; i >= 0; i--) {     // reverse push => natural order on pop
                stack.push(new Frame(kids.get(i), frame.depth() + 1));
            }
        }
        if (!h.unreachable().isEmpty()) {
            sb.append("[unreachable, parent cycle: ").append(h.unreachable()).append("]\n");
        }
        return sb.toString();
    }
    // @@end render

    // @@begin sizes
    /** Subtree size (the node itself + all descendants) for every renderable node. O(n). */
    static Map<Integer, Integer> subtreeSizes(Hierarchy h) {
        List<Integer> preorder = new ArrayList<>();
        Deque<Integer> stack = new ArrayDeque<>(h.roots());
        stack.addAll(h.orphans());
        while (!stack.isEmpty()) {
            int id = stack.pop();
            preorder.add(id);
            for (int child : h.children().getOrDefault(id, List.of())) stack.push(child);
        }
        // A parent precedes all its descendants in pre-order, so walking it backwards
        // visits children before parents: a post-order without recursion.
        Map<Integer, Integer> size = new HashMap<>();
        for (int i = preorder.size() - 1; i >= 0; i--) {
            int id = preorder.get(i);
            int total = 1;
            for (int child : h.children().getOrDefault(id, List.of())) total += size.get(child);
            size.put(id, total);
        }
        return size;
    }
    // @@end sizes

    // @@begin cycles
    /**
     * Rows that lie ON a parent cycle (not merely below one). Following parent pointers from any row
     * either stops (null / missing parent) or enters exactly one cycle, so one walk per row, never
     * re-walking finished rows, is O(n) total.
     */
    static Set<Integer> cycleMembers(Map<Integer, Row> byId) {
        Set<Integer> onCycle = new HashSet<>();
        Set<Integer> done = new HashSet<>();
        for (int start : byId.keySet()) {
            Map<Integer, Integer> positionInWalk = new HashMap<>();
            List<Integer> walk = new ArrayList<>();
            Integer cur = start;
            while (cur != null && byId.containsKey(cur) && !done.contains(cur) && !positionInWalk.containsKey(cur)) {
                positionInWalk.put(cur, walk.size());
                walk.add(cur);
                cur = byId.get(cur).parentId();
            }
            if (cur != null && positionInWalk.containsKey(cur)) {   // walked into our own path: new cycle
                onCycle.addAll(walk.subList(positionInWalk.get(cur), walk.size()));
            }
            done.addAll(walk);
        }
        return onCycle;
    }
    // @@end cycles

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    /** Brute: walk ancestors up to n steps. Returns the ancestor chain (including self) or null if cyclic. */
    static List<Integer> chain(Map<Integer, Row> byId, int id) {
        List<Integer> out = new ArrayList<>();
        Integer cur = id;
        for (int steps = 0; steps <= byId.size(); steps++) {
            if (cur == null || !byId.containsKey(cur)) return out;
            out.add(cur);
            cur = byId.get(cur).parentId();
        }
        return null;
    }

    static boolean bruteOnCycle(Map<Integer, Row> byId, int id) {
        Integer cur = byId.get(id).parentId();
        for (int steps = 0; steps <= byId.size(); steps++) {
            if (cur == null || !byId.containsKey(cur)) return false;
            if (cur == id) return true;
            cur = byId.get(cur).parentId();
        }
        return false;
    }

    public static void main(String[] args) {
        List<Row> rows = List.of(
                new Row(1, null, "Getting started"),
                new Row(2, 1, "Installation"),
                new Row(3, 1, "Configuration"),
                new Row(4, 3, "Advanced options"),
                new Row(5, null, "Reference"),
                new Row(6, 99, "Legacy notes"),       // orphan: 99 was deleted
                new Row(7, 8, "Loop A"),                    // 7 <-> 8 cycle
                new Row(8, 7, "Loop B"),
                new Row(9, 8, "Stuck below the loop"),
                new Row(10, 10, "Self parent"));
        Hierarchy h = build(rows);
        String expected = """
                Getting started
                  Installation
                  Configuration
                    Advanced options
                Reference
                Legacy notes [orphan: parent 99 missing]
                [unreachable, parent cycle: [7, 8, 9, 10]]
                """;
        check(render(h).equals(expected), "render:\n" + render(h));
        check(h.roots().equals(List.of(1, 5)), "roots");
        check(h.orphans().equals(List.of(6)), "orphans");
        check(h.unreachable().equals(List.of(7, 8, 9, 10)), "unreachable");
        Map<Integer, Integer> sizes = subtreeSizes(h);
        check(sizes.equals(Map.of(1, 4, 2, 1, 3, 2, 4, 1, 5, 1, 6, 1)), "sizes " + sizes);
        check(cycleMembers(h.byId()).equals(Set.of(7, 8, 10)), "cycle members (9 is only below a cycle)");

        check(render(build(List.of())).isEmpty(), "empty input");
        boolean threw = false;
        try {
            build(List.of(new Row(1, null, "a"), new Row(1, null, "b")));
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        check(threw, "duplicate id rejected");
        Hierarchy selfOnly = build(List.of(new Row(10, 10, "Self parent")));
        check(render(selfOnly).equals("[unreachable, parent cycle: [10]]\n"), "self-parent only: " + render(selfOnly));
        check(cycleMembers(selfOnly.byId()).equals(Set.of(10)), "self-parent is on a cycle");
        check(subtreeSizes(selfOnly).isEmpty(), "self-parent has no renderable sizes");
        Hierarchy chainH = build(List.of(new Row(3, 2, "C"), new Row(1, null, "A"), new Row(2, 1, "B")));
        check(render(chainH).equals("A\n  B\n    C\n"), "chain render: " + render(chainH));
        check(subtreeSizes(chainH).equals(Map.of(1, 3, 2, 2, 3, 1)), "chain sizes");
        check(cycleMembers(chainH.byId()).isEmpty(), "chain has no cycle");

        // Deep chain: 100k nested levels.
        List<Row> deep = new ArrayList<>();
        deep.add(new Row(0, null, "c0"));
        for (int i = 1; i < 100_000; i++) deep.add(new Row(i, i - 1, "c" + i));
        Hierarchy dh = build(deep);
        check(subtreeSizes(dh).get(0) == 100_000, "deep sizes");
        // Rendering is inherently Theta(n * depth) characters of indentation, so render a 3k-deep chain.
        check(render(build(deep.subList(0, 3000))).lines().count() == 3000, "deep render");

        Random rnd = new Random(1268);
        for (int iter = 0; iter < 3000; iter++) {
            int n = rnd.nextInt(25);
            List<Integer> ids = new ArrayList<>();
            for (int i = 0; i < n * 2; i++) ids.add(i);
            Collections.shuffle(ids, rnd);
            ids = ids.subList(0, n);
            List<Row> rs = new ArrayList<>();
            for (int id : ids) {
                int kind = rnd.nextInt(10);
                Integer parent;
                if (kind < 2 || n == 0) parent = null;
                else if (kind == 2) parent = 1000 + rnd.nextInt(3);        // missing
                else parent = ids.get(rnd.nextInt(n));                      // may be self / create cycles
                rs.add(new Row(id, parent, "t" + id));
            }
            Hierarchy hh = build(rs);
            Map<Integer, Integer> sz = subtreeSizes(hh);
            Set<Integer> cyc = cycleMembers(hh.byId());
            List<Integer> expectedUnreachable = new ArrayList<>();
            Map<Integer, Integer> expectedSize = new HashMap<>();
            for (int id : ids) {
                List<Integer> ch = chain(hh.byId(), id);
                if (ch == null) { expectedUnreachable.add(id); continue; }
                for (int anc : ch) expectedSize.merge(anc, 1, Integer::sum);
            }
            expectedUnreachable.sort(null);
            check(hh.unreachable().equals(expectedUnreachable), "random unreachable");
            check(sz.equals(expectedSize), "random sizes");
            for (int id : ids) check(cyc.contains(id) == bruteOnCycle(hh.byId(), id), "random cycle member");
            int lines = render(hh).split("\n", -1).length - 1;
            int expectedLines = expectedSize.size() + (expectedUnreachable.isEmpty() ? 0 : 1);
            check(lines == expectedLines, "random render line count");
        }
        System.out.println("Day06_HierarchyFromRows: ALL TESTS PASSED");
    }
}
