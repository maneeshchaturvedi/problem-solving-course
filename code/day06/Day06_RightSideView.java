import java.util.*;

public class Day06_RightSideView {

    static final class TreeNode {
        int val;
        TreeNode left, right;

        TreeNode(int val) { this.val = val; }
    }

    // @@begin solution
    /** BFS: the last node dequeued on each level is the one visible from the right. */
    static List<Integer> rightSideView(TreeNode root) {
        List<Integer> view = new ArrayList<>();
        if (root == null) return view;
        Deque<TreeNode> queue = new ArrayDeque<>();
        queue.offer(root);
        while (!queue.isEmpty()) {
            int size = queue.size();
            for (int i = 0; i < size; i++) {
                TreeNode node = queue.poll();
                if (i == size - 1) view.add(node.val);
                if (node.left != null) queue.offer(node.left);
                if (node.right != null) queue.offer(node.right);
            }
        }
        return view;
    }

    /** DFS right-first: the first node reached at each new depth is the visible one. */
    static List<Integer> rightSideViewDfs(TreeNode root) {
        List<Integer> view = new ArrayList<>();
        visit(root, 0, view);
        return view;
    }

    private static void visit(TreeNode node, int depth, List<Integer> view) {
        if (node == null) return;
        if (depth == view.size()) view.add(node.val);
        visit(node.right, depth + 1, view);
        visit(node.left, depth + 1, view);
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

    public static void main(String[] args) {
        check(rightSideView(fromLevelOrder(1, 2, 3, null, 5, null, 4)).equals(List.of(1, 3, 4)), "LC ex1");
        check(rightSideView(fromLevelOrder(1, 2, 3, 4, null, null, null, 5)).equals(List.of(1, 3, 4, 5)),
                "left subtree visible when deeper");
        check(rightSideView(fromLevelOrder(1, null, 3)).equals(List.of(1, 3)), "LC ex2");
        check(rightSideView(null).isEmpty() && rightSideViewDfs(null).isEmpty(), "empty");
        check(rightSideViewDfs(fromLevelOrder(1, 2, 3, null, 5, null, 4)).equals(List.of(1, 3, 4)), "LC ex1 dfs");
        check(rightSideViewDfs(fromLevelOrder(1, 2, 3, 4, null, null, null, 5)).equals(List.of(1, 3, 4, 5)),
                "deeper left dfs");
        check(rightSideViewDfs(fromLevelOrder(1, null, 3)).equals(List.of(1, 3)), "LC ex2 dfs");

        Random rnd = new Random(199);
        for (int iter = 0; iter < 3000; iter++) {
            int n = rnd.nextInt(40);
            TreeNode r = null;
            List<TreeNode> all = new ArrayList<>();
            if (n > 0) { r = new TreeNode(0); all.add(r); }
            while (all.size() < n) {
                TreeNode p = all.get(rnd.nextInt(all.size()));
                TreeNode c = new TreeNode(all.size());
                if (rnd.nextBoolean()) { if (p.left == null) { p.left = c; all.add(c); } }
                else if (p.right == null) { p.right = c; all.add(c); }
            }
            check(rightSideView(r).equals(rightSideViewDfs(r)), "bfs vs dfs");
        }
        System.out.println("Day06_RightSideView: ALL TESTS PASSED");
    }
}
