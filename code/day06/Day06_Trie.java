import java.util.*;

public class Day06_Trie {

    // @@begin array
    /** LC 208. Lowercase a-z only: array children give O(1) child lookup and no boxing. */
    static final class Trie {
        private static final class Node {
            final Node[] next = new Node[26];
            boolean isWord;
        }

        private final Node root = new Node();

        void insert(String word) {
            Node cur = root;
            for (int i = 0; i < word.length(); i++) {
                int c = word.charAt(i) - 'a';
                if (cur.next[c] == null) cur.next[c] = new Node();
                cur = cur.next[c];
            }
            cur.isWord = true;
        }

        boolean search(String word) {
            Node node = walk(word);
            return node != null && node.isWord;
        }

        // Nodes exist only on inserted paths (no deletes), so a non-null walk means some word has
        // this prefix. Caveat: "" reaches the root, so startsWith("") is true even on an empty trie.
        boolean startsWith(String prefix) {
            return walk(prefix) != null;
        }

        private Node walk(String s) {
            Node cur = root;
            for (int i = 0; i < s.length() && cur != null; i++) {
                cur = cur.next[s.charAt(i) - 'a'];
            }
            return cur;
        }
    }
    // @@end array

    // @@begin map
    /** Arbitrary alphabet (Unicode, case, punctuation). Adds prefix counts: "how many words start with 're'?" */
    static final class MapTrie {
        private static final class Node {
            final Map<Character, Node> children = new HashMap<>();
            boolean isWord;
            int wordsBelow;                        // words in this subtree, including one ending here
        }

        private final Node root = new Node();

        void insert(String word) {
            if (search(word)) return;              // keep counts exact under duplicate inserts
            Node cur = root;
            cur.wordsBelow++;
            for (int i = 0; i < word.length(); i++) {
                cur = cur.children.computeIfAbsent(word.charAt(i), k -> new Node());
                cur.wordsBelow++;
            }
            cur.isWord = true;
        }

        boolean search(String word) {
            Node node = walk(word);
            return node != null && node.isWord;
        }

        boolean startsWith(String prefix) {
            return countWithPrefix(prefix) > 0;    // also correct for "" on an empty trie
        }

        int countWithPrefix(String prefix) {
            Node node = walk(prefix);
            return node == null ? 0 : node.wordsBelow;
        }

        private Node walk(String s) {
            Node cur = root;
            for (int i = 0; i < s.length() && cur != null; i++) {
                cur = cur.children.get(s.charAt(i));
            }
            return cur;
        }
    }
    // @@end map

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        Trie t = new Trie();
        t.insert("apple");
        check(t.search("apple"), "search apple");
        check(!t.search("app"), "app not a word yet");
        check(t.startsWith("app"), "prefix app");
        t.insert("app");
        check(t.search("app"), "app now a word");
        check(t.startsWith(""), "empty prefix");
        check(!t.search(""), "empty word absent");
        t.insert("");
        check(t.search(""), "empty word inserted");
        check(!t.startsWith("b") && !t.search("applesauce"), "absent");

        MapTrie m = new MapTrie();
        for (String w : List.of("Refund", "Reply later", "refund", "Réservation", "Refund")) m.insert(w);
        check(m.search("Refund") && m.search("refund") && m.search("Réservation"), "unicode & case");
        check(m.countWithPrefix("Re") == 2 && m.countWithPrefix("R") == 3 && m.countWithPrefix("") == 4, "counts");
        check(m.countWithPrefix("x") == 0 && !m.startsWith("Ref!"), "absent map");

        Random rnd = new Random(208);
        for (int iter = 0; iter < 300; iter++) {
            Trie a = new Trie();
            MapTrie b = new MapTrie();
            Set<String> words = new HashSet<>();
            for (int op = 0; op < 200; op++) {
                String s = randomWord(rnd);
                int kind = rnd.nextInt(3);
                if (kind == 0) {
                    a.insert(s);
                    b.insert(s);
                    words.add(s);
                } else {
                    boolean isWord = words.contains(s);
                    boolean isPrefix = false;
                    int count = 0;
                    for (String w : words) if (w.startsWith(s)) { isPrefix = true; count++; }
                    check(a.search(s) == isWord && b.search(s) == isWord, "random search");
                    check(a.startsWith(s) == (isPrefix || s.isEmpty()), "random prefix (array)");
                    check(b.startsWith(s) == isPrefix, "random prefix (map)");
                    check(b.countWithPrefix(s) == count, "random count");
                }
            }
        }
        System.out.println("Day06_Trie: ALL TESTS PASSED");
    }

    static String randomWord(Random rnd) {
        int len = rnd.nextInt(5);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) sb.append((char) ('a' + rnd.nextInt(3)));
        return sb.toString();
    }
}
