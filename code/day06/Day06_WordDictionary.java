import java.util.*;

public class Day06_WordDictionary {

    // @@begin solution
    /** LC 211. addWord O(L); search O(L) without dots, up to O(26^d * L) with d dots (bounded by trie size). */
    static final class WordDictionary {
        private static final class Node {
            final Node[] next = new Node[26];
            boolean isWord;
        }

        private final Node root = new Node();

        void addWord(String word) {
            Node cur = root;
            for (int i = 0; i < word.length(); i++) {
                int c = word.charAt(i) - 'a';
                if (cur.next[c] == null) cur.next[c] = new Node();
                cur = cur.next[c];
            }
            cur.isWord = true;
        }

        /** '.' matches exactly one letter. */
        boolean search(String pattern) {
            return matches(root, pattern, 0);
        }

        // Contract: does some word in node's subtree spell pattern[i..]?
        private boolean matches(Node node, String pattern, int i) {
            if (i == pattern.length()) return node.isWord;
            char ch = pattern.charAt(i);
            if (ch == '.') {
                for (Node child : node.next) {
                    if (child != null && matches(child, pattern, i + 1)) return true;
                }
                return false;
            }
            Node child = node.next[ch - 'a'];
            return child != null && matches(child, pattern, i + 1);
        }
    }
    // @@end solution

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static boolean brute(Set<String> words, String pattern) {
        for (String w : words) {
            if (w.length() != pattern.length()) continue;
            boolean ok = true;
            for (int i = 0; i < w.length() && ok; i++) {
                ok = pattern.charAt(i) == '.' || pattern.charAt(i) == w.charAt(i);
            }
            if (ok) return true;
        }
        return false;
    }

    public static void main(String[] args) {
        WordDictionary d = new WordDictionary();
        d.addWord("bad");
        d.addWord("dad");
        d.addWord("mad");
        check(!d.search("pad"), "pad");
        check(d.search("bad"), "bad");
        check(d.search(".ad"), ".ad");
        check(d.search("b.."), "b..");
        check(!d.search("b..."), "too long");
        check(!d.search("ba"), "prefix is not a word");
        check(!d.search("..") && d.search("..."), "dots only");
        check(!d.search(""), "empty pattern, no empty word");

        Random rnd = new Random(211);
        for (int iter = 0; iter < 300; iter++) {
            WordDictionary wd = new WordDictionary();
            Set<String> words = new HashSet<>();
            for (int op = 0; op < 100; op++) {
                int len = 1 + rnd.nextInt(4);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < len; i++) sb.append((char) ('a' + rnd.nextInt(3)));
                if (rnd.nextInt(3) == 0) {
                    wd.addWord(sb.toString());
                    words.add(sb.toString());
                } else {
                    for (int i = 0; i < len; i++) if (rnd.nextInt(3) == 0) sb.setCharAt(i, '.');
                    check(wd.search(sb.toString()) == brute(words, sb.toString()), "random " + sb);
                }
            }
        }
        System.out.println("Day06_WordDictionary: ALL TESTS PASSED");
    }
}
