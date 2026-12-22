import java.util.*;

/** LC 79 Word Search: grid backtracking with in-place visited marking. */
public class Day08_WordSearch {

    // >>> word-search
    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final char VISITED = '\0';           // assumes '\0' never occurs in a word

    /** True if word can be traced through edge-adjacent cells, each cell used at most once. */
    static boolean exist(char[][] board, String word) {
        if (board == null || board.length == 0 || board[0].length == 0 || word == null) return false;
        if (word.isEmpty()) return true;
        int rows = board.length, cols = board[0].length;
        if (word.length() > rows * cols) return false;   // prune: a path cannot revisit cells
        if (!boardHasLetters(board, word)) return false; // prune: O(RC + L) multiset check
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (dfs(board, word, 0, r, c)) return true;
            }
        }
        return false;
    }

    private static boolean dfs(char[][] board, String word, int k, int r, int c) {
        if (r < 0 || c < 0 || r >= board.length || c >= board[0].length) return false;
        if (board[r][c] != word.charAt(k)) return false; // also rejects VISITED cells
        if (k == word.length() - 1) return true;
        char saved = board[r][c];
        board[r][c] = VISITED;                           // choose: occupy this cell
        boolean found = false;
        for (int[] d : DIRS) {
            if (dfs(board, word, k + 1, r + d[0], c + d[1])) {
                found = true;
                break;
            }
        }
        board[r][c] = saved;                             // un-choose: ALWAYS restore (caller's board)
        return found;
    }

    private static boolean boardHasLetters(char[][] board, String word) {
        Map<Character, Integer> available = new HashMap<>();
        for (char[] row : board) {
            for (char ch : row) available.merge(ch, 1, Integer::sum);
        }
        for (int i = 0; i < word.length(); i++) {
            int left = available.getOrDefault(word.charAt(i), 0);
            if (left == 0) return false;
            available.put(word.charAt(i), left - 1);
        }
        return true;
    }
    // <<< word-search

    // ---------------- test harness ----------------

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    /** Brute force: enumerate EVERY string spelled by a simple path of length <= maxLen. */
    private static void allStrings(char[][] b, int r, int c, boolean[][] seen, StringBuilder sb,
                                   int maxLen, Set<String> out) {
        if (r < 0 || c < 0 || r >= b.length || c >= b[0].length || seen[r][c]) return;
        seen[r][c] = true;
        sb.append(b[r][c]);
        out.add(sb.toString());
        if (sb.length() < maxLen) {
            allStrings(b, r + 1, c, seen, sb, maxLen, out);
            allStrings(b, r - 1, c, seen, sb, maxLen, out);
            allStrings(b, r, c + 1, seen, sb, maxLen, out);
            allStrings(b, r, c - 1, seen, sb, maxLen, out);
        }
        sb.deleteCharAt(sb.length() - 1);
        seen[r][c] = false;
    }

    private static char[][] copy(char[][] b) {
        char[][] c = new char[b.length][];
        for (int i = 0; i < b.length; i++) c[i] = b[i].clone();
        return c;
    }

    public static void main(String[] args) {
        char[][] board = {
                {'A', 'B', 'C', 'E'},
                {'S', 'F', 'C', 'S'},
                {'A', 'D', 'E', 'E'}};
        char[][] snapshot = copy(board);
        check(exist(board, "ABCCED"), "ABCCED");
        check(exist(board, "SEE"), "SEE");
        check(!exist(board, "ABCB"), "ABCB reuses a cell");
        check(Arrays.deepEquals(board, snapshot), "board restored after search");
        check(exist(board, "A"), "single letter");
        check(!exist(board, "Z"), "absent letter");
        check(exist(board, ""), "empty word");
        check(!exist(new char[0][0], "A"), "empty board");
        check(!exist(null, "A"), "null board");
        check(!exist(new char[][]{{'a'}}, "aa"), "longer than board");
        check(exist(new char[][]{{'a', 'a'}, {'a', 'a'}}, "aaaa"), "uses all cells");
        check(!exist(new char[][]{{'a', 'a'}, {'a', 'a'}}, "aaaaa"), "one too many");

        Random rnd = new Random(79);
        for (int trial = 0; trial < 1500; trial++) {
            int rows = 1 + rnd.nextInt(3), cols = 1 + rnd.nextInt(4);
            char[][] b = new char[rows][cols];
            for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) b[r][c] = (char) ('a' + rnd.nextInt(2));
            int maxLen = 7;
            Set<String> reachable = new HashSet<>();
            for (int r = 0; r < rows; r++)
                for (int c = 0; c < cols; c++)
                    allStrings(b, r, c, new boolean[rows][cols], new StringBuilder(), maxLen, reachable);
            char[][] before = copy(b);
            for (int q = 0; q < 10; q++) {
                int len = 1 + rnd.nextInt(maxLen);
                StringBuilder w = new StringBuilder();
                for (int i = 0; i < len; i++) w.append((char) ('a' + rnd.nextInt(2)));
                String word = w.toString();
                check(exist(b, word) == reachable.contains(word), "vs brute: " + word);
                check(Arrays.deepEquals(b, before), "board restored");
            }
        }
        System.out.println("Day08_WordSearch: all tests passed");
    }
}
