#!/usr/bin/env python3
"""Build the companion GitHub Pages static site from book/build/book.md and code/.

Usage:
    python3 scripts/build_site.py /path/to/book/build/book.md
"""
from __future__ import annotations

import html
import json
import re
import subprocess
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
DOCS = REPO / "docs"
ASSETS = DOCS / "assets"
CODE_DIR = REPO / "code"
LUA_FILTER = Path(__file__).resolve().parent / "fold-filter.lua"

CHAPTER_META = [
    ("day-01", "Day 01", "The Interview Playbook & the Java Toolkit",
     "60-minute execution map, requirements block, hand-tracing, Big-O arithmetic & Java fluency traps.",
     "assets/thumbs/day01-ep01.png", "day01"),
    ("day-02", "Day 02", "Arrays, Strings & Hashing",
     "Contiguous arrays, immutable Strings, HashMap internals, equals/hashCode & 7 hash/prefix patterns.",
     "assets/thumbs/day02-ep01.png", "day02"),
    ("day-03", "Day 03", "Two Pointers, Sliding Windows & Intervals",
     "Three two-pointer shapes, monotonic sliding windows, Minimum Window Substring, intervals & sweep line.",
     "assets/thumbs/day03-ep01.png", "day03"),
    ("day-04", "Day 04", "Stacks, Queues, Monotonic Structures & Linked Lists",
     "ArrayDeque, amortised O(n) monotonic stacks/deques, pointer reversal, Floyd's cycle & O(1) LRU cache.",
     "assets/thumbs/day04-ep01.png", "day04"),
    ("day-05", "Day 05", "Heaps, Sorting, Binary Search & Ordered Maps",
     "PriorityQueue shapes, k-way merge, two-heap median, firstTrue binary search on answer & TreeMap.",
     "assets/thumbs/day05-ep01.png", "day05"),
    ("day-06", "Day 06", "Trees, Tries & Recursion",
     "Recursion by contract, DFS/BFS orders, inherited BST bounds, LCA, flat-row trees, Tries & serialization.",
     "assets/thumbs/day06-ep01.png", "day06"),
    ("day-07", "Day 07", "Graphs",
     "Graph disguises, BFS rings, multi-source grid BFS, 3-colour DFS, Kahn topo sort, Dijkstra & Union-Find.",
     "assets/thumbs/day07-ep01.png", "day07"),
    ("day-08", "Day 08", "Backtracking & Dynamic Programming",
     "Choose/explore/un-choose pruning, 5-step DP method, loop-order rules, LIS patience sorting & Edit Distance.",
     "assets/thumbs/day08-ep01.png", "day08"),
    ("day-09", "Day 09", "Practical, Product-Flavoured Problems",
     "11 recurring product shapes, SnoozeBoard, Conversation Router, Rate Limiters, Undo-Log KV & SLA Monitor.",
     "assets/thumbs/day09-ep01.png", "day09"),
    ("day-10", "Day 10", "Mock Interviews & Final Review",
     "Realistic 60-minute mock protocol, 3 full worked mocks, 10-problem cold re-solve list & Day-Of checklist.",
     "assets/thumbs/day10-ep01.png", "day10"),
    ("appendix-a", "Appendix A", "Java Collections: Guarantees, Caveats & When to Use Each",
     "Side-by-side operational complexities, edge cases, and selection rules for every Java collection.",
     None, None),
    ("appendix-b", "Appendix B", "Recognising Patterns: From Problem Signals to Techniques",
     "Fast signal-to-structure lookup table mapping prompt phrases directly to algorithms and Java types.",
     None, None),
    ("appendix-c", "Appendix C", "Java Interview Cheat Sheet",
     "Compact copy-ready templates, idioms, and pre-interview sanity checks.",
     None, "appendix"),
]


def split_book(md_text: str) -> list[str]:
    """Split book.md at top-level `# ` headings (ignoring `#` inside code fences)."""
    chunks: list[list[str]] = []
    in_fence = False
    current: list[str] = []
    for line in md_text.splitlines(keepends=True):
        stripped = line.lstrip()
        if stripped.startswith("```"):
            in_fence = not in_fence
        if not in_fence and line.startswith("# "):
            if current:
                chunks.append(current)
            # Clean `{.unnumbered}` pandoc marker from appendix headings
            line = re.sub(r"\s*\{\.unnumbered\}\s*$", "\n", line)
            current = [line]
        else:
            current.append(line)
    if current:
        chunks.append(current)
    return ["".join(c).strip() + "\n" for c in chunks]


