import java.util.*;

public class Day06_Diameter {

    static final class TreeNode {
        int val;
        TreeNode left, right;

        TreeNode(int val) { this.val = val; }
    }

    // @@begin diameter
    /** Contract of walk(): for this subtree, its height (in nodes) and the best diameter (in edges) inside it. */
    record Stats(int height, int diameter) {}

    static int diameterOfBinaryTree(TreeNode root) {
        return walk(root).diameter();
    }

    private static Stats walk(TreeNode node) {
        if (node == null) return new Stats(0, 0);
        Stats left = walk(node.left);
        Stats right = walk(node.right);
        int throughNode = left.height() + right.height();   // longest path that bends at this node, in edges
        int best = Math.max(throughNode, Math.max(left.diameter(), right.diameter()));
        return new Stats(1 + Math.max(left.height(), right.height()), best);
    }
    // @@end diameter

    // @@begin diameteriter
    /** Depth-safe variant: explicit post-order, heights kept in a map keyed by node identity. */
    static int diameterIterative(TreeNode root) {
        if (root == null) return 0;
        Map<TreeNode, Integer> height = new IdentityHashMap<>();
        Deque<TreeNode> stack = new ArrayDeque<>();
        List<TreeNode> order = new ArrayList<>();           // pre-order; reversed it is a valid post-order
        stack.push(root);
        while (!stack.isEmpty()) {
            TreeNode node = stack.pop();
            order.add(node);
            if (node.left != null) stack.push(node.left);
            if (node.right != null) stack.push(node.right);
        }
        int best = 0;
        for (int i = order.size() - 1; i >= 0; i--) {       // children are always processed before parents
            TreeNode node = order.get(i);
            int lh = node.left == null ? 0 : height.get(node.left);
            int rh = node.right == null ? 0 : height.get(node.right);
            best = Math.max(best, lh + rh);
            height.put(node, 1 + Math.max(lh, rh));
        }
        return best;
    }
    // @@end diameteriter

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

    static int height(TreeNode n) {
        return n == null ? 0 : 1 + Math.max(height(n.left), height(n.right));
    }

    static int brute(TreeNode n) {
        if (n == null) return 0;
        return Math.max(height(n.left) + height(n.right), Math.max(brute(n.left), brute(n.right)));
    }

    public static void main(String[] args) {
        check(diameterOfBinaryTree(fromLevelOrder(1, 2, 3, 4, 5)) == 3, "LC ex1");
        check(diameterOfBinaryTree(fromLevelOrder(1, 2)) == 1, "LC ex2");
        check(diameterOfBinaryTree(fromLevelOrder(1)) == 0, "single");
        check(diameterOfBinaryTree(null) == 0, "empty");
        // Longest path does not pass through the root:
        //        1
        //       /
        //      2
        //     / \
        //    3   4
        //   /     \
        //  5       6
        TreeNode t = fromLevelOrder(1, 2, null, 3, 4, 5, null, null, 6);
        check(diameterOfBinaryTree(t) == 4, "not through root");
        check(diameterIterative(t) == 4, "iter not through root");

        Random rnd = new Random(543);
        for (int iter = 0; iter < 3000; iter++) {
            int n = rnd.nextInt(60);
            TreeNode r = null;
            List<TreeNode> all = new ArrayList<>();
            if (n > 0) { r = new TreeNode(0); all.add(r); }
            while (all.size() < n) {
                TreeNode p = all.get(rnd.nextInt(all.size()));
                TreeNode c = new TreeNode(all.size());
                if (rnd.nextBoolean()) { if (p.left == null) { p.left = c; all.add(c); } }
                else if (p.right == null) { p.right = c; all.add(c); }
            }
            int expected = brute(r);
            check(diameterOfBinaryTree(r) == expected, "random recursive");
            check(diameterIterative(r) == expected, "random iterative");
        }
        // Skewed 200k chain: iterative must not overflow.
        TreeNode chain = new TreeNode(0), cur = chain;
        for (int i = 1; i < 200_000; i++) { cur.left = new TreeNode(i); cur = cur.left; }
        check(diameterIterative(chain) == 199_999, "skewed iterative");
        System.out.println("Day06_Diameter: ALL TESTS PASSED");
    }
}
