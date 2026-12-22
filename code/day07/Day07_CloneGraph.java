import java.util.*;

public class Day07_CloneGraph {

    // @@begin node
    static final class Node {
        int val;
        List<Node> neighbors;

        Node(int val) {
            this.val = val;
            this.neighbors = new ArrayList<>();
        }
    }
    // @@end node

    // @@begin bfs
    /** LC 133. The map is both "visited" and "original -> copy". O(V + E) time and space. */
    static Node cloneGraph(Node node) {
        if (node == null) return null;
        Map<Node, Node> copies = new HashMap<>();   // identity semantics: Node doesn't override equals
        copies.put(node, new Node(node.val));
        Deque<Node> queue = new ArrayDeque<>();
        queue.offer(node);
        while (!queue.isEmpty()) {
            Node original = queue.poll();
            Node copy = copies.get(original);
            for (Node nbr : original.neighbors) {
                Node nbrCopy = copies.get(nbr);
                if (nbrCopy == null) {                   // first sighting: create before wiring
                    nbrCopy = new Node(nbr.val);
                    copies.put(nbr, nbrCopy);
                    queue.offer(nbr);
                }
                copy.neighbors.add(nbrCopy);             // preserves neighbour order and multiplicity
            }
        }
        return copies.get(node);
    }
    // @@end bfs

    // @@begin dfs
    /** Recursive DFS: register the copy BEFORE recursing, or a cycle recurses forever. */
    static Node cloneGraphDfs(Node node) {
        return clone(node, new HashMap<>());
    }

    private static Node clone(Node node, Map<Node, Node> copies) {
        if (node == null) return null;
        Node existing = copies.get(node);
        if (existing != null) return existing;
        Node copy = new Node(node.val);
        copies.put(node, copy);
        for (Node nbr : node.neighbors) copy.neighbors.add(clone(nbr, copies));
        return copy;
    }
    // @@end dfs

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static Node build(int[][] adjList) {
        if (adjList.length == 0) return null;
        Node[] nodes = new Node[adjList.length + 1];
        for (int i = 1; i <= adjList.length; i++) nodes[i] = new Node(i);
        for (int i = 1; i <= adjList.length; i++) for (int v : adjList[i - 1]) nodes[i].neighbors.add(nodes[v]);
        return nodes[1];
    }

    /** Verifies clone is isomorphic via the val labels, and shares no node with the original. */
    static boolean isDeepCopy(Node a, Node b) {
        if (a == null || b == null) return a == b;
        Map<Node, Node> pairing = new IdentityHashMap<>();
        Set<Node> originals = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<Node[]> q = new ArrayDeque<>();
        q.offer(new Node[] {a, b});
        pairing.put(a, b);
        List<Node[]> pairs = new ArrayList<>();
        while (!q.isEmpty()) {
            Node[] p = q.poll();
            pairs.add(p);
            originals.add(p[0]);
            if (p[0].val != p[1].val || p[0].neighbors.size() != p[1].neighbors.size()) return false;
            for (int i = 0; i < p[0].neighbors.size(); i++) {
                Node x = p[0].neighbors.get(i), y = p[1].neighbors.get(i);
                Node mapped = pairing.get(x);
                if (mapped == null) {
                    pairing.put(x, y);
                    q.offer(new Node[] {x, y});
                } else if (mapped != y) {
                    return false;                         // structure differs (or copy merges nodes)
                }
            }
        }
        for (Node[] p : pairs) if (originals.contains(p[1])) return false;   // no aliasing
        return new HashSet<>(pairing.values()).size() == pairing.size();  // injective
    }

    public static void main(String[] args) {
        Node g = build(new int[][] {{2, 4}, {1, 3}, {2, 4}, {1, 3}});
        check(isDeepCopy(g, cloneGraph(g)) && isDeepCopy(g, cloneGraphDfs(g)), "LC ex1");
        Node single = build(new int[][] {{}});
        check(isDeepCopy(single, cloneGraph(single)) && cloneGraph(single) != single, "LC ex2");
        check(cloneGraph(null) == null && cloneGraphDfs(null) == null, "LC ex3");
        Node self = new Node(1);
        self.neighbors.add(self);
        Node selfCopy = cloneGraph(self);
        check(selfCopy.neighbors.get(0) == selfCopy && selfCopy != self, "self loop");
        Node selfCopyDfs = cloneGraphDfs(self);
        check(selfCopyDfs.neighbors.get(0) == selfCopyDfs && selfCopyDfs != self, "self loop dfs");
        Node c1 = cloneGraph(g);
        check(c1 != g && c1.val == 1 && c1.neighbors.size() == 2
                && c1.neighbors.get(0).val == 2 && c1.neighbors.get(1).val == 4, "ex1: copy of 1 -> [2, 4]");
        Node c2 = c1.neighbors.get(0);
        check(c2.neighbors.get(0) == c1 && c2.neighbors.get(1).val == 3, "ex1: copy of 2 -> [copy of 1, 3]");
        Node c3 = c2.neighbors.get(1), c4 = c1.neighbors.get(1);
        check(c3.neighbors.get(0) == c2 && c3.neighbors.get(1) == c4
                && c4.neighbors.get(0) == c1 && c4.neighbors.get(1) == c3, "ex1: 4-cycle wired among copies only");

        Random rnd = new Random(133);
        for (int iter = 0; iter < 3000; iter++) {
            int n = 1 + rnd.nextInt(10);
            Node[] nodes = new Node[n];
            for (int i = 0; i < n; i++) nodes[i] = new Node(rnd.nextInt(3));   // duplicate vals on purpose
            int m = rnd.nextInt(3 * n);
            for (int i = 0; i < m; i++) nodes[rnd.nextInt(n)].neighbors.add(nodes[rnd.nextInt(n)]);  // directed
            Node start = nodes[rnd.nextInt(n)];
            check(isDeepCopy(start, cloneGraph(start)), "random bfs");
            check(isDeepCopy(start, cloneGraphDfs(start)), "random dfs");
        }
        System.out.println("Day07_CloneGraph: ALL TESTS PASSED");
    }
}
