import java.util.*;

/** Practice P2: text editor (e.g. a reply composer) with insert/delete and unlimited undo/redo. */
public class Day09_TextEditor {

    // >>> p2-editor
    /**
     * Command pattern: every edit is stored with enough information to invert it. Delete remembers the
     * removed text, so undo never needs a snapshot. Undo/redo cost O(edit size + shifted chars).
     */
    static final class TextEditor {
        private sealed interface Edit permits Insert, Delete {}
        private record Insert(int position, String text) implements Edit {}
        private record Delete(int position, String removed) implements Edit {}

        private final StringBuilder text = new StringBuilder();
        private final Deque<Edit> undoStack = new ArrayDeque<>();
        private final Deque<Edit> redoStack = new ArrayDeque<>();

        void insert(int position, String s) {
            checkPosition(position);
            if (s.isEmpty()) return;                           // no-op edits don't pollute history
            record(new Insert(position, s));
        }

        /** Deletes up to `length` chars starting at position (clamped at the end of the text). */
        void delete(int position, int length) {
            checkPosition(position);
            if (length < 0) throw new IllegalArgumentException("negative length");
            int end = Math.min(text.length(), position + length);
            if (end == position) return;
            record(new Delete(position, text.substring(position, end)));
        }

        boolean undo() {
            Edit e = undoStack.poll();
            if (e == null) return false;
            applyInverse(e);
            redoStack.push(e);
            return true;
        }

        boolean redo() {
            Edit e = redoStack.poll();
            if (e == null) return false;
            apply(e);
            undoStack.push(e);
            return true;
        }

        String text() { return text.toString(); }

        private void record(Edit e) {
            apply(e);
            undoStack.push(e);
            redoStack.clear();                                 // a new edit forks history: old redo is invalid
        }

        private void apply(Edit e) {
            switch (e) {
                case Insert ins -> text.insert(ins.position(), ins.text());
                case Delete del -> text.delete(del.position(), del.position() + del.removed().length());
            }
        }

        private void applyInverse(Edit e) {
            switch (e) {
                case Insert ins -> text.delete(ins.position(), ins.position() + ins.text().length());
                case Delete del -> text.insert(del.position(), del.removed());
            }
        }

        private void checkPosition(int position) {
            if (position < 0 || position > text.length())
                throw new IndexOutOfBoundsException("position " + position + " not in [0, " + text.length() + "]");
        }
    }
    // <<< p2-editor

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static void scripted() {
        TextEditor ed = new TextEditor();
        ed.insert(0, "Hello");
        ed.insert(5, " world");
        check(ed.text().equals("Hello world"), "insert");
        ed.delete(0, 6);
        check(ed.text().equals("world"), "delete");
        check(ed.undo() && ed.text().equals("Hello world"), "undo delete");
        check(ed.undo() && ed.text().equals("Hello"), "undo insert");
        check(ed.redo() && ed.text().equals("Hello world"), "redo");
        ed.insert(5, ",");
        check(!ed.redo(), "redo cleared by new edit");
        check(ed.text().equals("Hello, world"), "after fork");
        ed.delete(7, 100);
        check(ed.text().equals("Hello, "), "clamped delete");
        check(ed.undo() && ed.text().equals("Hello, world"), "undo clamped");
        while (ed.undo()) { }
        check(ed.text().isEmpty() && !ed.undo(), "undo to empty");
        ed.insert(0, "");
        ed.delete(0, 0);
        check(!ed.undo(), "no-ops not recorded");
        boolean threw = false;
        try { ed.insert(1, "x"); } catch (IndexOutOfBoundsException e) { threw = true; }
        check(threw, "bad position");
    }

    /** Oracle: full snapshots and an index into them. */
    static void randomCrossCheck(long seed) {
        Random rnd = new Random(seed);
        TextEditor ed = new TextEditor();
        List<String> history = new ArrayList<>(List.of(""));
        int at = 0;
        for (int step = 0; step < 2000; step++) {
            String cur = history.get(at);
            int op = rnd.nextInt(10);
            if (op < 4) {
                int pos = rnd.nextInt(cur.length() + 1);
                String s = "abc".substring(0, rnd.nextInt(4));
                ed.insert(pos, s);
                if (!s.isEmpty()) {
                    history.subList(at + 1, history.size()).clear();
                    history.add(cur.substring(0, pos) + s + cur.substring(pos));
                    at++;
                }
            } else if (op < 6) {
                int pos = rnd.nextInt(cur.length() + 1);
                int len = rnd.nextInt(5);
                ed.delete(pos, len);
                int end = Math.min(cur.length(), pos + len);
                if (end > pos) {
                    history.subList(at + 1, history.size()).clear();
                    history.add(cur.substring(0, pos) + cur.substring(end));
                    at++;
                }
            } else if (op < 8) {
                check(ed.undo() == (at > 0), "undo result");
                if (at > 0) at--;
            } else {
                check(ed.redo() == (at < history.size() - 1), "redo result");
                if (at < history.size() - 1) at++;
            }
            check(ed.text().equals(history.get(at)), "seed " + seed + " step " + step);
        }
    }

    /** Every row of the "Examples" table for P2, asserted in order. */
    static void docExamples() {
        TextEditor ed = new TextEditor();
        ed.insert(0, "Hello");
        check(ed.text().equals("Hello"), "ex1");                                              // 1
        ed.insert(5, " world");
        check(ed.text().equals("Hello world"), "ex2");                                        // 2
        ed.delete(0, 6);
        check(ed.text().equals("world"), "ex3");                                              // 3
        check(ed.undo() && ed.text().equals("Hello world"), "ex4");                           // 4
        check(ed.undo() && ed.text().equals("Hello"), "ex5");                                 // 5
        check(ed.redo() && ed.text().equals("Hello world"), "ex6");                           // 6
        ed.insert(11, "!");
        check(ed.text().equals("Hello world!"), "ex7");                                       // 7
        check(!ed.redo() && ed.text().equals("Hello world!"), "ex8");                         // 8
        ed.delete(6, 100);
        check(ed.text().equals("Hello "), "ex9");                                             // 9
        check(ed.undo() && ed.text().equals("Hello world!"), "ex10");                         // 10
        boolean threw = false;                                                                // 11
        try { ed.insert(99, "x"); } catch (IndexOutOfBoundsException e) { threw = true; }
        check(threw && ed.text().equals("Hello world!"), "ex11");
        check(!new TextEditor().undo(), "ex12");                                              // 12
    }

    public static void main(String[] args) {
        docExamples();
        scripted();
        for (long seed = 1; seed <= 200; seed++) randomCrossCheck(seed);
        System.out.println("Day09_TextEditor: all tests passed");
    }
}
