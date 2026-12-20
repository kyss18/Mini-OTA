// Minimal Java source reader: enough to pull Spring controllers, DTO fields,
// enums and annotations out of this codebase without compiling it.
import fs from "node:fs";
import path from "node:path";

/** Replace comments with spaces (keeping newlines) so offsets/line numbers stay valid. */
export function stripComments(src) {
  let out = "";
  let i = 0;
  const n = src.length;
  while (i < n) {
    const c = src[i];
    const d = src[i + 1];
    if (c === '"' && src.startsWith('"""', i)) {
      const end = src.indexOf('"""', i + 3);
      const stop = end === -1 ? n : end + 3;
      out += src.slice(i, stop);
      i = stop;
    } else if (c === '"' || c === "'") {
      let j = i + 1;
      while (j < n && src[j] !== c) j += src[j] === "\\" ? 2 : 1;
      out += src.slice(i, j + 1);
      i = j + 1;
    } else if (c === "/" && d === "/") {
      while (i < n && src[i] !== "\n") { out += " "; i++; }
    } else if (c === "/" && d === "*") {
      const end = src.indexOf("*/", i + 2);
      const stop = end === -1 ? n : end + 2;
      out += src.slice(i, stop).replace(/[^\n]/g, " ");
      i = stop;
    } else {
      out += c;
      i++;
    }
  }
  return out;
}

/** Index of the char after the bracket that closes the one at `start`. Skips string literals. */
export function skipBalanced(s, start, open = "(", close = ")") {
  let depth = 0;
  for (let i = start; i < s.length; i++) {
    const c = s[i];
    if (c === '"' || c === "'") {
      let j = i + 1;
      while (j < s.length && s[j] !== c) j += s[j] === "\\" ? 2 : 1;
      i = j;
      continue;
    }
    if (c === open) depth++;
    else if (c === close) {
      depth--;
      if (depth === 0) return i + 1;
    }
  }
  return s.length;
}

/** Split on commas that are not nested in (), <>, {}, [] or strings. */
export function splitTopLevel(s, sep = ",") {
  const parts = [];
  let depth = 0;
  let cur = "";
  for (let i = 0; i < s.length; i++) {
    const c = s[i];
    if (c === '"' || c === "'") {
      let j = i + 1;
      while (j < s.length && s[j] !== c) j += s[j] === "\\" ? 2 : 1;
      cur += s.slice(i, j + 1);
      i = j;
      continue;
    }
    if ("(<{[".includes(c)) depth++;
    else if (")>}]".includes(c)) depth--;
    if (c === sep && depth === 0) { parts.push(cur.trim()); cur = ""; }
    else cur += c;
  }
  if (cur.trim()) parts.push(cur.trim());
  return parts;
}

const lineAt = (s, idx) => s.slice(0, idx).split("\n").length;

/** Parse "@Name(args)" at position i. Returns {name, args, end}. */
function readAnnotation(s, i) {
  const m = /^@([\w.]+)\s*/.exec(s.slice(i, i + 200));
  const name = m[1].split(".").pop();
  let j = i + m[0].length;
  let args = null;
  if (s[j] === "(") {
    const end = skipBalanced(s, j);
    args = s.slice(j + 1, end - 1).trim();
    j = end;
  }
  return { name, args, end: j };
}

/** Read the args of an annotation into {positional: [...], named: {k: rawValue}}. */
export function annotationArgs(args) {
  const out = { positional: [], named: {} };
  if (!args) return out;
  for (const part of splitTopLevel(args)) {
    const m = /^(\w+)\s*=\s*([\s\S]+)$/.exec(part);
    if (m && !part.startsWith('"')) out.named[m[1]] = m[2].trim();
    else out.positional.push(part);
  }
  return out;
}

/** All string literals in a raw annotation value (handles "x", {"a","b"}). */
export function strings(raw) {
  if (!raw) return [];
  return [...raw.matchAll(/"((?:[^"\\]|\\.)*)"/g)].map((m) => m[1]);
}

/**
 * Walk a type body (class/record/enum/interface) at brace depth 1 and return
 * members: methods (with annotations + params) and fields.
 */
