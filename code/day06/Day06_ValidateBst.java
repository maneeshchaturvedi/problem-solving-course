import java.util.*;

public class Day06_ValidateBst {

    static final class TreeNode {
        int val;
        TreeNode left, right;

        TreeNode(int val) { this.val = val; }
    }

    // @@begin bounds
    /** Strict BST: every node in the left subtree < node < every node in the right subtree. */
    static boolean isValidBST(TreeNode root) {
        return isValid(root, null, null);
    }

    // Contract: true iff every value in this subtree lies strictly inside (low, high).
    // null bound = unbounded, so Integer.MIN_VALUE / MAX_VALUE node values need no special casing.
    private static boolean isValid(TreeNode node, Integer low, Integer high) {
        if (node == null) return true;
        if (low != null && node.val <= low) return false;
        if (high != null && node.val >= high) return false;
        return isValid(node.left, low, node.val) && isValid(node.right, node.val, high);
    }
    // @@end bounds

    // @@begin longbounds
    /** Same idea with primitive long sentinels: strictly wider than any int, so no ambiguity. */
    static boolean isValidBSTLong(TreeNode root) {
        return isValidLong(root, Long.MIN_VALUE, Long.MAX_VALUE);
    }

    private static boolean isValidLong(TreeNode node, long low, long high) {
        if (node == null) return true;
        if (node.val <= low || node.val >= high) return false;
        return isValidLong(node.left, low, node.val) && isValidLong(node.right, node.val, high);
    }
    // @@end longbounds

    // @@begin inorder
    /** In-order traversal of a BST is strictly increasing. Iterative, so safe on skewed trees. */
    static boolean isValidBSTInorder(TreeNode root) {
        Deque<TreeNode> stack = new ArrayDeque<>();
        TreeNode cur = root;
        Integer prev = null;                       // null = nothing seen yet
        while (cur != null || !stack.isEmpty()) {
            while (cur != null) {
                stack.push(cur);
                cur = cur.left;
            }
            cur = stack.pop();
            if (prev != null && cur.val <= prev) return false;
            prev = cur.val;
            cur = cur.right;
        }
        return true;
    }
    // @@end inorder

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

    static void values(TreeNode n, List<Integer> out) {
        if (n == null) return;
        out.add(n.val);
        values(n.left, out);
        values(n.right, out);
    }

    /** O(n^2) definition check. */
    static boolean brute(TreeNode n) {
        if (n == null) return true;
        List<Integer> l = new ArrayList<>(), r = new ArrayList<>();
        values(n.left, l);
        values(n.right, r);
        for (int v : l) if (v >= n.val) return false;
        for (int v : r) if (v <= n.val) return false;
        return brute(n.left) && brute(n.right);
    }

    static final int[] EXTREMES = {Integer.MIN_VALUE, Integer.MIN_VALUE + 1, -1, 0, 1, Integer.MAX_VALUE - 1, Integer.MAX_VALUE};

    static int randomVal(Random rnd) {
        return rnd.nextInt(4) == 0 ? EXTREMES[rnd.nextInt(EXTREMES.length)] : rnd.nextInt(21) - 10;
    }

    static TreeNode randomTree(Random rnd, int n) {
        if (n == 0) return null;
        List<TreeNode> nodes = new ArrayList<>();
        TreeNode root = new TreeNode(randomVal(rnd));
        nodes.add(root);
        while (nodes.size() < n) {
            TreeNode p = nodes.get(rnd.nextInt(nodes.size()));
            TreeNode c = new TreeNode(randomVal(rnd));
            if (rnd.nextBoolean()) { if (p.left == null) { p.left = c; nodes.add(c); } }
            else if (p.right == null) { p.right = c; nodes.add(c); }
        }
        return root;
    }

    static TreeNode insertBst(TreeNode root, int v) {
        if (root == null) return new TreeNode(v);
        TreeNode cur = root;
        while (true) {
            if (v < cur.val) { if (cur.left == null) { cur.left = new TreeNode(v); break; } cur = cur.left; }
            else { if (cur.right == null) { cur.right = new TreeNode(v); break; } cur = cur.right; }
        }
        return root;
    }

    static boolean all(TreeNode t, boolean expected) {
        return isValidBST(t) == expected && isValidBSTLong(t) == expected && isValidBSTInorder(t) == expected;
    }

    public static void main(String[] args) {
        check(all(fromLevelOrder(2, 1, 3), true), "LC ex1");
        check(all(fromLevelOrder(5, 1, 4, null, null, 3, 6), false), "LC ex2");
        // The classic trap: 6 is a valid right child of 4 locally but violates the root bound 5.
        check(all(fromLevelOrder(5, 4, 6, null, null, 3, 7), false), "grandparent bound");
        check(all(null, true), "empty");
        check(all(fromLevelOrder(Integer.MIN_VALUE), true), "single MIN");
        check(all(fromLevelOrder(Integer.MAX_VALUE), true), "single MAX");
        check(all(fromLevelOrder(Integer.MIN_VALUE, null, Integer.MAX_VALUE), true), "MIN->MAX");
        check(all(fromLevelOrder(Integer.MAX_VALUE, Integer.MIN_VALUE), true), "MAX<-MIN");
        check(all(fromLevelOrder(1, 1), false), "duplicate left");
        check(all(fromLevelOrder(1, null, 1), false), "duplicate right");
        check(all(fromLevelOrder(Integer.MIN_VALUE, Integer.MIN_VALUE), false), "dup MIN");

        Random rnd = new Random(98);
        int validSeen = 0;
        for (int i = 0; i < 20000; i++) {
            TreeNode t = randomTree(rnd, rnd.nextInt(8));
            boolean expected = brute(t);
            if (expected) validSeen++;
            check(all(t, expected), "random vs brute");
        }
        for (int i = 0; i < 2000; i++) {
            TreeNode t = null;
            Set<Integer> used = new HashSet<>();
            int n = rnd.nextInt(50);
            for (int k = 0; k < n; k++) {
                int v = randomVal(rnd);
                if (used.add(v)) t = insertBst(t, v);
            }
            check(all(t, true), "random real BST");
        }
        check(validSeen > 1000, "random generator produced enough valid trees: " + validSeen);
        System.out.println("Day06_ValidateBst: ALL TESTS PASSED");
    }
}
