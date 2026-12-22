import java.util.*;

public class Day06_SubtreeOfAnotherTree {

    static final class TreeNode {
        int val;
        TreeNode left, right;

        TreeNode(int val) { this.val = val; }
    }

    // @@begin solution
    /** O(m * n) worst case: try every node of root as the anchor of an identical copy of subRoot. */
    static boolean isSubtree(TreeNode root, TreeNode subRoot) {
        if (subRoot == null) return true;            // the empty tree is a subtree of anything
        if (root == null) return false;
        return sameTree(root, subRoot) || isSubtree(root.left, subRoot) || isSubtree(root.right, subRoot);
    }

    private static boolean sameTree(TreeNode a, TreeNode b) {
        if (a == null || b == null) return a == b;
        return a.val == b.val && sameTree(a.left, b.left) && sameTree(a.right, b.right);
    }
    // @@end solution

    // @@begin serialized
    /**
     * Alternative: serialize both with null markers and a leading delimiter per token, then substring
     * search. ",2,#,#" cannot falsely match inside ",12,#,#" because every token starts with ','.
     * String.contains is naive O(m*n) worst case; use KMP / Z-function for guaranteed O(m + n).
     */
    static boolean isSubtreeBySerialization(TreeNode root, TreeNode subRoot) {
        return serialize(root).contains(serialize(subRoot));
    }

    private static String serialize(TreeNode root) {
        StringBuilder sb = new StringBuilder();
        writePreorder(root, sb);
        return sb.toString();
    }

    private static void writePreorder(TreeNode node, StringBuilder sb) {
        if (node == null) {
            sb.append(",#");
            return;
        }
        sb.append(',').append(node.val);
        writePreorder(node.left, sb);
        writePreorder(node.right, sb);
    }
    // @@end serialized

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static TreeNode fromLevelOrder(Integer... vals) {
        if (vals.length == 0 || vals[0] == null) return null;
        TreeNode root = new TreeNode(vals[0]);
        Deque<TreeNode> q = new ArrayDeque<>();
        q.offer(root);
        int i = 1;
        while (!q.isEmpty() && i < vals.length) {
            TreeNode n = q.poll();
            if (i < vals.length && vals[i] != null) { n.left = new TreeNode(vals[i]); q.offer(n.left); }
            i++;
            if (i < vals.length && vals[i] != null) { n.right = new TreeNode(vals[i]); q.offer(n.right); }
            i++;
        }
        return root;
    }

    static TreeNode randomTree(Random rnd, int n) {
        if (n == 0) return null;
        List<TreeNode> all = new ArrayList<>();
        TreeNode r = new TreeNode(rnd.nextInt(3));
        all.add(r);
        while (all.size() < n) {
            TreeNode p = all.get(rnd.nextInt(all.size()));
            TreeNode c = new TreeNode(rnd.nextInt(3));
            if (rnd.nextBoolean()) { if (p.left == null) { p.left = c; all.add(c); } }
            else if (p.right == null) { p.right = c; all.add(c); }
        }
        return r;
    }

    public static void main(String[] args) {
        TreeNode root = fromLevelOrder(3, 4, 5, 1, 2);
        TreeNode sub = fromLevelOrder(4, 1, 2);
        check(isSubtree(root, sub) && isSubtreeBySerialization(root, sub), "LC ex1");
        TreeNode root2 = fromLevelOrder(3, 4, 5, 1, 2, null, null, null, null, 0);
        check(!isSubtree(root2, sub) && !isSubtreeBySerialization(root2, sub), "LC ex2: extra descendant");
        check(!isSubtree(fromLevelOrder(12), fromLevelOrder(2)), "12 vs 2");
        check(!isSubtreeBySerialization(fromLevelOrder(12), fromLevelOrder(2)), "12 vs 2 serialized");
        check(isSubtree(root, null) && isSubtreeBySerialization(root, null), "null sub");
        check(!isSubtree(null, sub) && !isSubtreeBySerialization(null, sub), "null root");
        check(serialize(root).equals(",3,4,1,#,#,2,#,#,5,#,#"), "serialized root: " + serialize(root));
        check(serialize(sub).equals(",4,1,#,#,2,#,#"), "serialized sub: " + serialize(sub));

        Random rnd = new Random(572);
        int positives = 0;
        for (int iter = 0; iter < 20000; iter++) {
            TreeNode a = randomTree(rnd, rnd.nextInt(12));
            TreeNode b = randomTree(rnd, rnd.nextInt(4));
            boolean x = isSubtree(a, b);
            if (x) positives++;
            check(x == isSubtreeBySerialization(a, b), "random");
        }
        check(positives > 1000, "enough positive cases: " + positives);
        System.out.println("Day06_SubtreeOfAnotherTree: ALL TESTS PASSED");
    }
}
