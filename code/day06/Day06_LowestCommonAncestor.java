import java.util.*;

public class Day06_LowestCommonAncestor {

    static final class TreeNode {
        int val;
        TreeNode left, right;

        TreeNode(int val) { this.val = val; }
    }

    // @@begin lca
    /**
     * Contract for a subtree rooted at `root`:
     *   - both p and q inside  -> their LCA
     *   - exactly one inside   -> that node (p or q)
     *   - neither inside       -> null
     * Assumes p and q are distinct nodes that both exist in the tree (LC 236 guarantee).
     */
    static TreeNode lowestCommonAncestor(TreeNode root, TreeNode p, TreeNode q) {
        if (root == null || root == p || root == q) return root;
        TreeNode left = lowestCommonAncestor(root.left, p, q);
        TreeNode right = lowestCommonAncestor(root.right, p, q);
        if (left != null && right != null) return root;   // p and q split here
        return left != null ? left : right;               // pass up whatever was found
    }
    // @@end lca

    // @@begin lcasafe
    /** Follow-up: p or q may be absent. Return null unless BOTH are found. Full traversal, no early exit. */
    record Search(TreeNode lca, int found) {}

    static TreeNode lcaIfBothPresent(TreeNode root, TreeNode p, TreeNode q) {
        Search s = search(root, p, q);
        return s.found() == 2 ? s.lca() : null;
    }

    private static Search search(TreeNode node, TreeNode p, TreeNode q) {
        if (node == null) return new Search(null, 0);
        Search left = search(node.left, p, q);
        if (left.found() == 2) return left;                 // answer already inside left subtree
        Search right = search(node.right, p, q);
        if (right.found() == 2) return right;
        int self = (node == p ? 1 : 0) + (node == q ? 1 : 0);
        int total = left.found() + right.found() + self;
        return new Search(total == 2 ? node : null, total);
    }
    // @@end lcasafe

    // @@begin parents
    /**
     * Parent-pointer data: a child -> parent map instead of linked nodes.
     * Walk a's ancestor chain into a set, then walk b's chain until it hits the set.
     * O(h) time and space. Assumes the parent chains are acyclic.
     */
    static Integer lcaFromParents(Map<Integer, Integer> parentOf, int a, int b) {
        Set<Integer> ancestorsOfA = new HashSet<>();
        for (Integer cur = a; cur != null; cur = parentOf.get(cur)) ancestorsOfA.add(cur);
        for (Integer cur = b; cur != null; cur = parentOf.get(cur)) {
            if (ancestorsOfA.contains(cur)) return cur;
        }
        return null;                                        // different trees (no shared ancestor)
    }
    // @@end parents

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static List<TreeNode> nodes = new ArrayList<>();

    static TreeNode fromLevelOrder(Integer... vals) {
        nodes = new ArrayList<>();
        if (vals.length == 0 || vals[0] == null) return null;
        TreeNode root = new TreeNode(vals[0]);
        nodes.add(root);
        Deque<TreeNode> q = new ArrayDeque<>();
        q.offer(root);
        int i = 1;
        while (!q.isEmpty() && i < vals.length) {
            TreeNode n = q.poll();
            if (i < vals.length && vals[i] != null) { n.left = new TreeNode(vals[i]); q.offer(n.left); nodes.add(n.left); }
            i++;
            if (i < vals.length && vals[i] != null) { n.right = new TreeNode(vals[i]); q.offer(n.right); nodes.add(n.right); }
            i++;
        }
        return root;
    }

    static TreeNode byVal(int v) {
        for (TreeNode n : nodes) if (n.val == v) return n;
        throw new IllegalArgumentException("no " + v);
    }

    static boolean pathTo(TreeNode root, TreeNode target, Deque<TreeNode> path) {
        if (root == null) return false;
        path.addLast(root);
        if (root == target || pathTo(root.left, target, path) || pathTo(root.right, target, path)) return true;
        path.removeLast();
        return false;
    }

