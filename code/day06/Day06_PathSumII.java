import java.util.*;

public class Day06_PathSumII {

    static final class TreeNode {
        int val;
        TreeNode left, right;

        TreeNode(int val) { this.val = val; }
    }

    // @@begin solution
    /** All root-to-leaf paths whose values sum to target. Values may be negative, so no pruning. */
    static List<List<Integer>> pathSum(TreeNode root, int targetSum) {
        List<List<Integer>> result = new ArrayList<>();
        dfs(root, targetSum, new ArrayList<>(), result);
        return result;
    }

    // long remaining: a deep path of large values cannot overflow silently.
    private static void dfs(TreeNode node, long remaining, List<Integer> path, List<List<Integer>> result) {
        if (node == null) return;
        path.add(node.val);
        remaining -= node.val;
        if (node.left == null && node.right == null) {
            if (remaining == 0) result.add(new ArrayList<>(path));   // copy: path keeps mutating
        } else {
            dfs(node.left, remaining, path, result);
            dfs(node.right, remaining, path, result);
        }
        path.remove(path.size() - 1);                                // backtrack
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

    /** Brute: enumerate every leaf, rebuild its path via parent pointers, then filter. */
    static List<List<Integer>> brute(TreeNode root, int target) {
        List<List<Integer>> out = new ArrayList<>();
        if (root == null) return out;
        Map<TreeNode, TreeNode> parent = new IdentityHashMap<>();
        List<TreeNode> order = new ArrayList<>();
        Deque<TreeNode> stack = new ArrayDeque<>();
        stack.push(root);
        while (!stack.isEmpty()) {
            TreeNode n = stack.pop();
            order.add(n);
            if (n.right != null) { parent.put(n.right, n); stack.push(n.right); }
            if (n.left != null) { parent.put(n.left, n); stack.push(n.left); }
        }
        for (TreeNode n : order) {
            if (n.left != null || n.right != null) continue;
            List<Integer> path = new ArrayList<>();
            long sum = 0;
            for (TreeNode c = n; c != null; c = parent.get(c)) { path.add(c.val); sum += c.val; }
            Collections.reverse(path);
            if (sum == target) out.add(path);
        }
        return out;
    }

    public static void main(String[] args) {
        TreeNode t = fromLevelOrder(5, 4, 8, 11, null, 13, 4, 7, 2, null, null, 5, 1);
        check(pathSum(t, 22).equals(List.of(List.of(5, 4, 11, 2), List.of(5, 8, 4, 5))), "LC ex1");
        check(pathSum(fromLevelOrder(1, 2, 3), 5).isEmpty(), "LC ex2");
        check(pathSum(fromLevelOrder(1, 2), 0).isEmpty(), "LC ex3");
        check(pathSum(null, 0).isEmpty(), "empty tree has no paths (not even for target 0)");
        check(pathSum(fromLevelOrder(-2, null, -3), -5).equals(List.of(List.of(-2, -3))), "negatives");
        check(pathSum(fromLevelOrder(1, 2), 1).isEmpty(), "root is not a leaf");
        TreeNode big = fromLevelOrder(Integer.MAX_VALUE, Integer.MAX_VALUE);
        check(pathSum(big, -2).isEmpty(), "no int overflow false positive");

        Random rnd = new Random(113);
        for (int iter = 0; iter < 5000; iter++) {
            int n = rnd.nextInt(20);
            TreeNode r = null;
            List<TreeNode> all = new ArrayList<>();
            if (n > 0) { r = new TreeNode(rnd.nextInt(7) - 3); all.add(r); }
            while (all.size() < n) {
                TreeNode p = all.get(rnd.nextInt(all.size()));
                TreeNode c = new TreeNode(rnd.nextInt(7) - 3);
                if (rnd.nextBoolean()) { if (p.left == null) { p.left = c; all.add(c); } }
                else if (p.right == null) { p.right = c; all.add(c); }
            }
            int target = rnd.nextInt(9) - 4;
            check(pathSum(r, target).equals(brute(r, target)), "random");
        }
        System.out.println("Day06_PathSumII: ALL TESTS PASSED");
    }
}
