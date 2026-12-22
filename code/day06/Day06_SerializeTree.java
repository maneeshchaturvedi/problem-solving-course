import java.util.*;

public class Day06_SerializeTree {

    static final class TreeNode {
        int val;
        TreeNode left, right;

        TreeNode(int val) { this.val = val; }
    }

    // @@begin preorder
    /** Pre-order with explicit null markers: "1,2,#,#,3,4,#,#,5,#,#," — unambiguous without in-order. */
    static final class Codec {
        private static final String NULL = "#";
        private static final String SEP = ",";

        String serialize(TreeNode root) {
            StringBuilder sb = new StringBuilder();
            write(root, sb);
            return sb.toString();
        }

        private void write(TreeNode node, StringBuilder sb) {
            if (node == null) {
                sb.append(NULL).append(SEP);
                return;
            }
            sb.append(node.val).append(SEP);
            write(node.left, sb);
            write(node.right, sb);
        }

        TreeNode deserialize(String data) {
            // split drops the trailing empty token produced by the final separator.
            Iterator<String> tokens = Arrays.asList(data.split(SEP)).iterator();
            return read(tokens);
        }

        // Contract: consume exactly the tokens of one subtree and return it.
        private TreeNode read(Iterator<String> tokens) {
            String token = tokens.next();
            if (token.equals(NULL)) return null;
            TreeNode node = new TreeNode(Integer.parseInt(token));
            node.left = read(tokens);
            node.right = read(tokens);
            return node;
        }
    }
    // @@end preorder

    // @@begin bfs
    /** Level-order variant (LeetCode's display format, trailing nulls kept). Iterative: safe for deep trees. */
    static final class LevelOrderCodec {
        String serialize(TreeNode root) {
            if (root == null) return "#";
            StringBuilder sb = new StringBuilder();
            Deque<TreeNode> queue = new ArrayDeque<>();     // ArrayDeque rejects null: emit '#' instead of enqueuing
            queue.offer(root);
            sb.append(root.val);
            while (!queue.isEmpty()) {
                TreeNode node = queue.poll();
                appendChild(node.left, sb, queue);
                appendChild(node.right, sb, queue);
            }
            return sb.toString();
        }

        private static void appendChild(TreeNode child, StringBuilder sb, Deque<TreeNode> queue) {
            sb.append(',');
            if (child == null) {
                sb.append('#');
            } else {
                sb.append(child.val);
                queue.offer(child);
            }
        }

        TreeNode deserialize(String data) {
            String[] tokens = data.split(",");
            if (tokens[0].equals("#")) return null;
            TreeNode root = new TreeNode(Integer.parseInt(tokens[0]));
            Deque<TreeNode> queue = new ArrayDeque<>();
            queue.offer(root);
            int i = 1;
            while (!queue.isEmpty()) {
                TreeNode node = queue.poll();
                node.left = parse(tokens[i++]);
                node.right = parse(tokens[i++]);
                if (node.left != null) queue.offer(node.left);
                if (node.right != null) queue.offer(node.right);
            }
            return root;
        }

        private static TreeNode parse(String token) {
            return token.equals("#") ? null : new TreeNode(Integer.parseInt(token));
        }
    }
    // @@end bfs

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    /** Iterative structural equality (deep trees safe). */
    static boolean same(TreeNode a, TreeNode b) {
        Deque<TreeNode[]> stack = new ArrayDeque<>();
        stack.push(new TreeNode[] {a, b});
        while (!stack.isEmpty()) {
            TreeNode[] pair = stack.pop();
            TreeNode x = pair[0], y = pair[1];
            if (x == null && y == null) continue;
            if (x == null || y == null || x.val != y.val) return false;
            stack.push(new TreeNode[] {x.left, y.left});
            stack.push(new TreeNode[] {x.right, y.right});
        }
        return true;
    }

    static TreeNode randomTree(Random rnd, int n) {
        if (n == 0) return null;
        int[] pool = {Integer.MIN_VALUE, Integer.MAX_VALUE, -1, 0, 7, -42, 1000};
        List<TreeNode> all = new ArrayList<>();
        TreeNode root = new TreeNode(pool[rnd.nextInt(pool.length)]);
        all.add(root);
        while (all.size() < n) {
            TreeNode p = all.get(rnd.nextInt(all.size()));
            TreeNode c = new TreeNode(rnd.nextBoolean() ? pool[rnd.nextInt(pool.length)] : rnd.nextInt());
            if (rnd.nextBoolean()) { if (p.left == null) { p.left = c; all.add(c); } }
            else if (p.right == null) { p.right = c; all.add(c); }
        }
        return root;
    }

    public static void main(String[] args) {
        Codec codec = new Codec();
        LevelOrderCodec bfs = new LevelOrderCodec();

        TreeNode t = new TreeNode(1);
        t.left = new TreeNode(2);
        t.right = new TreeNode(3);
        t.right.left = new TreeNode(4);
        t.right.right = new TreeNode(5);
        check(codec.serialize(t).equals("1,2,#,#,3,4,#,#,5,#,#,"), "preorder format: " + codec.serialize(t));
        check(bfs.serialize(t).equals("1,2,3,#,#,4,5,#,#,#,#"), "bfs format: " + bfs.serialize(t));
        check(same(codec.deserialize(codec.serialize(t)), t), "round trip preorder");
        check(same(bfs.deserialize(bfs.serialize(t)), t), "round trip bfs");
        check(codec.serialize(null).equals("#,") && codec.deserialize("#,") == null, "empty preorder");
        check(bfs.serialize(null).equals("#") && bfs.deserialize("#") == null, "empty bfs");
        TreeNode neg = new TreeNode(-12);
        check(same(codec.deserialize(codec.serialize(neg)), neg), "negative single");
        check(codec.serialize(neg).equals("-12,#,#,"), "negative single preorder string");
        check(bfs.serialize(neg).equals("-12,#,#"), "negative single bfs string");
        check(same(bfs.deserialize(bfs.serialize(neg)), neg), "negative single bfs round trip");
        TreeNode extremes = new TreeNode(Integer.MIN_VALUE);
        extremes.right = new TreeNode(Integer.MAX_VALUE);
        check(codec.serialize(extremes).equals("-2147483648,#,2147483647,#,#,"), "extremes preorder string");
        check(bfs.serialize(extremes).equals("-2147483648,#,2147483647,#,#"), "extremes bfs string");
        check(same(codec.deserialize(codec.serialize(extremes)), extremes), "extremes round trip");
        check(same(bfs.deserialize(bfs.serialize(extremes)), extremes), "extremes bfs round trip");

        Random rnd = new Random(297);
        for (int i = 0; i < 5000; i++) {
            TreeNode r = randomTree(rnd, rnd.nextInt(50));
            check(same(codec.deserialize(codec.serialize(r)), r), "random preorder");
            check(same(bfs.deserialize(bfs.serialize(r)), r), "random bfs");
        }
        TreeNode chain = new TreeNode(0), cur = chain;
        for (int i = 1; i < 300_000; i++) { cur.right = new TreeNode(i); cur = cur.right; }
        check(same(bfs.deserialize(bfs.serialize(chain)), chain), "deep chain bfs codec");
        System.out.println("Day06_SerializeTree: ALL TESTS PASSED");
    }
}