    static TreeNode bruteLca(TreeNode root, TreeNode p, TreeNode q) {
        Deque<TreeNode> a = new ArrayDeque<>(), b = new ArrayDeque<>();
        if (!pathTo(root, p, a) || !pathTo(root, q, b)) return null;
        Iterator<TreeNode> ia = a.iterator(), ib = b.iterator();
        TreeNode last = null;
        while (ia.hasNext() && ib.hasNext()) {
            TreeNode x = ia.next(), y = ib.next();
            if (x != y) break;
            last = x;
        }
        return last;
    }

    public static void main(String[] args) {
        TreeNode root = fromLevelOrder(3, 5, 1, 6, 2, 0, 8, null, null, 7, 4);
        check(lowestCommonAncestor(root, byVal(5), byVal(1)) == root, "LC ex1");
        check(lowestCommonAncestor(root, byVal(5), byVal(4)) == byVal(5), "LC ex2: node is its own ancestor");
        check(lowestCommonAncestor(root, byVal(7), byVal(4)) == byVal(2), "siblings");
        check(lowestCommonAncestor(root, byVal(6), byVal(8)) == root, "far apart");
        TreeNode two = fromLevelOrder(1, 2);
        check(lowestCommonAncestor(two, byVal(1), byVal(2)) == two, "LC ex3");

        TreeNode outsider = new TreeNode(99);
        root = fromLevelOrder(3, 5, 1, 6, 2, 0, 8, null, null, 7, 4);
        check(lcaIfBothPresent(root, byVal(5), outsider) == null, "absent q -> null");
        check(lcaIfBothPresent(root, byVal(7), byVal(4)) == byVal(2), "safe variant present");
        check(lcaIfBothPresent(root, byVal(5), byVal(4)) == byVal(5), "safe variant ancestor");
        check(lcaIfBothPresent(null, outsider, outsider) == null, "empty tree");

        Map<Integer, Integer> parentOf = new HashMap<>();
        // 1 is the root; 2,3 -> 1; 4,5 -> 2; 6 -> 3; 7 -> 6
        parentOf.put(2, 1); parentOf.put(3, 1); parentOf.put(4, 2);
        parentOf.put(5, 2); parentOf.put(6, 3); parentOf.put(7, 6);
        check(lcaFromParents(parentOf, 4, 5) == 2, "parents siblings");
        check(lcaFromParents(parentOf, 4, 7) == 1, "parents root");
        check(lcaFromParents(parentOf, 6, 7) == 6, "parents ancestor");
        check(lcaFromParents(parentOf, 7, 7) == 7, "parents same");
        check(lcaFromParents(parentOf, 4, 42) == null, "parents different tree");

        Random rnd = new Random(236);
        for (int iter = 0; iter < 3000; iter++) {
            int n = 1 + rnd.nextInt(40);
            List<TreeNode> all = new ArrayList<>();
            Map<Integer, Integer> parentVal = new HashMap<>();
            TreeNode r = new TreeNode(0);
            all.add(r);
            while (all.size() < n) {
                TreeNode p = all.get(rnd.nextInt(all.size()));
                TreeNode c = new TreeNode(all.size());
                if (rnd.nextBoolean()) { if (p.left == null) { p.left = c; all.add(c); parentVal.put(c.val, p.val); } }
                else if (p.right == null) { p.right = c; all.add(c); parentVal.put(c.val, p.val); }
            }
            TreeNode a = all.get(rnd.nextInt(n)), b = all.get(rnd.nextInt(n));
            TreeNode expected = bruteLca(r, a, b);
            check(lcaIfBothPresent(r, a, b) == expected, "random safe");
            if (a != b) check(lowestCommonAncestor(r, a, b) == expected, "random lca");
            check(lcaFromParents(parentVal, a.val, b.val) == expected.val, "random parent-map");
            check(lcaIfBothPresent(r, a, outsider) == null, "random absent");
        }
        System.out.println("Day06_LowestCommonAncestor: ALL TESTS PASSED");
    }
}
