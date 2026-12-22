import java.util.*;

public class Day06_LevelOrder {

    static final class TreeNode {
        int val;
        TreeNode left, right;

        TreeNode(int val) { this.val = val; }
    }

    // @@begin binary
    static List<List<Integer>> levelOrder(TreeNode root) {
        List<List<Integer>> levels = new ArrayList<>();
        if (root == null) return levels;
        Deque<TreeNode> queue = new ArrayDeque<>();
        queue.offer(root);
        while (!queue.isEmpty()) {
            int size = queue.size();               // nodes currently queued = exactly one level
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
    // @@end binary

    // @@begin nary
    /** A person and their direct reports: an N-ary tree node. */
    record Employee(String name, List<Employee> reports) {
        Employee {
            reports = reports == null ? List.of() : reports;
        }
    }

    /** Names grouped by level: level 0 = the root, level 1 = its direct reports, ... */
    static List<List<String>> levelsOf(Employee root) {
        List<List<String>> levels = new ArrayList<>();
        if (root == null) return levels;
        Deque<Employee> queue = new ArrayDeque<>();
        queue.offer(root);
        while (!queue.isEmpty()) {
            int size = queue.size();
            List<String> level = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                Employee e = queue.poll();
                level.add(e.name());
                for (Employee report : e.reports()) queue.offer(report);
            }
            levels.add(level);
        }
        return levels;
    }
    // @@end nary

    // @@begin dfsvariant
    /** Same output via DFS: pass depth down, append to levels.get(depth). Recursion depth = tree height. */
    static List<List<Integer>> levelOrderDfs(TreeNode root) {
        List<List<Integer>> levels = new ArrayList<>();
        collect(root, 0, levels);
        return levels;
    }

    private static void collect(TreeNode node, int depth, List<List<Integer>> levels) {
        if (node == null) return;
        if (levels.size() == depth) levels.add(new ArrayList<>());
        levels.get(depth).add(node.val);
        collect(node.left, depth + 1, levels);   // left before right keeps left-to-right order per level
        collect(node.right, depth + 1, levels);
    }
    // @@end dfsvariant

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
        TreeNode root = new TreeNode(rnd.nextInt(100));
        nodes.add(root);
        while (nodes.size() < n) {
            TreeNode p = nodes.get(rnd.nextInt(nodes.size()));
            TreeNode c = new TreeNode(rnd.nextInt(100));
            if (rnd.nextBoolean()) { if (p.left == null) { p.left = c; nodes.add(c); } }
            else if (p.right == null) { p.right = c; nodes.add(c); }
        }
        return root;
    }

    public static void main(String[] args) {
        TreeNode t = fromLevelOrder(3, 9, 20, null, null, 15, 7);
        check(levelOrder(t).equals(List.of(List.of(3), List.of(9, 20), List.of(15, 7))), "LC example");
        check(levelOrder(fromLevelOrder(1)).equals(List.of(List.of(1))), "single");
        check(levelOrder(null).isEmpty(), "empty");
        check(levelOrder(fromLevelOrder(1, null, 2)).equals(List.of(List.of(1), List.of(2))), "right-only level");
        check(levelOrderDfs(fromLevelOrder(1, null, 2)).equals(List.of(List.of(1), List.of(2))), "right-only level dfs");
        check(levelOrderDfs(t).equals(levelOrder(t)), "dfs variant");

        Employee alice = new Employee("Alice", List.of(
                new Employee("Bob", List.of(new Employee("Dan", null), new Employee("Erin", null))),
                new Employee("Carol", List.of(new Employee("Frank", List.of(new Employee("Grace", null)))))));
        check(levelsOf(alice).equals(List.of(
                List.of("Alice"), List.of("Bob", "Carol"), List.of("Dan", "Erin", "Frank"), List.of("Grace"))), "org chart");
        check(levelsOf(null).isEmpty(), "empty org");
        check(levelsOf(new Employee("Solo", List.of())).equals(List.of(List.of("Solo"))), "solo");

        Random rnd = new Random(102);
        for (int i = 0; i < 3000; i++) {
            TreeNode r = randomTree(rnd, rnd.nextInt(60));
            check(levelOrder(r).equals(levelOrderDfs(r)), "random bfs vs dfs");
        }
        System.out.println("Day06_LevelOrder: ALL TESTS PASSED");
    }
}
