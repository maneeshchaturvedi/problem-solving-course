import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

public class Day06_Traversals {

    // @@begin node
    static final class TreeNode {
        int val;
        TreeNode left, right;

        TreeNode(int val) { this.val = val; }

        TreeNode(int val, TreeNode left, TreeNode right) {
            this.val = val;
            this.left = left;
            this.right = right;
        }
    }
    // @@end node

    // @@begin recursive
    static void preorder(TreeNode node, List<Integer> out) {
        if (node == null) return;
        out.add(node.val);          // node, left, right
        preorder(node.left, out);
        preorder(node.right, out);
    }

    static void inorder(TreeNode node, List<Integer> out) {
        if (node == null) return;
        inorder(node.left, out);    // left, node, right  -> sorted order for a BST
        out.add(node.val);
        inorder(node.right, out);
    }

    static void postorder(TreeNode node, List<Integer> out) {
        if (node == null) return;
        postorder(node.left, out);  // left, right, node  -> children "report up" before parent
        postorder(node.right, out);
        out.add(node.val);
    }
    // @@end recursive

    // @@begin iterative
    static List<Integer> preorderIterative(TreeNode root) {
        List<Integer> out = new ArrayList<>();
        if (root == null) return out;
        Deque<TreeNode> stack = new ArrayDeque<>();
        stack.push(root);
        while (!stack.isEmpty()) {
            TreeNode node = stack.pop();
            out.add(node.val);
            // Push right first so that left is popped (visited) first.
            if (node.right != null) stack.push(node.right);
            if (node.left != null) stack.push(node.left);
        }
        return out;
    }

    static List<Integer> inorderIterative(TreeNode root) {
        List<Integer> out = new ArrayList<>();
        Deque<TreeNode> stack = new ArrayDeque<>();
        TreeNode cur = root;
        while (cur != null || !stack.isEmpty()) {
            while (cur != null) {          // slide down the left spine
                stack.push(cur);
                cur = cur.left;
            }
            cur = stack.pop();             // leftmost unvisited node
            out.add(cur.val);
            cur = cur.right;               // then its right subtree
        }
        return out;
    }

    static List<Integer> postorderIterative(TreeNode root) {
        List<Integer> out = new ArrayList<>();
        Deque<TreeNode> stack = new ArrayDeque<>();
        TreeNode cur = root;
        TreeNode lastEmitted = null;
        while (cur != null || !stack.isEmpty()) {
            while (cur != null) {
                stack.push(cur);
                cur = cur.left;
            }
            TreeNode top = stack.peek();
            if (top.right != null && top.right != lastEmitted) {
                cur = top.right;           // right subtree not done yet: descend into it
            } else {
                out.add(top.val);          // both subtrees done: emit the node
                lastEmitted = stack.pop();
            }
        }
        return out;
    }
    // @@end iterative

