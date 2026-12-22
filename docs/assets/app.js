/* ==========================================================================
   Companion Site Interactivity:
   Theme Toggle · Progress Tracker · Copy Code · Scrollspy · Cmd+K Search
   ========================================================================== */
(() => {
  const THEME_KEY = "psjava_theme";
  const DONE_KEY = "psjava_done_days";

  /* 1. Theme Toggle ------------------------------------------------------- */
  const applyTheme = (t) => {
    document.documentElement.setAttribute("data-theme", t);
    const btn = document.getElementById("theme-toggle");
    if (btn) btn.textContent = t === "light" ? "🌙" : "☀️";
  };
  const savedTheme = localStorage.getItem(THEME_KEY) || "dark";
  applyTheme(savedTheme);

  document.addEventListener("click", (e) => {
    const btn = e.target.closest("#theme-toggle");
    if (!btn) return;
    const next = document.documentElement.getAttribute("data-theme") === "light" ? "dark" : "light";
    localStorage.setItem(THEME_KEY, next);
    applyTheme(next);
  });

  /* 2. Mobile Sidebar Drawer ---------------------------------------------- */
  document.addEventListener("click", (e) => {
    const toggle = e.target.closest("#mobile-menu-btn");
    const sb = document.querySelector(".sidebar");
    if (toggle && sb) {
      sb.classList.toggle("open");
    } else if (sb && sb.classList.contains("open") && !e.target.closest(".sidebar")) {
      sb.classList.remove("open");
    }
  });

  /* 3. Course Progress Tracker (localStorage) ----------------------------- */
  const getDoneSet = () => {
    try { return new Set(JSON.parse(localStorage.getItem(DONE_KEY) || "[]")); }
    catch { return new Set(); }
  };
  const saveDoneSet = (set) => localStorage.setItem(DONE_KEY, JSON.stringify([...set]));

  const syncProgressUI = () => {
    const done = getDoneSet();
    document.querySelectorAll("[data-chapter-slug]").forEach((el) => {
      const slug = el.getAttribute("data-chapter-slug");
      el.classList.toggle("is-done", done.has(slug));
    });
    const toggleBtn = document.getElementById("complete-toggle");
    if (toggleBtn) {
      const slug = toggleBtn.getAttribute("data-slug");
      const isDone = done.has(slug);
      toggleBtn.classList.toggle("is-done", isDone);
      toggleBtn.textContent = isDone ? "✓ Completed — Click to undo" : "Mark chapter complete";
    }
    const dayCount = [...done].filter((s) => s.startsWith("day-")).length;
    const pct = Math.round((dayCount / 10) * 100);
    const bar = document.getElementById("home-progress-fill");
    const txt = document.getElementById("home-progress-text");
    if (bar) bar.style.width = `${pct}%`;
    if (txt) txt.textContent = `${dayCount} / 10 Days completed (${pct}%)`;
  };

  document.addEventListener("click", (e) => {
    const btn = e.target.closest("#complete-toggle");
    if (!btn) return;
    const slug = btn.getAttribute("data-slug");
    const done = getDoneSet();
    if (done.has(slug)) done.delete(slug); else done.add(slug);
    saveDoneSet(done);
    syncProgressUI();
  });

  /* 4. Copy Buttons on Code Blocks ---------------------------------------- */
  const enhanceCodeBlocks = () => {
    document.querySelectorAll(".prose div.sourceCode, .prose > pre").forEach((block) => {
      if (block.querySelector(".copy-code-btn")) return;
      const btn = document.createElement("button");
      btn.className = "copy-code-btn";
      btn.type = "button";
      btn.textContent = "Copy";
      btn.addEventListener("click", async () => {
        const code = block.querySelector("code") ? block.querySelector("code").innerText : block.innerText;
        try {
          await navigator.clipboard.writeText(code);
          btn.textContent = "Copied ✓";
          btn.classList.add("copied");
          setTimeout(() => { btn.textContent = "Copy"; btn.classList.remove("copied"); }, 1600);
        } catch {
          btn.textContent = "Copy failed";
        }
      });
      block.appendChild(btn);
    });
  };

  /* 5. Video Companion Hydration ------------------------------------------ */
  const hydrateVideos = () => {
    const cfg = window.COURSE_VIDEOS || {};
    const heroPlaylist = document.getElementById("hero-playlist-btn");
    if (heroPlaylist && cfg.playlistUrl) {
      heroPlaylist.href = cfg.playlistUrl;
      heroPlaylist.style.display = "inline-flex";
    }
    const box = document.getElementById("video-companion");
    if (!box) return;
    const slug = box.getAttribute("data-slug");
    const info = cfg.chapters && cfg.chapters[slug];
    if (!info) return;
    const actions = box.querySelector(".video-companion-actions");
    if (!actions) return;
    if (info.url) {
      const a = document.createElement("a");
      a.className = "pill-btn";
      a.href = info.url;
      a.target = "_blank";
      a.rel = "noopener";
      a.textContent = "▶ Watch Video Lesson";
      actions.prepend(a);
    } else if (cfg.playlistUrl) {
      const a = document.createElement("a");
      a.className = "pill-btn";
      a.href = cfg.playlistUrl;
      a.target = "_blank";
      a.rel = "noopener";
      a.textContent = "▶ Watch on YouTube Playlist";
      actions.prepend(a);
    }
    if (info.url2) {
      const a2 = document.createElement("a");
      a2.className = "pill-btn";
      a2.href = info.url2;
      a2.target = "_blank";
      a2.rel = "noopener";
      a2.textContent = "▶ Watch Ep 1.2";
      actions.appendChild(a2);
    }
  };

  /* 6. Right-Rail TOC Scrollspy ------------------------------------------- */
  const initScrollspy = () => {
    const links = [...document.querySelectorAll(".toc-list a")];
    if (!links.length) return;
    const map = new Map();
    links.forEach((a) => {
      const id = decodeURIComponent(a.getAttribute("href").slice(1));
      const target = document.getElementById(id);
      if (target) map.set(target, a);
    });
    const obs = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            links.forEach((l) => l.classList.remove("active"));
            const active = map.get(entry.target);
            if (active) active.classList.add("active");
          }
        });
      },
      { rootMargin: "-80px 0px -70% 0px", threshold: 0 }
    );
    map.forEach((_, el) => obs.observe(el));
  };

  /* 7. Instant Search Modal (Cmd+K / Ctrl+K) ------------------------------ */
  let searchIndex = null;
  let selectedIdx = 0;

  const loadIndex = async () => {
    if (searchIndex) return searchIndex;
    try {
      const res = await fetch("assets/search-index.json");
      searchIndex = await res.json();
    } catch {
      searchIndex = [];
    }
    return searchIndex;
  };

  const openSearch = async () => {
    const bd = document.getElementById("search-backdrop");
    const inp = document.getElementById("search-input");
    if (!bd || !inp) return;
    bd.classList.add("open");
    inp.value = "";
    inp.focus();
    await loadIndex();
    renderHits("");
  };

  const closeSearch = () => {
    const bd = document.getElementById("search-backdrop");
    if (bd) bd.classList.remove("open");
  };

  const renderHits = (q) => {
    const out = document.getElementById("search-results");
    if (!out || !searchIndex) return;
    const query = q.trim().toLowerCase();
    let hits;
    if (!query) {
      hits = searchIndex.filter((x) => x.kind === "chapter").slice(0, 12);
    } else {
      const tokens = query.split(/\s+/).filter(Boolean);
      hits = searchIndex
        .map((item) => {
          const hay = (item.title + " " + item.tag + " " + item.text).toLowerCase();
          if (!tokens.every((t) => hay.includes(t))) return null;
          let score = 0;
          if (item.title.toLowerCase().includes(query)) score += 10;
          if (item.kind === "chapter") score += 4;
          if (item.kind === "code") score += 2;
          return { item, score };
        })
        .filter(Boolean)
        .sort((a, b) => b.score - a.score)
        .slice(0, 18)
        .map((x) => x.item);
    }
    selectedIdx = 0;
    if (!hits.length) {
      out.innerHTML = `<div style="padding:20px;text-align:center;color:var(--text-muted)">No matches for "${q.replace(/</g, "&lt;")}"</div>`;
      return;
    }
    out.innerHTML = hits
      .map(
        (h, i) => `
        <a class="search-hit ${i === 0 ? "selected" : ""}" href="${h.url}">
          <div class="search-hit-top">
            <span>${h.title}</span>
            <span class="search-hit-tag">${h.tag}</span>
          </div>
          ${h.text ? `<div class="search-hit-snippet">${h.text}</div>` : ""}
        </a>`
      )
      .join("");
  };

  document.addEventListener("keydown", (e) => {
    if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === "k") {
      e.preventDefault();
      openSearch();
    } else if (e.key === "Escape") {
      closeSearch();
    }
    const bd = document.getElementById("search-backdrop");
    if (!bd || !bd.classList.contains("open")) return;
    const items = [...bd.querySelectorAll(".search-hit")];
    if (!items.length) return;
    if (e.key === "ArrowDown") {
      e.preventDefault();
      selectedIdx = (selectedIdx + 1) % items.length;
      items.forEach((el, i) => el.classList.toggle("selected", i === selectedIdx));
      items[selectedIdx].scrollIntoView({ block: "nearest" });
    } else if (e.key === "ArrowUp") {
      e.preventDefault();
      selectedIdx = (selectedIdx - 1 + items.length) % items.length;
      items.forEach((el, i) => el.classList.toggle("selected", i === selectedIdx));
      items[selectedIdx].scrollIntoView({ block: "nearest" });
    } else if (e.key === "Enter") {
      e.preventDefault();
      items[selectedIdx].click();
    }
  });

  document.addEventListener("click", (e) => {
    if (e.target.closest(".search-trigger")) openSearch();
    if (e.target.id === "search-backdrop") closeSearch();
  });

  document.addEventListener("input", (e) => {
    if (e.target.id === "search-input") renderHits(e.target.value);
  });

  /* 8. Code Explorer Page ------------------------------------------------- */
  const initCodeExplorer = async () => {
    const root = document.getElementById("code-explorer");
    if (!root) return;
    const res = await fetch("assets/code-index.json");
    const files = await res.json();
    let activeDay = "ALL";
    let activeFile = null;

    const params = new URLSearchParams(window.location.search);
    const initialFile = params.get("file");
    const initialDay = params.get("day");
    if (initialDay) activeDay = initialDay;

    const chipsEl = document.getElementById("day-chips");
    const listEl = document.getElementById("code-file-list");
    const searchEl = document.getElementById("code-filter-input");
    const titleEl = document.getElementById("viewer-filename");
    const descEl = document.getElementById("viewer-desc");
    const preEl = document.getElementById("viewer-pre");
    const copyBtn = document.getElementById("viewer-copy-btn");
    const runCmdEl = document.getElementById("viewer-runcmd");

    const days = ["ALL", ...new Set(files.map((f) => f.day))];
    chipsEl.innerHTML = days
      .map((d) => `<button class="chip ${d === activeDay ? "active" : ""}" data-day="${d}">${d}</button>`)
      .join("");

    const escapeHtml = (s) =>
      s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");

    const showFile = (f) => {
      activeFile = f;
      titleEl.textContent = f.path;
      descEl.textContent = f.summary || "Standalone runnable Java file";
      runCmdEl.textContent = `java ${f.path}`;
      preEl.innerHTML = `<code>${escapeHtml(f.code)}</code>`;
      listEl.querySelectorAll(".code-file-btn").forEach((b) =>
        b.classList.toggle("active", b.getAttribute("data-path") === f.path)
      );
      const url = new URL(window.location.href);
      url.searchParams.set("file", f.path);
      history.replaceState(null, "", url);
    };

    const renderList = () => {
      const q = (searchEl.value || "").trim().toLowerCase();
      const filtered = files.filter((f) => {
        if (activeDay !== "ALL" && f.day !== activeDay) return false;
        if (!q) return true;
        return (f.path + " " + f.summary).toLowerCase().includes(q);
      });
      listEl.innerHTML = filtered
        .map(
          (f) => `
          <button class="code-file-btn ${activeFile && activeFile.path === f.path ? "active" : ""}" data-path="${f.path}">
            <span class="code-file-name">${f.name}</span>
            <span class="code-file-sub">${f.day} · ${f.lines} lines${f.summary ? " · " + f.summary : ""}</span>
          </button>`
        )
        .join("");
      if (!activeFile && filtered.length) showFile(filtered[0]);
    };

    chipsEl.addEventListener("click", (e) => {
      const c = e.target.closest(".chip");
      if (!c) return;
      activeDay = c.getAttribute("data-day");
      chipsEl.querySelectorAll(".chip").forEach((el) => el.classList.toggle("active", el === c));
      renderList();
    });

    listEl.addEventListener("click", (e) => {
      const b = e.target.closest(".code-file-btn");
      if (!b) return;
      const f = files.find((x) => x.path === b.getAttribute("data-path"));
      if (f) showFile(f);
    });

    searchEl.addEventListener("input", renderList);

    copyBtn.addEventListener("click", async () => {
      if (!activeFile) return;
      await navigator.clipboard.writeText(activeFile.code);
      copyBtn.textContent = "Copied ✓";
      setTimeout(() => (copyBtn.textContent = "Copy Java"), 1500);
    });

    renderList();
    if (initialFile) {
      const found = files.find((x) => x.path === initialFile);
      if (found) showFile(found);
    }
  };

  /* 9. GoatCounter Custom Events (Downloads, Code Copies, Completions) ---- */
  const trackEvent = (path, title) => {
    if (window.goatcounter && typeof window.goatcounter.count === "function") {
      window.goatcounter.count({ path, title, event: true });
    }
  };

  document.addEventListener("click", (e) => {
    const dl = e.target.closest('a[href$=".pdf"], a[href$=".epub"]');
    if (dl) {
      const file = dl.getAttribute("href").split("/").pop();
      trackEvent(`download/${file}`, `Download: ${file}`);
      return;
    }
    const copyBtn = e.target.closest("#viewer-copy-btn");
    if (copyBtn) {
      const fname = document.getElementById("viewer-filename")?.textContent || "unknown";
      trackEvent(`code-copy/${fname}`, `Copy Java: ${fname}`);
      return;
    }
    const doneBtn = e.target.closest("#complete-toggle");
    if (doneBtn && doneBtn.classList.contains("is-done")) {
      const slug = doneBtn.getAttribute("data-slug");
      trackEvent(`chapter-done/${slug}`, `Completed: ${slug}`);
    }
  });

  window.addEventListener("DOMContentLoaded", () => {
    syncProgressUI();
    enhanceCodeBlocks();
    hydrateVideos();
    initScrollspy();
    initCodeExplorer();
  });
})();
