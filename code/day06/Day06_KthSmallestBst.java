import java.util.*;

public class Day06_KthSmallestBst {

    static final class TreeNode {
        int val;
        TreeNode left, right;

        TreeNode(int val) { this.val = val; }
    }

    // @@begin solution
    /** 1-indexed k. Iterative in-order that stops after k pops: O(h + k) time, O(h) space. */
    static int kthSmallest(TreeNode root, int k) {
        Deque<TreeNode> stack = new ArrayDeque<>();
        TreeNode cur = root;
        while (cur != null || !stack.isEmpty()) {
            while (cur != null) {
                stack.push(cur);
                cur = cur.left;
            }
            cur = stack.pop();
            if (--k == 0) return cur.val;
            cur = cur.right;
        }
        throw new IllegalArgumentException("k exceeds the number of nodes");
    }
    // @@end solution

    // @@begin augmented
    /** Follow-up (frequent inserts + queries): nodes carry subtree sizes, query is O(h). */
    static final class SizedNode {
        final int val;
        SizedNode left, right;
        int size = 1;

        SizedNode(int val) { this.val = val; }
    }

    static SizedNode insert(SizedNode node, int val) {        // unbalanced BST insert for brevity
        if (node == null) return new SizedNode(val);
        if (val < node.val) node.left = insert(node.left, val);
        else node.right = insert(node.right, val);
        node.size++;
        return node;
    }

    static int kthSmallest(SizedNode node, int k) {
        while (node != null) {
            int leftSize = node.left == null ? 0 : node.left.size;
            if (k <= leftSize) {
                node = node.left;
            } else if (k == leftSize + 1) {
                return node.val;
            } else {
                k -= leftSize + 1;
                node = node.right;
            }
        }
        throw new IllegalArgumentException("k exceeds the number of nodes");
    }
    // @@end augmented

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static TreeNode insertPlain(TreeNode root, int v) {
        if (root == null) return new TreeNode(v);
        if (v < root.val) root.left = insertPlain(root.left, v);
        else root.right = insertPlain(root.right, v);
        return root;
    }

    public static void main(String[] args) {
        TreeNode t = null;
        for (int v : new int[] {3, 1, 4, 2}) t = insertPlain(t, v);
        check(kthSmallest(t, 1) == 1, "LC ex1");
        TreeNode t2 = null;
        for (int v : new int[] {5, 3, 6, 2, 4, 1}) t2 = insertPlain(t2, v);
        check(kthSmallest(t2, 3) == 3, "LC ex2");
        check(kthSmallest(t2, 6) == 6, "k = n");
        boolean threw = false;
        try {
            kthSmallest(t2, 7);
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        check(threw, "k > n throws");
        check(kthSmallest(t2, 1) == 1 && kthSmallest(t2, 2) == 2, "k = 1, 2 on ex2 tree");
        SizedNode s2 = null;
        for (int v : new int[] {5, 3, 6, 2, 4, 1}) s2 = insert(s2, v);
        check(kthSmallest(s2, 3) == 3 && kthSmallest(s2, 6) == 6, "augmented on ex2 tree");
        SizedNode s1 = null;
        for (int v : new int[] {3, 1, 4, 2}) s1 = insert(s1, v);
        check(kthSmallest(s1, 1) == 1, "augmented on ex1 tree");

        Random rnd = new Random(230);
        for (int iter = 0; iter < 2000; iter++) {
            int n = 1 + rnd.nextInt(60);
            TreeNode r = null;
            SizedNode s = null;
            List<Integer> vals = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                int v = rnd.nextInt(41) - 20;                  // duplicates allowed (go right)
                r = insertPlain(r, v);
                s = insert(s, v);
                vals.add(v);
            }
            Collections.sort(vals);
            for (int k = 1; k <= n; k++) {
                check(kthSmallest(r, k) == vals.get(k - 1), "random plain");
                check(kthSmallest(s, k) == vals.get(k - 1), "random augmented");
            }
        }
        System.out.println("Day06_KthSmallestBst: ALL TESTS PASSED");
    }
}
