// Builds the endpoint catalog from the Spring Boot source + markdown docs.
import fs from "node:fs";
import path from "node:path";
import { parseFile, parseParam, splitTopLevel, annotationArgs, strings, walkJava, commentAbove } from "./java.js";
import { loadDocs, normPath } from "./docs.js";

const HTTP_ANNOS = { GetMapping: "GET", PostMapping: "POST", PutMapping: "PUT", DeleteMapping: "DELETE", PatchMapping: "PATCH", RequestMapping: null };
const SERVER_INJECTED = /^(HttpServletRequest|HttpServletResponse|HttpSession|Authentication|Principal|Jwt|JwtAuthenticationToken|Model|BindingResult|Locale|OAuth2AuthenticationToken|OAuth2User|RedirectAttributes|WebRequest)$/;

const wrapArr = (ts) => (/[|]/.test(ts.replace(/\/\*.*?\*\//g, "")) ? `(${ts})` : ts);

function joinPath(a, b) {
  const p = `/${a || ""}/${b || ""}`.replace(/\/+/g, "/");
  return p.length > 1 ? p.replace(/\/$/, "") : p;
}

function mappingPaths(anno) {
  if (!anno.args) return [""];
  const a = annotationArgs(anno.args);
  const raw = a.named.value ?? a.named.path ?? a.positional[0];
  const s = strings(raw);
  return s.length ? s : [""];
}

function mappingMethods(anno) {
  const fixed = HTTP_ANNOS[anno.name];
  if (fixed) return [fixed];
  const a = annotationArgs(anno.args);
  const ms = a.named.method ? [...a.named.method.matchAll(/RequestMethod\.(\w+)/g)].map((m) => m[1]) : [];
  return ms.length ? ms : ["ANY"];
}

// ---- Security: which paths are permitAll() in SecurityConfig ----
function loadSecurity(types) {
  const rules = [];
  for (const t of types) {
    if (!/requestMatchers/.test(t.clean) || t.kind !== "class") continue;
    const arrays = {};
    for (const m of t.clean.matchAll(/String\[\]\s+(\w+)\s*=\s*\{([^}]*)\}/g)) arrays[m[1]] = strings(m[2]);
    for (const m of t.clean.matchAll(/requestMatchers\(\s*(?:HttpMethod\.(\w+)\s*,\s*)?([^)]*?)\)\s*\.permitAll/g)) {
      const method = m[1] || "ANY";
      const pats = m[2].trim().split(/\s*,\s*/).flatMap((x) => (arrays[x] ? arrays[x] : strings(x)));
      for (const p of pats) rules.push({ method, pattern: p, source: t.file });
    }
  }
  return rules;
}

function antMatch(pattern, p) {
  const ps = pattern.split("/").filter(Boolean);
  const xs = p.split("/").filter(Boolean);
  const go = (i, j) => {
    if (i === ps.length) return j === xs.length;
    if (ps[i] === "**") return true;
    if (j >= xs.length) return false;
    const seg = ps[i];
    if (seg === "*" || seg === xs[j] || (seg.startsWith("{") && xs[j].startsWith("{"))) return go(i + 1, j + 1);
    if (seg.includes("*")) {
      const re = new RegExp("^" + seg.split("*").map((x) => x.replace(/[.+?^${}()|[\]\\]/g, "\\$&")).join("[^/]*") + "$");
      if (re.test(xs[j])) return go(i + 1, j + 1);
    }
    return false;
  };
  return go(0, 0);
}

// ---- Type resolution ----
const SCALARS = {
  String: "string", char: "string", Character: "string", UUID: "string",
  Long: "number", long: "number", Integer: "number", int: "number", Short: "number", short: "number", Byte: "number",
  Double: "number", double: "number", Float: "number", float: "number", BigDecimal: "number", BigInteger: "number",
  Boolean: "boolean", boolean: "boolean",
  LocalDate: 'string /* "YYYY-MM-DD" */', LocalDateTime: 'string /* "YYYY-MM-DDTHH:mm:ss" (no zone) */',
  Instant: 'string /* ISO-8601 UTC, e.g. "2026-01-31T08:30:00Z" */', OffsetDateTime: "string /* ISO-8601 */",
  ZonedDateTime: "string /* ISO-8601 */", LocalTime: 'string /* "HH:mm:ss" */', Date: "string /* ISO-8601 */",
  Object: "any", JsonNode: "any", Void: "null", void: "null",
  MultipartFile: "File /* multipart/form-data */", Resource: "Blob /* binary download */", byte: "number",
};
const COLLECTIONS = /^(List|Set|Collection|ArrayList|HashSet|LinkedHashSet|Iterable|Stream|SortedSet|TreeSet)$/;
const WRAPPERS = /^(ResponseEntity|Optional|CompletableFuture|HttpEntity|Callable|DeferredResult)$/;
const VALIDATION = /^(NotNull|NotBlank|NotEmpty|Size|Min|Max|Email|Pattern|Positive|PositiveOrZero|Negative|DecimalMin|DecimalMax|Future|FutureOrPresent|Past|PastOrPresent|Digits|AssertTrue|AssertFalse|Valid)$/;
const RELATION = /^(OneToMany|ManyToMany|ManyToOne|OneToOne)$/;

export function parseGeneric(t) {
  t = t.replace(/\s+/g, "").replace(/\.\.\.$/, "[]");
  if (t.endsWith("[]")) return { name: "Array", args: [parseGeneric(t.slice(0, -2))] };
  const lt = t.indexOf("<");
  if (lt === -1) return { name: t.split(".").pop().replace(/^\?(extends|super)?/, "") || "Object", args: [] };
  const name = t.slice(0, lt).split(".").pop();
  const inner = t.slice(lt + 1, t.lastIndexOf(">"));
  return { name, args: splitTopLevel(inner).map((x) => parseGeneric(x.replace(/^\?(extends|super)/, ""))) };
}

export class ApiIndex {
  constructor(root) {
    this.root = root;
    this.load();
  }

  load() {
    const srcDir = path.join(this.root, "src/main/java");
    if (!fs.existsSync(srcDir)) throw new Error(`No Java sources at ${srcDir}. Set MINI_OTA_ROOT to the backend repo.`);
    this.types = walkJava(srcDir).flatMap((f) => parseFile(f, this.root));
    this.byName = new Map();
    for (const t of this.types) {
      if (!this.byName.has(t.name)) this.byName.set(t.name, []);
      this.byName.get(t.name).push(t);
    }
    this.security = loadSecurity(this.types);
    this.docs = loadDocs(this.root);
    this.endpoints = this.buildEndpoints();
    this.loadedAt = new Date();
    this.mtime = this.sourceMtime();
  }

  sourceMtime() {
    let max = 0;
    const scan = (d) => {
      if (!fs.existsSync(d)) return;
      for (const e of fs.readdirSync(d, { withFileTypes: true })) {
        const p = path.join(d, e.name);
        if (e.isDirectory()) scan(p);
        else max = Math.max(max, fs.statSync(p).mtimeMs);
      }
    };
    scan(path.join(this.root, "src/main/java"));
    scan(path.join(this.root, "docs"));
    return max;
  }

  /** Re-parse when any source/doc file changed since last load (cheap mtime check). */
  refreshIfStale() {
    if (this.sourceMtime() > this.mtime) this.load();
  }

  resolveType(name, ctx) {
    const list = this.byName.get(name);
    if (!list) return null;
    if (list.length === 1 || !ctx) return list[0];
    const imp = ctx.imports.find((i) => i.endsWith("." + name));
    return list.find((t) => imp && `${t.pkg}.${t.name}` === imp) || list.find((t) => t.pkg === ctx.pkg) || list[0];
  }

  buildEndpoints() {
    const eps = [];
    for (const t of this.types) {
      const isCtl = t.annotations.some((a) => a.name === "RestController" || a.name === "Controller");
      if (!isCtl) continue;
      const restCtl = t.annotations.some((a) => a.name === "RestController");
      const base = t.annotations.find((a) => a.name === "RequestMapping");
      const basePaths = base ? mappingPaths(base) : [""];
      for (const m of t.members) {
        if (m.kind !== "method") continue;
        const map = m.annotations.find((a) => a.name in HTTP_ANNOS);
        if (!map) continue;
        const isBody = restCtl || m.annotations.some((a) => a.name === "ResponseBody") || /ResponseEntity/.test(m.returnType);
        for (const bp of basePaths) for (const mp of mappingPaths(map)) for (const method of mappingMethods(map)) {
          eps.push(this.buildEndpoint(t, m, method, joinPath(bp, mp), isBody));
        }
      }
    }
    eps.sort((a, b) => a.path.localeCompare(b.path) || a.method.localeCompare(b.method));
    eps.forEach((e, i) => (e.id = `${e.method} ${e.path}`));
    return eps;
  }

  buildEndpoint(ctl, m, method, p, isBody) {
    const anno = (n) => m.annotations.find((a) => a.name === n);
    const pre = anno("PreAuthorize");
    let preExpr = pre ? strings(pre.args).join(" ") || pre.args : null;
    if (preExpr && /^\w+$/.test(preExpr)) {
      // @PreAuthorize(SOME_CONSTANT) -> look up `static final String SOME_CONSTANT = "..."`
      const c = new RegExp(`\\bString\\s+${preExpr}\\s*=\\s*("(?:[^"\\\\]|\\\\.)*")`).exec(ctl.clean);
      if (c) preExpr = strings(c[1])[0];
    }
    const permissions = preExpr ? [...preExpr.matchAll(/'([A-Z0-9_:.-]+)'/g)].map((x) => x[1]) : [];
    const pub = this.security.filter((r) => (r.method === "ANY" || method === "ANY" || r.method === method) && antMatch(r.pattern, p));
    const params = { path: [], query: [], header: [], body: null, multipart: [], cookie: [] };
    let pageable = false, filter = false;
    for (const raw of splitTopLevel(m.params)) {
      const pp = parseParam(raw);
      if (!pp) continue;
      const an = Object.fromEntries(pp.annotations.map((a) => [a.name, a]));
      const nm = (a) => {
        const x = annotationArgs(a.args);
        return strings(x.named.value ?? x.named.name ?? x.positional[0])[0] || pp.name;
      };
      const required = (a, dflt = true) => {
        const x = annotationArgs(a.args);
        if (x.named.defaultValue) return false;
        return x.named.required ? x.named.required !== "false" : dflt;
      };
      const dv = (a) => strings(annotationArgs(a.args).named.defaultValue)[0];
      const g = parseGeneric(pp.type);
      if (an.PathVariable) params.path.push({ name: nm(an.PathVariable), type: pp.type });
      else if (an.RequestParam) params.query.push({ name: nm(an.RequestParam), type: pp.type, required: required(an.RequestParam), default: dv(an.RequestParam) });
      else if (an.RequestHeader) params.header.push({ name: nm(an.RequestHeader), type: pp.type, required: required(an.RequestHeader), default: dv(an.RequestHeader) });
      else if (an.CookieValue) params.cookie.push({ name: nm(an.CookieValue), type: pp.type, required: required(an.CookieValue) });
      else if (an.RequestBody) params.body = { type: pp.type, required: required(an.RequestBody), validated: !!(an.Valid || an.Validated) };
      else if (an.RequestPart) params.multipart.push({ name: nm(an.RequestPart), type: pp.type, required: required(an.RequestPart) });
      else if (an.Filter) filter = true;
      else if (g.name === "Pageable") pageable = true;
      else if (an.AuthenticationPrincipal || SERVER_INJECTED.test(g.name)) continue;
      else if (g.name === "MultipartFile" || (g.args[0] && g.args[0].name === "MultipartFile")) params.multipart.push({ name: pp.name, type: pp.type, required: true });
      else if (SCALARS[g.name] || this.byName.get(g.name)?.[0]?.kind === "enum") params.query.push({ name: pp.name, type: pp.type, required: false });
      else params.modelAttribute = { type: pp.type }; // bound from query/form fields
    }
    if (pageable) params.query.push(
      { name: "page", type: "Integer", required: false, note: "1-based (spring.data.web.pageable.one-indexed-parameters=true)" },
      { name: "size", type: "Integer", required: false },
      { name: "sort", type: "String", required: false, note: 'e.g. "name,asc"' });
    if (filter) params.query.push({ name: "filter", type: "String", required: false, note: "turkraft spring-filter syntax, e.g. name~'*abc*' and price>100" });

    let auth;
    if (permissions.length) auth = { mode: "permission", permissions, any: /hasAny/.test(preExpr), expression: preExpr };
    else if (preExpr && /^isAuthenticated\(\)$/.test(preExpr.trim())) auth = { mode: "token", expression: preExpr };
    else if (preExpr) auth = { mode: "expression", expression: preExpr };
    else if (pub.length) auth = { mode: "public" };
    else auth = { mode: "token" };
    if (pub.length) auth.permitAllBy = pub.map((r) => `${r.method === "ANY" ? "" : r.method + " "}${r.pattern}`);

    const summary = strings(anno("ApiMessage")?.args)[0] || null;
    const doc = this.docs.endpoint(method, p);
    const module = ctl.name.replace(/Controller$/, "");
    return {
      method, path: p, summary, module, controller: ctl.name, handler: m.name,
      source: `${ctl.file}:${m.line}`, returnType: m.returnType, isBody,
      auth, params, codeComment: commentAbove(ctl.original, m.line) || null,
      doc, ctx: ctl,
    };
  }

  find(method, p) {
    const want = normPath(p.split("?")[0]);
    const cands = this.endpoints.filter((e) => normPath(e.path) === want || antMatch(e.path.replace(/\{[^}]+\}/g, "*"), p.split("?")[0]));
    const m = (method || "").toUpperCase();
    return cands.filter((e) => !m || e.method === m || e.method === "ANY");
  }

  // ---- TypeScript rendering of Java types ----
  /** Returns {ts: "inline type expr", defs: Map(name -> interface text)} */
  toTs(javaType, ctx, defs = new Map(), depth = 0) {
    const g = typeof javaType === "string" ? parseGeneric(javaType) : javaType;
    const render = (g) => {
      if (WRAPPERS.test(g.name)) return g.args[0] ? render(g.args[0]) : "unknown";
      if (g.name === "Array" || COLLECTIONS.test(g.name)) return `${wrapArr(render(g.args[0] || { name: "Object", args: [] }))}[]`;
      if (/^(Map|HashMap|LinkedHashMap|TreeMap)$/.test(g.name)) return `Record<${render(g.args[0] || { name: "String", args: [] }).replace(/ \/\*.*\*\//, "")}, ${render(g.args[1] || { name: "Object", args: [] })}>`;
      if (g.name === "Page") return `{ content: ${wrapArr(render(g.args[0]))}[]; totalElements: number; totalPages: number; number: number; size: number }`;
      if (g.name === "?" || /^[A-Z]$/.test(g.name)) return "any";
      if (SCALARS[g.name]) return SCALARS[g.name];
      const t = this.resolveType(g.name, ctx);
      if (!t) return `any /* ${g.name} (not in this repo) */`;
      if (t.kind === "enum") return t.constants.map((c) => JSON.stringify(c)).join(" | ") || "string";
      this.defineInterface(t, defs, depth + 1);
      return t.name;
    };
    return { ts: render(g), defs };
  }

  defineInterface(t, defs, depth) {
    if (defs.has(t.name)) return;
    if (depth > 6 || defs.size > 40) { defs.set(t.name, `// ${t.name}: nested too deep; ask get_type("${t.name}")`); return; }
    defs.set(t.name, null); // placeholder for cycles
    const lines = [];
    const fields = this.collectFields(t);
    const classIgnore = t.annotations.find((a) => a.name === "JsonIgnoreProperties");
    const ignoredNames = new Set(classIgnore ? strings(classIgnore.args) : []);
    const isEntity = t.annotations.some((a) => a.name === "Entity");
    for (const { f, owner } of fields) {
      const an = Object.fromEntries(f.annotations.map((a) => [a.name, a]));
      if (an.JsonIgnore || ignoredNames.has(f.name)) continue;
      const jp = an.JsonProperty && strings(an.JsonProperty.args)[0];
      const access = an.JsonProperty && /WRITE_ONLY/.test(an.JsonProperty.args || "") ? "write-only" : an.JsonProperty && /READ_ONLY/.test(an.JsonProperty.args || "") ? "read-only" : null;
      const name = jp || f.name;
      let { ts } = this.toTs(f.type, owner, defs, depth);
      const fmt = an.JsonFormat && strings(annotationArgs(an.JsonFormat.args).named.pattern)[0];
      if (fmt && ts.startsWith("string")) ts = `string /* "${fmt}" (@JsonFormat) */`;
      const notes = [];
      const required = an.NotNull || an.NotBlank || an.NotEmpty;
      for (const a of f.annotations) {
        if (!VALIDATION.test(a.name) || a.name === "Valid") continue;
        const x = annotationArgs(a.args);
        const bits = Object.entries(x.named).filter(([k]) => k !== "message" && k !== "groups").map(([k, v]) => `${k}=${v}`);
        if (x.positional.length) bits.unshift(...x.positional);
        const msg = strings(x.named.message)[0];
        notes.push(`@${a.name}${bits.length ? `(${bits.join(", ")})` : ""}${msg ? ` → "${msg}"` : ""}`);
      }
      if (access) notes.push(access);
      const rel = f.annotations.find((a) => RELATION.test(a.name));
      if (rel && isEntity) {
        const ig = an.JsonIgnoreProperties ? ` (omits ${strings(an.JsonIgnoreProperties.args).join(", ")})` : "";
        notes.push(`@${rel.name}${ig}`);
      }
      const cmt = commentAbove(owner.original, f.line);
      if (cmt) notes.push(cmt.length > 220 ? cmt.slice(0, 217) + "..." : cmt);
      const opt = required ? "" : "?";
      lines.push(`  ${/^[A-Za-z_$][\w$]*$/.test(name) ? name : JSON.stringify(name)}${opt}: ${ts};${notes.length ? ` // ${notes.join("; ")}` : ""}`);
    }
    const head = t.comment ? `/** ${t.comment.slice(0, 400)} */\n` : "";
    defs.set(t.name, `${head}interface ${t.name} {\n${lines.join("\n")}\n}`);
  }

  collectFields(t, seen = new Set()) {
    if (seen.has(t.name)) return [];
    seen.add(t.name);
    const own = t.members.filter((m) => m.kind === "field").map((f) => ({ f, owner: t }));
    const parent = t.extends ? this.resolveType(t.extends, t) : null;
    return parent ? [...this.collectFields(parent, seen), ...own] : own;
  }

  /** Markdown "TS block" for a Java type. */
  typeBlock(javaType, ctx) {
    const defs = new Map();
    const { ts } = this.toTs(javaType, ctx, defs);
    const body = [...defs.values()].filter(Boolean).join("\n\n");
    return { ts, body };
  }
}

export { antMatch, joinPath };