def pandoc_to_html(md_chunk: str) -> str:
    cmd = [
        "pandoc",
        "--from", "markdown-implicit_figures-yaml_metadata_block-simple_tables-multiline_tables-grid_tables",
        "--to", "html5",
        "--syntax-highlighting=breezeDark",
        "--lua-filter", str(LUA_FILTER),
    ]
    res = subprocess.run(cmd, input=md_chunk, text=True, capture_output=True, check=True)
    return res.stdout


def extract_toc_and_search(slug: str, label: str, chapter_title: str, body_html: str) -> tuple[str, list[dict]]:
    """Extract H2/H3 headings for right-rail TOC and build search index entries."""
    heading_re = re.compile(r'<(h[23])\s+id="([^"]+)"[^>]*>(.*?)</\1>', re.S)
    toc_items = []
    search_items = [{
        "kind": "chapter",
        "title": f"{label} — {chapter_title}",
        "tag": label,
        "url": f"{slug}.html",
        "text": next((m[3] for m in CHAPTER_META if m[0] == slug), ""),
    }]

    for m in heading_re.finditer(body_html):
        level, hid, raw_text = m.group(1), m.group(2), m.group(3)
        clean = html.unescape(re.sub(r"<[^>]+>", "", raw_text)).strip()
        cls = "toc-h3" if level == "h3" else "toc-h2"
        toc_items.append(f'<li><a class="{cls}" href="#{hid}">{html.escape(clean)}</a></li>')
        if level == "h2":
            search_items.append({
                "kind": "section",
                "title": clean,
                "tag": label,
                "url": f"{slug}.html#{hid}",
                "text": chapter_title,
            })

    toc_html = "\n".join(toc_items)
    return toc_html, search_items


def linkify_code_refs(body_html: str, valid_files: set[str]) -> str:
    """Turn inline `code/dayXX/Foo.java` and `code/dayXX/` into interactive Code Explorer links."""
    def repl_file(m: re.Match) -> str:
        path = m.group(1)
        if path in valid_files:
            return f'<a href="code.html?file={path}" title="Open in Code Explorer"><code>{path}</code></a>'
        return m.group(0)

    def repl_dir(m: re.Match) -> str:
        day = m.group(1)
        return f'<a href="code.html?day={day}" title="Browse {day} Java files"><code>code/{day}/</code></a>'

    body_html = re.sub(r"<code>(code/[a-z0-9]+/[A-Za-z0-9_]+\.java)</code>", repl_file, body_html)
    body_html = re.sub(r"<code>code/(day\d{2}|appendix)/</code>", repl_dir, body_html)
    return body_html


def render_header(active_nav: str) -> str:
    return f"""
<header class="site-header">
  <div class="header-inner">
    <div style="display:flex;align-items:center;gap:10px">
      <button id="mobile-menu-btn" class="icon-btn mobile-menu-btn" aria-label="Menu">☰</button>
      <a class="brand" href="index.html">
        <span class="brand-badge">PS/Java</span>
        <span>Problem Solving in Java</span>
      </a>
    </div>
    <nav class="nav-links">
      <a class="nav-link {'active' if active_nav == 'home' else ''}" href="index.html">Course</a>
      <a class="nav-link {'active' if active_nav == 'chapters' else ''}" href="day-01.html">Chapters</a>
      <a class="nav-link {'active' if active_nav == 'code' else ''}" href="code.html">Code Explorer (143)</a>
      <a class="nav-link" href="downloads/problem-solving-with-java.pdf" target="_blank">PDF</a>
      <a class="nav-link" href="downloads/problem-solving-with-java.epub">EPUB</a>
    </nav>
    <div class="header-actions">
      <button class="search-trigger" type="button" aria-label="Search">
        <span>🔍 Search…</span>
        <kbd>⌘K</kbd>
      </button>
      <button id="theme-toggle" class="icon-btn" type="button" title="Toggle Dark/Light Theme">☀️</button>
    </div>
  </div>
</header>
<div id="search-backdrop" class="search-backdrop" role="dialog" aria-modal="true" aria-label="Search course">
  <div class="search-modal">
    <div class="search-input-wrap">
      <span>🔍</span>
      <input id="search-input" type="search" placeholder="Search chapters, patterns, algorithms, or Java files…" autocomplete="off" />
      <kbd style="font-family:var(--font-mono);font-size:11px;color:var(--text-dim)">ESC</kbd>
    </div>
    <div id="search-results" class="search-results"></div>
  </div>
</div>
"""


