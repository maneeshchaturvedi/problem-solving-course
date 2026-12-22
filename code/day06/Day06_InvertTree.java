import java.util.*;

public class Day06_InvertTree {

    static final class TreeNode {
        int val;
        TreeNode left, right;

        TreeNode(int val) { this.val = val; }
    }

    // @@begin solution
    /** Contract: mirror the subtree in place and return its root. */
    static TreeNode invertTree(TreeNode root) {
        if (root == null) return null;
        TreeNode invertedLeft = invertTree(root.left);
        root.left = invertTree(root.right);
        root.right = invertedLeft;
        return root;
    }

    /** Depth-safe: every node just swaps its own children; visiting order does not matter. */
    static TreeNode invertTreeIterative(TreeNode root) {
        if (root == null) return null;
        Deque<TreeNode> queue = new ArrayDeque<>();
        queue.offer(root);
        while (!queue.isEmpty()) {
            TreeNode node = queue.poll();
            TreeNode tmp = node.left;
            node.left = node.right;
            node.right = tmp;
            if (node.left != null) queue.offer(node.left);
            if (node.right != null) queue.offer(node.right);
        }
        return root;
    }
    // @@end solution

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

    static List<Integer> levelOrderWithNulls(TreeNode root) {
        List<Integer> out = new ArrayList<>();
        Queue<TreeNode> q = new LinkedList<>();   // test-only: LinkedList permits null elements
        q.offer(root);
        while (!q.isEmpty()) {
            TreeNode n = q.poll();
            if (n == null) { out.add(null); continue; }
            out.add(n.val);
            q.offer(n.left);
            q.offer(n.right);
        }
        while (!out.isEmpty() && out.get(out.size() - 1) == null) out.remove(out.size() - 1);
        return out;
    }

    static void inorder(TreeNode n, List<Integer> out) {
        if (n == null) return;
        inorder(n.left, out);
        out.add(n.val);
        inorder(n.right, out);
    }

    static TreeNode copy(TreeNode n) {
        if (n == null) return null;
        TreeNode c = new TreeNode(n.val);
        c.left = copy(n.left);
        c.right = copy(n.right);
        return c;
    }

    public static void main(String[] args) {
        check(levelOrderWithNulls(invertTree(fromLevelOrder(4, 2, 7, 1, 3, 6, 9)))
                .equals(List.of(4, 7, 2, 9, 6, 3, 1)), "LC ex1");
        check(levelOrderWithNulls(invertTreeIterative(fromLevelOrder(2, 1, 3))).equals(List.of(2, 3, 1)), "LC ex2");
        check(invertTree(null) == null && invertTreeIterative(null) == null, "empty");
        check(levelOrderWithNulls(invertTree(fromLevelOrder(2, 1, 3))).equals(List.of(2, 3, 1)), "LC ex2 recursive");
        check(levelOrderWithNulls(invertTreeIterative(fromLevelOrder(4, 2, 7, 1, 3, 6, 9)))
                .equals(List.of(4, 7, 2, 9, 6, 3, 1)), "LC ex1 iterative");
        List<Integer> oneSided = new ArrayList<>();
        oneSided.add(1);
        oneSided.add(null);
        oneSided.add(2);
        check(levelOrderWithNulls(invertTree(fromLevelOrder(1, 2))).equals(oneSided), "[1,2] -> [1,null,2]");
        check(levelOrderWithNulls(invertTreeIterative(fromLevelOrder(1, 2))).equals(oneSided), "[1,2] iterative");

        Random rnd = new Random(226);
        for (int iter = 0; iter < 2000; iter++) {
            int n = rnd.nextInt(40);
            TreeNode r = null;
            List<TreeNode> all = new ArrayList<>();
            if (n > 0) { r = new TreeNode(rnd.nextInt(50)); all.add(r); }
            while (all.size() < n) {
                TreeNode p = all.get(rnd.nextInt(all.size()));
                TreeNode c = new TreeNode(rnd.nextInt(50));
                if (rnd.nextBoolean()) { if (p.left == null) { p.left = c; all.add(c); } }
                else if (p.right == null) { p.right = c; all.add(c); }
            }
            List<Integer> before = new ArrayList<>();
            inorder(r, before);
            TreeNode a = invertTree(copy(r));
            TreeNode b = invertTreeIterative(copy(r));
            List<Integer> afterA = new ArrayList<>(), afterB = new ArrayList<>();
            inorder(a, afterA);
            inorder(b, afterB);
            Collections.reverse(before);
            check(afterA.equals(before) && afterB.equals(before), "inorder reversed");
            check(levelOrderWithNulls(a).equals(levelOrderWithNulls(b)), "rec vs iter");
            check(levelOrderWithNulls(invertTree(a)).equals(levelOrderWithNulls(r)), "involution");
        }
        System.out.println("Day06_InvertTree: ALL TESTS PASSED");
    }
}