function readMembers(clean, bodyStart, bodyEnd) {
  const members = [];
  let pending = [];
  let i = bodyStart;
  let stmtStart = i;
  while (i < bodyEnd) {
    const c = clean[i];
    if (/\s/.test(c)) { i++; continue; }
    if (c === '"' || c === "'") {
      let j = i + 1;
      while (j < bodyEnd && clean[j] !== c) j += clean[j] === "\\" ? 2 : 1;
      i = j + 1;
      continue;
    }
    if (c === "@" && !clean.startsWith("@interface", i)) {
      if (!pending.length) stmtStart = i;
      const a = readAnnotation(clean, i);
      pending.push(a);
      i = a.end;
      continue;
    }
    if (c === "{") {
      // Nested type or initializer block: skip it.
      i = skipBalanced(clean, i, "{", "}");
      pending = [];
      continue;
    }
    // Read a declaration up to the first '(' , ';', '=' or '{'.
    if (!pending.length) stmtStart = i;
    let j = i;
    while (j < bodyEnd && !"(;={".includes(clean[j])) j++;
    const head = clean.slice(i, j).trim().replace(/\s+/g, " ");
    const stop = clean[j];
    if (/\b(class|enum|record|interface)\b/.test(head)) {
      // nested type: skip to its body and over it (indexed separately)
      let k = j;
      while (k < bodyEnd && clean[k] !== "{") k++;
      i = skipBalanced(clean, k, "{", "}");
      pending = [];
      continue;
    }
    if (stop === "(") {
      const pEnd = skipBalanced(clean, j);
      const params = clean.slice(j + 1, pEnd - 1);
      const words = head.split(" ");
      const name = words.pop();
      const returnType = words.filter((w) => !/^(public|protected|private|static|final|abstract|synchronized|default)$/.test(w)).join(" ");
      members.push({ kind: "method", name, returnType, params, annotations: pending, line: lineAt(clean, stmtStart), start: stmtStart });
      // skip throws ... and body or ';'
      let k = pEnd;
      while (k < bodyEnd && clean[k] !== "{" && clean[k] !== ";") k++;
      i = clean[k] === "{" ? skipBalanced(clean, k, "{", "}") : k + 1;
      pending = [];
      continue;
    }
    // field: head = "[modifiers] Type name"
    const isStatic = /\bstatic\b/.test(head);
    const words = head.split(" ").filter((w) => !/^(public|protected|private|static|final|transient|volatile)$/.test(w));
    if (words.length >= 2 && !isStatic) {
      const name = words.pop();
      members.push({ kind: "field", name, type: words.join(" "), annotations: pending, line: lineAt(clean, stmtStart), start: stmtStart });
    }
    // skip to end of statement
    let k = j;
    while (k < bodyEnd && clean[k] !== ";") {
      if (clean[k] === "{" || clean[k] === "(") k = skipBalanced(clean, k, clean[k], clean[k] === "{" ? "}" : ")");
      else k++;
    }
    i = k + 1;
    pending = [];
  }
  return members;
}

/** Comment lines directly above `line` in the original source. */
export function commentAbove(original, line) {
  const lines = original.split("\n");
  const out = [];
  for (let i = line - 2; i >= 0; i--) {
    const t = lines[i].trim();
    if (t.startsWith("//")) out.unshift(t.replace(/^\/\/\s?/, ""));
    else if (t.startsWith("*") || t.startsWith("/*") || t.endsWith("*/")) out.unshift(t.replace(/^\/?\*+\/?\s?|\*\/$/g, "").trim());
    else if (t.startsWith("@") || t === "") { if (out.length) break; else continue; }
    else break;
  }
  return out.filter(Boolean).join(" ");
}

