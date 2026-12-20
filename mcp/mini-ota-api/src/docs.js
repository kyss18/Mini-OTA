// Loads docs/api/*.md (per-endpoint sections) and docs/modules/**.md (business specs).
import fs from "node:fs";
import path from "node:path";

/** Normalize a path for matching: drop trailing slash, collapse {vars}. */
export function normPath(p) {
  return ("/" + p).replace(/\/+/g, "/").replace(/\/$/, "").replace(/\{[^}]*\}/g, "{}").toLowerCase() || "/";
}

function walkMd(dir) {
  if (!fs.existsSync(dir)) return [];
  const out = [];
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) out.push(...walkMd(p));
    else if (e.name.endsWith(".md")) out.push(p);
  }
  return out;
}

/** Split markdown into sections by heading. */
export function sections(text) {
  const lines = text.split("\n");
  const out = [];
  let cur = { level: 0, heading: "", start: 1, lines: [] };
  let fence = false;
  lines.forEach((l, i) => {
    if (/^\s*```/.test(l)) fence = !fence;
    const h = !fence && /^(#{1,6})\s+(.*)$/.exec(l);
    if (h) {
      out.push(cur);
      cur = { level: h[1].length, heading: h[2].trim(), start: i + 1, lines: [] };
    }
    cur.lines.push(l);
  });
  out.push(cur);
  return out.map((s) => ({ ...s, text: s.lines.join("\n").trim() })).filter((s) => s.text);
}

const EP_HEADING = /`?\b(GET|POST|PUT|DELETE|PATCH)\s+(\/[\w{][^\s`]*)`?/;

export function loadDocs(root) {
  const docsDir = path.join(root, "docs");
  const files = walkMd(docsDir).map((f) => {
    const text = fs.readFileSync(f, "utf8");
    return { file: path.relative(root, f), text, sections: sections(text) };
  });
  const endpointMap = new Map();
  for (const f of files) {
    if (!f.file.startsWith("docs/api/")) continue;
    for (const s of f.sections) {
      const m = s.level >= 2 && EP_HEADING.exec(s.heading);
      if (!m) continue;
      const key = `${m[1]} ${normPath(m[2])}`;
      if (!endpointMap.has(key)) endpointMap.set(key, { file: f.file, line: s.start, heading: s.heading, text: s.text });
    }
  }
  return {
    files,
    endpointMap,
    endpoint(method, p) {
      return endpointMap.get(`${method} ${normPath(p)}`) || null;
    },
    /** Intro of docs/api/<Controller>.md (everything before the first endpoint heading). */
    controllerIntro(controller) {
      const f = files.find((x) => x.file === `docs/api/${controller}.md`);
      if (!f) return null;
      const idx = f.sections.findIndex((s) => s.level >= 2 && EP_HEADING.test(s.heading));
      const pre = (idx === -1 ? f.sections : f.sections.slice(0, idx)).map((s) => s.text).join("\n\n");
      // also shared non-endpoint sections after endpoints (e.g. "Validation errors")
      const post = idx === -1 ? [] : f.sections.slice(idx).filter((s) => s.level === 2 && !EP_HEADING.test(s.heading)).map((s) => s.text);
      return { file: f.file, text: [pre, ...post].filter(Boolean).join("\n\n") };
    },
    search(query, limit = 8) {
      const terms = query.toLowerCase().split(/\s+/).filter(Boolean);
      const hits = [];
      for (const f of files) for (const s of f.sections) {
        const hay = (f.file + " " + s.heading + " " + s.text).toLowerCase();
        let score = 0;
        for (const t of terms) {
          const c = hay.split(t).length - 1;
          if (!c) { score = 0; break; }
          score += c + (s.heading.toLowerCase().includes(t) ? 5 : 0) + (f.file.toLowerCase().includes(t) ? 3 : 0);
        }
        if (score) hits.push({ file: f.file, line: s.start, heading: s.heading || "(top)", score, text: s.text });
      }
      return hits.sort((a, b) => b.score - a.score).slice(0, limit);
    },
  };
}