def render_sidebar(active_slug: str) -> str:
    days_links = []
    app_links = []
    for slug, label, title, *_ in CHAPTER_META:
        item = (
            f'<a class="sidebar-link {"active" if slug == active_slug else ""}" '
            f'href="{slug}.html" data-chapter-slug="{slug}">'
            f'<span><strong>{label}</strong> · {html.escape(title)}</span>'
            f'<span class="sidebar-check">✓</span></a>'
        )
        if slug.startswith("day-"):
            days_links.append(item)
        else:
            app_links.append(item)
    return f"""
<aside class="sidebar">
  <div class="sidebar-group-title">10-Day Curriculum</div>
  {"".join(days_links)}
  <div class="sidebar-group-title">Reference Appendices</div>
  {"".join(app_links)}
  <div class="sidebar-group-title">Resources</div>
  <a class="sidebar-link" href="code.html"><span>☕ Interactive Code Explorer</span></a>
  <a class="sidebar-link" href="downloads/problem-solving-with-java.pdf" target="_blank"><span>📄 Download Book PDF</span></a>
  <a class="sidebar-link" href="downloads/problem-solving-with-java.epub"><span>📘 Download Book EPUB</span></a>
</aside>
"""


def wrap_page(title: str, description: str, body: str, active_nav: str) -> str:
    return f"""<!DOCTYPE html>
<html lang="en" data-theme="dark">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>{html.escape(title)} · Practical Problem Solving in Java</title>
  <meta name="description" content="{html.escape(description)}" />
  <meta property="og:type" content="website" />
  <meta property="og:title" content="{html.escape(title)} · Practical Problem Solving in Java" />
  <meta property="og:description" content="{html.escape(description)}" />
  <meta property="og:image" content="https://maneeshchaturvedi.github.io/problem-solving-course/assets/og-card.png" />
  <meta property="og:image:width" content="1200" />
  <meta property="og:image:height" content="627" />
  <meta name="twitter:card" content="summary_large_image" />
  <meta name="twitter:image" content="https://maneeshchaturvedi.github.io/problem-solving-course/assets/og-card.png" />
  <link rel="stylesheet" href="assets/style.css" />
  <script src="assets/videos.js"></script>
  <script data-goatcounter="https://maneeshchaturvedi.goatcounter.com/count" async src="//gc.zgo.at/count.js"></script>
</head>
<body>
{render_header(active_nav)}
{body}
<script src="assets/app.js"></script>
</body>
</html>
"""


def build_code_index() -> tuple[list[dict], set[str], dict[str, int]]:
    files = []
    valid_paths: set[str] = set()
    counts_by_day: dict[str, int] = {}
    for p in sorted(CODE_DIR.rglob("*.java")):
        rel = p.relative_to(REPO).as_posix()
        day = p.parent.name
        text = p.read_text(encoding="utf-8")
        # Extract first /** ... */ summary if present
        m = re.search(r"/\*\*\s*(.*?)\s*\*/", text, re.S)
        summary = ""
        if m:
            summary = re.sub(r"\s*\*?\s*\n\s*\*?\s*", " ", m.group(1)).strip()[:140]
        files.append({
            "path": rel,
            "name": p.name,
            "day": day,
            "lines": text.count("\n") + 1,
            "summary": summary,
            "code": text,
        })
        valid_paths.add(rel)
        counts_by_day[day] = counts_by_day.get(day, 0) + 1
    return files, valid_paths, counts_by_day


