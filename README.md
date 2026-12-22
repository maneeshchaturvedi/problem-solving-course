# A 10-Day Course in Problem Solving with Java

> **Data structures, algorithms, and practical product-flavoured problems for the coding interview — complete book, interactive GitHub Pages reader, 143 runnable Java solutions, and companion 10-day video series.**

**Live Companion Website:** https://maneeshchaturvedi.github.io/problem-solving-course/

## What's Inside

- **Interactive Companion Website (`docs/`)** — Full 10-day textbook + 3 Appendices, collapsible hints & solutions, instant `Cmd/Ctrl + K` search, dark/light reader themes, local study progress tracker, downloadable PDF & EPUB, and an in-browser Java Code Explorer.
- **142 Runnable Java Solutions (`code/`)** — Every single template, worked example, and practice problem from Days 1–10 and Appendix C, self-contained with assertions in `main()` (Java 17+ / Java 21).
- **Offline Book Downloads (`docs/downloads/`)** — Typeset PDF (`problem-solving-with-java.pdf`) and e-reader EPUB (`problem-solving-with-java.epub`).

## 10-Day Curriculum

| Day | Chapter | Code Folder |
| :-: | :--- | :--- |
| **Day 1** | The Interview Playbook & the Java Toolkit | [`code/day01/`](code/day01/) |
| **Day 2** | Arrays, Strings & Hashing | [`code/day02/`](code/day02/) |
| **Day 3** | Two Pointers, Sliding Windows, Intervals & the Sweep Line | [`code/day03/`](code/day03/) |
| **Day 4** | Stacks, Queues, Deques, Monotonic Structures & Linked Lists | [`code/day04/`](code/day04/) |
| **Day 5** | Heaps, Sorting, Binary Search & Ordered Maps | [`code/day05/`](code/day05/) |
| **Day 6** | Trees, Tries & Recursion | [`code/day06/`](code/day06/) |
| **Day 7** | Graphs (BFS, DFS, Topo Sort, Dijkstra & Union-Find) | [`code/day07/`](code/day07/) |
| **Day 8** | Backtracking & Dynamic Programming | [`code/day08/`](code/day08/) |
| **Day 9** | Practical, Product-Flavoured Problems | [`code/day09/`](code/day09/) |
| **Day 10** | Mock Interviews & Final Review | [`code/day10/`](code/day10/) |
| **Appendices** | A: Collections · B: Pattern Recognition · C: Interview Cheat Sheet | [`code/appendix/`](code/appendix/) |

## Running the Java Code

Every solution is a standalone single-file Java program with built-in tests (requires **JDK 17+**):

```bash
# Run any individual lesson file directly (no javac step needed on JDK 11+)
java code/day01/Day01_Warmups.java
java code/day09/Day09_RateLimiter.java

# Or run the entire 142-file suite
bash code/run-all.sh
```

## Publishing to GitHub Pages

1. Push this repository to GitHub (default branch `main`).
2. Open **Settings → Pages**:
   - Either select **Source: GitHub Actions** (uses `.github/workflows/pages.yml` automatically), **or**
   - Select **Deploy from a branch → `main` → `/docs`**.
3. Once your YouTube playlist is live, paste the playlist & video URLs into `docs/assets/videos.js` to activate the embedded video companion cards on every chapter page!

## Rebuilding the Site from `book.md`

If you edit the book Markdown, rebuild all static HTML pages and search/code indexes with:

```bash
python3 scripts/build_site.py /path/to/book/build/book.md
```