/** Parse every top-level and nested type declared in one file. */
export function parseFile(file, root) {
  const original = fs.readFileSync(file, "utf8");
  const clean = stripComments(original);
  const pkg = (/^\s*package\s+([\w.]+)\s*;/m.exec(clean) || [])[1] || "";
  const imports = [...clean.matchAll(/^\s*import\s+(static\s+)?([\w.]+(?:\.\*)?)\s*;/gm)].map((m) => m[2]);
  const types = [];
  const re = /\b(class|enum|record|interface)\s+(\w+)/g;
  let m;
  while ((m = re.exec(clean))) {
    const kind = m[1];
    const name = m[2];
    if (kind === "interface" && clean[m.index - 1] === "@") continue; // @interface annotation type
    // annotations before the declaration (walk back over modifiers/annotations)
    // Annotations before the declaration: scan forward from the last ';'.
    let declStart = m.index;
    let annotations = [];
    {
      let q = clean.lastIndexOf(";", m.index) + 1;
      while (q < m.index) {
        const ch = clean[q];
        if (/\s/.test(ch)) { q++; continue; }
        if (ch === "@") {
          const a = readAnnotation(clean, q);
          if (!annotations.length) declStart = q;
          annotations.push(a);
          q = a.end;
          continue;
        }
        const w = /^\w+/.exec(clean.slice(q, q + 40));
        if (w && /^(public|protected|private|static|final|abstract|sealed)$/.test(w[0])) { q += w[0].length; continue; }
        annotations = [];
        declStart = m.index;
        q += w ? w[0].length : 1;
      }
    }
    let k = re.lastIndex;
    let recordComponents = null;
    if (kind === "record") {
      while (clean[k] !== "(") k++;
      const end = skipBalanced(clean, k);
      recordComponents = clean.slice(k + 1, end - 1);
      k = end;
    }
    const headerEnd = clean.indexOf("{", k);
    if (headerEnd === -1) continue;
    const header = clean.slice(k, headerEnd);
    const ext = (/\bextends\s+([\w.<>, ]+?)(?:\s+implements|\s*$)/.exec(header) || [])[1];
    const bodyEnd = skipBalanced(clean, headerEnd, "{", "}") - 1;
    const t = {
      kind, name, pkg, file: path.relative(root, file), imports, annotations,
      extends: ext ? ext.replace(/<.*$/, "").trim() : null,
      line: lineAt(clean, declStart),
      comment: commentAbove(original, lineAt(clean, declStart)),
      original, clean, bodyStart: headerEnd + 1, bodyEnd,
    };
    if (kind === "enum") {
      // constants: up to first ';' at depth 0 of the body
      let body = clean.slice(headerEnd + 1, bodyEnd);
      let depth = 0, cut = body.length;
      for (let q = 0; q < body.length; q++) {
        if ("({".includes(body[q])) depth++;
        else if (")}".includes(body[q])) depth--;
        else if (body[q] === ";" && depth === 0) { cut = q; break; }
      }
      t.constants = splitTopLevel(body.slice(0, cut)).map((x) => (/^(?:@\w+\s*)*(\w+)/.exec(x) || [])[1]).filter(Boolean);
    }
    t.members = readMembers(clean, headerEnd + 1, bodyEnd);
    if (recordComponents !== null) {
      for (const p of splitTopLevel(recordComponents)) {
        const fp = parseParam(p);
        if (fp) t.members.unshift({ kind: "field", name: fp.name, type: fp.type, annotations: fp.annotations, line: t.line });
      }
    }
    types.push(t);
  }
  return types;
}

/** "@RequestParam(value="x") Long x" -> {annotations, type, name} */
export function parseParam(p) {
  const annotations = [];
  let i = 0;
  const s = p.trim();
  while (i < s.length) {
    while (/\s/.test(s[i])) i++;
    if (s[i] !== "@") break;
    const a = readAnnotation(s, i);
    annotations.push(a);
    i = a.end;
  }
  const rest = s.slice(i).replace(/\bfinal\s+/, "").trim();
  const m = /^([\s\S]+?)\s+(\w+)$/.exec(rest);
  if (!m) return null;
  return { annotations, type: m[1].replace(/\s+/g, ""), name: m[2] };
}

export function walkJava(dir) {
  const out = [];
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) out.push(...walkJava(p));
    else if (e.name.endsWith(".java")) out.push(p);
  }
  return out;
}