def build_index_page(counts_by_day: dict[str, int], total_code: int) -> str:
    day_cards = []
    app_cards = []
    for slug, label, title, desc, thumb, code_folder in CHAPTER_META:
        if slug.startswith("day-"):
            n_files = counts_by_day.get(code_folder or "", 0)
            day_cards.append(f"""
      <a class="day-card" href="{slug}.html" data-chapter-slug="{slug}">
        <div class="day-card-thumb">
          <img src="{thumb}" alt="{html.escape(label + ' — ' + title)}" loading="lazy" />
          <span class="day-done-badge">✓ DONE</span>
        </div>
        <div class="day-card-body">
          <div class="day-card-meta"><span>{label.upper()}</span><span>{n_files} JAVA FILES</span></div>
          <div class="day-card-title">{html.escape(title)}</div>
          <div class="day-card-desc">{html.escape(desc)}</div>
          <div class="day-card-foot"><span>Read chapter →</span><span>code/{code_folder}/</span></div>
        </div>
      </a>""")
        else:
            app_cards.append(f"""
      <a class="appendix-card" href="{slug}.html">
        <span class="appendix-tag">{label.upper()}</span>
        <div class="appendix-title">{html.escape(title)}</div>
        <div class="appendix-desc">{html.escape(desc)}</div>
      </a>""")

    body = f"""
<main class="container">
  <section class="hero">
    <span class="hero-kicker">COMPLETE 10-DAY COURSE · BOOK + VIDEO + {total_code} JAVA SOLUTIONS</span>
    <h1>Practical Problem Solving in <span class="gradient-text">Java</span></h1>
    <p class="hero-sub">
      Data structures, algorithms, invariants, and real product-flavoured interview problems — packaged as an interactive web textbook, downloadable PDF &amp; EPUB, and {total_code} standalone runnable Java files.
    </p>
    <div class="hero-cta-row">
      <a class="btn-primary" href="day-01.html">Start Day 1 →</a>
      <a class="btn-secondary" href="code.html">☕ Browse {total_code} Java Solutions</a>
      <a id="hero-playlist-btn" class="btn-secondary" href="#" target="_blank" rel="noopener" style="display:none">▶ Watch YouTube Playlist</a>
      <a class="btn-secondary" href="downloads/problem-solving-with-java.pdf" target="_blank">📄 Download PDF</a>
      <a class="btn-secondary" href="downloads/problem-solving-with-java.epub">📘 EPUB</a>
    </div>
    <div class="stats-row">
      <div class="stat-card"><div class="stat-num">10 Days</div><div class="stat-label">+ 3 Quick-Reference Appendices</div></div>
      <div class="stat-card"><div class="stat-num">{total_code}</div><div class="stat-label">Runnable Java 21 Programs</div></div>
      <div class="stat-card"><div class="stat-num">179</div><div class="stat-label">Interactive Hints &amp; Solutions</div></div>
      <div class="stat-card"><div class="stat-num">11 Videos</div><div class="stat-label">Companion 1080p Course Lessons</div></div>
    </div>
  </section>

  <section class="progress-banner" aria-label="Study progress">
    <div>
      <div style="font-weight:800;font-size:15px">Your 10-Day Study Progress</div>
      <div id="home-progress-text" style="font-size:13.5px;color:var(--text-muted)">0 / 10 Days completed (0%)</div>
    </div>
    <div class="progress-track"><div id="home-progress-fill" class="progress-fill"></div></div>
  </section>

  <div class="section-head">
    <h2>10-Day Curriculum</h2>
    <p>Each day combines first-principles theory, hand-traced examples, practice hints, and runnable Java code.</p>
  </div>
  <section class="syllabus-grid">
    {"".join(day_cards)}
  </section>

  <div class="section-head">
    <h2>Reference Appendices</h2>
    <p>Bookmark these for the evening before your interview.</p>
  </div>
  <section class="appendix-grid">
    {"".join(app_cards)}
  </section>
</main>
"""
    return wrap_page(
        "Home",
        "A 10-Day Course in Problem Solving with Java — interactive textbook, 143 runnable Java files, PDF/EPUB, and companion video series.",
        body,
        "home",
    )


def build_code_page(total_code: int) -> str:
    body = f"""
<main class="container" style="max-width:1380px">
  <div class="section-head" style="margin-top:8px">
    <div>
      <h1 style="margin:0 0 6px;font-size:32px;letter-spacing:-0.03em">Java Code Explorer</h1>
      <p>Browse, filter, and copy all {total_code} standalone Java solutions. Every file runs directly with <code>java code/dayXX/File.java</code> (JDK 17+).</p>
    </div>
  </div>
  <div id="code-explorer" class="code-explorer">
    <div class="code-list-panel">
      <input id="code-filter-input" class="code-filter-input" type="search" placeholder="Filter by class or topic…" />
      <div id="day-chips" class="filter-chips"></div>
      <div id="code-file-list" class="code-file-list"></div>
    </div>
    <div class="code-viewer-panel">
      <div class="code-viewer-head">
        <div>
          <div id="viewer-filename" style="font-family:var(--font-mono);font-size:16px;font-weight:800;color:var(--cyan)">Loading…</div>
          <div id="viewer-desc" style="font-size:13.5px;color:var(--text-muted);margin-top:3px"></div>
        </div>
        <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap">
          <code id="viewer-runcmd" style="font-family:var(--font-mono);font-size:12.5px;padding:6px 10px;border-radius:8px;background:var(--bg-subtle);border:1px solid var(--border);color:var(--emerald)"></code>
          <button id="viewer-copy-btn" class="btn-secondary" type="button" style="padding:7px 14px;font-size:13px">Copy Java</button>
        </div>
      </div>
      <pre id="viewer-pre" class="code-viewer-pre"><code>Select a file from the left panel…</code></pre>
    </div>
  </div>
</main>
"""
    return wrap_page(
        "Code Explorer",
        f"Browse all {total_code} standalone runnable Java solutions from the 10-day coding interview course.",
        body,
        "code",
    )