    // @@begin levels
    static List<List<Integer>> levelOrder(TreeNode root) {
        List<List<Integer>> levels = new ArrayList<>();
        if (root == null) return levels;
        Deque<TreeNode> queue = new ArrayDeque<>();
        queue.offer(root);
        while (!queue.isEmpty()) {
            int size = queue.size();       // freeze the level boundary
            List<Integer> level = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                TreeNode node = queue.poll();
                level.add(node.val);
                if (node.left != null) queue.offer(node.left);
                if (node.right != null) queue.offer(node.right);
            }
            levels.add(level);
        }
        return levels;
    }
    // @@end levels

    // @@begin records
    /** Contract: for the subtree rooted at node, report its height and whether it is balanced. */
    record Balance(int height, boolean balanced) {}

    static boolean isBalanced(TreeNode root) {
        return balance(root).balanced();
    }

    private static Balance balance(TreeNode node) {
        if (node == null) return new Balance(0, true);
        Balance left = balance(node.left);
        if (!left.balanced()) return left;         // short-circuit; height no longer matters
        Balance right = balance(node.right);
        if (!right.balanced()) return right;
        boolean ok = Math.abs(left.height() - right.height()) <= 1;
        return new Balance(1 + Math.max(left.height(), right.height()), ok);
    }
    // @@end records

    // @@begin depth
    static int heightRecursive(TreeNode node) {
        if (node == null) return 0;
        return 1 + Math.max(heightRecursive(node.left), heightRecursive(node.right));
    }

    /** Depth-safe: BFS counts levels; heap memory, not thread stack, holds the frontier. */
    static int heightIterative(TreeNode root) {
        if (root == null) return 0;
        Deque<TreeNode> queue = new ArrayDeque<>();
        queue.offer(root);
        int height = 0;
        while (!queue.isEmpty()) {
            height++;
            for (int i = queue.size(); i > 0; i--) {
                TreeNode node = queue.poll();
                if (node.left != null) queue.offer(node.left);
                if (node.right != null) queue.offer(node.right);
            }
        }
        return height;
    }

    /** Escape hatch: run deep recursion on a thread with a larger stack (size is a hint to the JVM). */
    static <T> T runWithStack(long stackBytes, Callable<T> task) throws Exception {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread worker = new Thread(null, () -> {
            try {
                result.set(task.call());
            } catch (Throwable t) {
                failure.set(t);
            }
        }, "deep-recursion", stackBytes);
        worker.start();
        worker.join();
        if (failure.get() instanceof Exception e) throw e;
        if (failure.get() instanceof Error err) throw err;
        return result.get();
    }
    // @@end depth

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
        List<TreeNode> nodes = new ArrayList<>();
        TreeNode root = new TreeNode(rnd.nextInt(201) - 100);
        nodes.add(root);
        while (nodes.size() < n) {
            TreeNode parent = nodes.get(rnd.nextInt(nodes.size()));
            TreeNode child = new TreeNode(rnd.nextInt(201) - 100);
            if (rnd.nextBoolean()) {
                if (parent.left == null) { parent.left = child; nodes.add(child); }
            } else {
                if (parent.right == null) { parent.right = child; nodes.add(child); }
            }
        }
        return root;
    }

    static boolean bruteBalanced(TreeNode n) {
        if (n == null) return true;
        return Math.abs(heightRecursive(n.left) - heightRecursive(n.right)) <= 1
                && bruteBalanced(n.left) && bruteBalanced(n.right);
    }

    static List<List<Integer>> levelsByDfs(TreeNode n, int depth, List<List<Integer>> acc) {
        if (n == null) return acc;
        if (acc.size() == depth) acc.add(new ArrayList<>());
        acc.get(depth).add(n.val);
        levelsByDfs(n.left, depth + 1, acc);
        levelsByDfs(n.right, depth + 1, acc);
        return acc;
    }

    public static void main(String[] args) throws Exception {
        //        1
        //      /   \
        //     2     3
        //    / \     \
        //   4   5     6
        TreeNode t = fromLevelOrder(1, 2, 3, 4, 5, null, 6);
        List<Integer> pre = new ArrayList<>(), in = new ArrayList<>(), post = new ArrayList<>();
        preorder(t, pre);
        inorder(t, in);
        postorder(t, post);
        check(pre.equals(List.of(1, 2, 4, 5, 3, 6)), "preorder " + pre);
        check(in.equals(List.of(4, 2, 5, 1, 3, 6)), "inorder " + in);
        check(post.equals(List.of(4, 5, 2, 6, 3, 1)), "postorder " + post);
        check(preorderIterative(t).equals(pre), "pre iter");
        check(inorderIterative(t).equals(in), "in iter");
        check(postorderIterative(t).equals(post), "post iter");
        check(levelOrder(t).equals(List.of(List.of(1), List.of(2, 3), List.of(4, 5, 6))), "levels");
        check(isBalanced(t), "balanced");
        check(!isBalanced(fromLevelOrder(1, 2, null, 3)), "unbalanced chain");
        check(isBalanced(null), "empty balanced");
        check(preorderIterative(null).isEmpty() && inorderIterative(null).isEmpty()
                && postorderIterative(null).isEmpty() && levelOrder(null).isEmpty(), "empty traversals");

        Random rnd = new Random(6);
        for (int iter = 0; iter < 3000; iter++) {
            TreeNode r = randomTree(rnd, rnd.nextInt(40));
            List<Integer> a = new ArrayList<>(), b = new ArrayList<>(), c = new ArrayList<>();
            preorder(r, a);
            inorder(r, b);
            postorder(r, c);
            check(preorderIterative(r).equals(a), "rand pre");
            check(inorderIterative(r).equals(b), "rand in");
            check(postorderIterative(r).equals(c), "rand post");
            check(levelOrder(r).equals(levelsByDfs(r, 0, new ArrayList<>())), "rand levels");
            check(heightIterative(r) == heightRecursive(r), "rand height");
            check(isBalanced(r) == bruteBalanced(r), "rand balanced");
        }

        // Skewed tree of 100_000 nodes (a linked list in disguise).
        int n = 100_000;
        TreeNode chain = new TreeNode(0);
        TreeNode cur = chain;
        for (int i = 1; i < n; i++) { cur.right = new TreeNode(i); cur = cur.right; }
        final TreeNode skewed = chain;
        check(heightIterative(skewed) == n, "iterative height on skewed tree");
        check(postorderIterative(skewed).size() == n, "iterative postorder on skewed tree");

        boolean overflowed = false;
        try {
            runWithStack(256 * 1024, () -> heightRecursive(skewed));   // 256 KB stack
        } catch (StackOverflowError e) {
            overflowed = true;
        }
        check(overflowed, "expected StackOverflowError with a 256KB stack at depth 1e5");
        int h = runWithStack(512L * 1024 * 1024, () -> heightRecursive(skewed)); // 512 MB stack
        check(h == n, "big-stack recursive height");

        // Measure (informational) how deep plain recursion goes on the default main-thread stack.
        int depth = probeDepth();
        System.out.println("Day06_Traversals: default-stack recursion depth reached ~" + depth);
        System.out.println("Day06_Traversals: ALL TESTS PASSED");
    }

    static int probeCounter;

    static void probe() {
        probeCounter++;
        probe();
    }

    static int probeDepth() {
        probeCounter = 0;
        try {
            probe();
        } catch (StackOverflowError e) {
            // expected
        }
        return probeCounter;
    }
}