def main() -> None:
    if len(sys.argv) < 2:
        default_md = REPO.parent / "book" / "build" / "book.md"
        if not default_md.exists():
            raise SystemExit("Usage: python3 scripts/build_site.py /path/to/book/build/book.md")
        book_path = default_md
    else:
        book_path = Path(sys.argv[1]).resolve()

    md_text = book_path.read_text(encoding="utf-8")
    chunks = split_book(md_text)
    if len(chunks) != len(CHAPTER_META):
        raise SystemExit(f"Expected {len(CHAPTER_META)} chapters in book.md, found {len(chunks)}")

    code_files, valid_code_paths, counts_by_day = build_code_index()
    ASSETS.mkdir(parents=True, exist_ok=True)
    (ASSETS / "code-index.json").write_text(json.dumps(code_files, ensure_ascii=False), encoding="utf-8")

    search_index: list[dict] = []

    for idx, ((slug, label, title, desc, thumb, code_folder), md_chunk) in enumerate(zip(CHAPTER_META, chunks)):
        print(f"Building {slug}.html ({len(md_chunk):,} chars)...")
        raw_html = pandoc_to_html(md_chunk)
        body_html = linkify_code_refs(raw_html, valid_code_paths)
        toc_html, chapter_search = extract_toc_and_search(slug, label, title, body_html)
        search_index.extend(chapter_search)

        video_banner = ""
        if thumb:
            code_btn = (
                f'<a class="pill-btn secondary" href="code.html?day={code_folder}">☕ Browse {counts_by_day.get(code_folder, 0)} {label} Java Files</a>'
                if code_folder else ""
            )
            video_banner = f"""
      <div id="video-companion" class="video-companion" data-slug="{slug}">
        <img src="{thumb}" alt="{html.escape(label)} Video Companion" />
        <div>
          <div class="video-companion-kicker">COMPANION VIDEO &amp; CODE · {label.upper()}</div>
          <div class="video-companion-title">{html.escape(title)}</div>
          <div style="font-size:13.5px;color:var(--text-muted)">{html.escape(desc)}</div>
          <div class="video-companion-actions">
            {code_btn}
          </div>
        </div>
      </div>"""

        prev_card = "<div></div>"
        if idx > 0:
            ps, pl, pt, *_ = CHAPTER_META[idx - 1]
            prev_card = f'<a class="pager-card prev" href="{ps}.html"><span class="pager-dir">← PREVIOUS</span><span class="pager-title">{pl} · {html.escape(pt)}</span></a>'

        next_card = "<div></div>"
        if idx + 1 < len(CHAPTER_META):
            ns, nl, nt, *_ = CHAPTER_META[idx + 1]
            next_card = f'<a class="pager-card next" href="{ns}.html"><span class="pager-dir">NEXT →</span><span class="pager-title">{nl} · {html.escape(nt)}</span></a>'

        page_body = f"""
<div class="docs-layout">
  {render_sidebar(slug)}
  <article class="article-wrap">
    {video_banner}
    <div class="prose">
      {body_html}
    </div>
    <footer class="chapter-footer">
      <button id="complete-toggle" class="complete-toggle" type="button" data-slug="{slug}">Mark chapter complete</button>
      <div class="pager-grid">{prev_card}{next_card}</div>
    </footer>
  </article>
  <aside class="toc-rail" aria-label="On this page">
    <div class="toc-title">On this page</div>
    <ul class="toc-list">{toc_html}</ul>
  </aside>
</div>
"""
        out_html = wrap_page(f"{label} — {title}", desc, page_body, "chapters")
        (DOCS / f"{slug}.html").write_text(out_html, encoding="utf-8")

    # Add Java files to global Cmd+K search index
    for f in code_files:
        search_index.append({
            "kind": "code",
            "title": f["name"],
            "tag": f"JAVA · {f['day'].upper()}",
            "url": f"code.html?file={f['path']}",
            "text": f["summary"],
        })

    (ASSETS / "search-index.json").write_text(json.dumps(search_index, ensure_ascii=False), encoding="utf-8")
    (DOCS / "index.html").write_text(build_index_page(counts_by_day, len(code_files)), encoding="utf-8")
    (DOCS / "code.html").write_text(build_code_page(len(code_files)), encoding="utf-8")

    print(f"Done! Built 15 HTML pages, {len(search_index)} search entries, and {len(code_files)} indexed Java files in {DOCS}")


if __name__ == "__main__":
    main()
