#!/usr/bin/env node
// Mini-OTA API MCP server: lets frontend devs (via their AI assistant) discover
// and try every backend endpoint without reading backend docs.
import path from "node:path";
import { fileURLToPath } from "node:url";
import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";
import { z } from "zod";
import { ApiIndex } from "./index.js";
import { renderEndpoint, endpointLine, authText, ENVELOPE_TS } from "./render.js";
import { HttpClient } from "./http.js";

const here = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(process.env.MINI_OTA_ROOT || path.join(here, "../../.."));
const BASE_URL = (process.env.MINI_OTA_BASE_URL || "http://localhost:8080").replace(/\/$/, "");

const idx = new ApiIndex(ROOT);
const http = new HttpClient(BASE_URL, process.env.MINI_OTA_ALLOW_REMOTE === "1");

const text = (t) => ({ content: [{ type: "text", text: t }] });
const fresh = () => idx.refreshIfStale();

const server = new McpServer(
  { name: "mini-ota-api", version: "1.0.0" },
  {
    instructions: `Catalog of every Mini-OTA backend HTTP endpoint, read live from the Spring Boot source (controllers, DTOs, @PreAuthorize, SecurityConfig) and merged with the markdown docs.
Use it instead of reading backend docs or code:
1. api_overview: base URL, login flow, response envelope, errors, pagination. Read this once.
2. search_endpoints / list_endpoints: find the endpoint for a task.
3. get_endpoint: exact request/response TypeScript types, auth, validation and business rules.
4. get_type: TypeScript interface for any DTO/entity/enum.
5. search_docs / get_doc: business rules (pricing, cancellation, payment flows...).
6. login + call_endpoint: try a request against the running backend (${BASE_URL}).
When writing frontend code, copy the TypeScript types from get_endpoint, not guesses.`,
  },
);

server.registerTool(
  "api_overview",
  {
    title: "API overview",
    description: "Start here. Base URL, how to log in and send the token, response/error envelope TypeScript types, pagination & filtering conventions, and the list of modules with endpoint counts.",
    inputSchema: {},
    annotations: { readOnlyHint: true },
  },
  async () => {
    fresh();
    const mods = new Map();
    for (const e of idx.endpoints) mods.set(e.module, (mods.get(e.module) || 0) + 1);
    const documented = idx.endpoints.filter((e) => e.doc).length;
    return text(`# Mini-OTA API overview
Base URL: ${BASE_URL} (set MINI_OTA_BASE_URL to change). All routes are under \`/api/v1\` unless shown otherwise.
${idx.endpoints.length} endpoints found in code (${documented} also have a markdown doc). Source: ${ROOT}

## Auth
1. \`POST /api/v1/auth/login\` with \`{ "email": "...", "password": "..." }\` → \`data.access_token\` (+ \`data.user\`). The refresh token is set as the HttpOnly cookie \`refresh-token-Mini\`, so use \`credentials: "include"\` for refresh/logout.
2. Send \`Authorization: Bearer <access_token>\` on every non-public call.
3. \`GET|POST /api/v1/auth/refresh\` (cookie) issues a new access token. \`POST /api/v1/auth/logout\` clears it.
4. Permissions come from the user's roles. \`get_endpoint\` tells you which permission each route needs (403 if missing, 401 if no or bad token).
Other login flows (Google, OTP mail login, register with OTP, guest OTP): \`search_endpoints("auth")\`.
Seeded dev accounts: admin@gmail.com / 123456 (system admin, every permission).

## Envelope & errors
\`\`\`ts
${ENVELOPE_TS}
\`\`\`
Responses whose Java type is \`String\` or a binary \`Resource\` are **not** wrapped.

## Lists
- Pageable endpoints take \`page\` (**1-based**), \`size\` and \`sort\`, and return \`Paginated<T>\` in \`data\` where documented.
- \`filter\` query param (turkraft spring-filter), e.g. \`filter=name~'*abc*' and price>100\`.

## Dates & money
- \`LocalDate\` = \`"YYYY-MM-DD"\`, \`Instant\` = ISO-8601 UTC. "Today" means Asia/Ho_Chi_Minh.
- Money is VND (whole đồng) as a number.

## Modules (endpoint count)
${[...mods].sort().map(([m, c]) => `- ${m}: ${c}`).join("\n")}

Next: \`search_endpoints\` or \`list_endpoints({ module })\`, then \`get_endpoint\`.`);
  },
);

server.registerTool(
  "list_endpoints",
  {
    title: "List endpoints",
    description: "List endpoints (method, path, summary, auth). Filter by module (e.g. 'Booking', 'Discount', 'Room'), by auth level, or show only routes without markdown docs.",
    inputSchema: {
      module: z.string().optional().describe("Module/controller name, case-insensitive, partial match ok"),
      auth: z.enum(["public", "login", "permission"]).optional().describe("public = no token; login = any logged-in user; permission = needs a specific permission"),
      undocumented: z.boolean().optional().describe("Only endpoints without a docs/api markdown section"),
    },
    annotations: { readOnlyHint: true },
  },
  async ({ module, auth, undocumented }) => {
    fresh();
    let eps = idx.endpoints;
    if (module) eps = eps.filter((e) => e.module.toLowerCase().includes(module.toLowerCase()) || e.path.toLowerCase().includes(module.toLowerCase()));
    if (auth) eps = eps.filter((e) => ({ public: ["public"], login: ["token"], permission: ["permission", "expression"] })[auth].includes(e.auth.mode));
    if (undocumented) eps = eps.filter((e) => !e.doc);
    if (!eps.length) return text(`No endpoints match. Modules: ${[...new Set(idx.endpoints.map((e) => e.module))].join(", ")}`);
    const byMod = new Map();
    for (const e of eps) (byMod.get(e.module) || byMod.set(e.module, []).get(e.module)).push(e);
    return text([...byMod].map(([m, list]) => `## ${m}\n${list.map(endpointLine).join("\n")}`).join("\n\n") + "\n\nCall `get_endpoint` for full details.");
  },
);

server.registerTool(
  "search_endpoints",
  {
    title: "Search endpoints",
    description: "Find endpoints for a task in plain words, e.g. 'cancel booking', 'upload room image', 'discount', 'reset password'. Searches paths, summaries, handler names, permissions, DTO names and the endpoint docs.",
    inputSchema: { query: z.string(), limit: z.number().int().min(1).max(50).optional() },
    annotations: { readOnlyHint: true },
  },
  async ({ query, limit = 12 }) => {
    fresh();
    const terms = query.toLowerCase().split(/[\s,/]+/).filter((t) => t.length > 1);
    const stem = (t) => t.replace(/(ies|es|s)$/, "");
    const scored = idx.endpoints.map((e) => {
      const strong = `${e.method} ${e.path} ${e.summary || ""} ${e.handler} ${e.module}`.toLowerCase();
      const weak = `${(e.auth.permissions || []).join(" ")} ${e.params.body?.type || ""} ${e.returnType} ${e.codeComment || ""} ${e.doc?.text || ""}`.toLowerCase();
      let score = 0;
      for (const t of terms) {
        const s = stem(t);
        if (strong.includes(s)) score += 10;
        else if (weak.includes(s)) score += 2;
      }
      return { e, score };
    }).filter((x) => x.score > 0).sort((a, b) => b.score - a.score).slice(0, limit);
    if (!scored.length) return text("No match. Try other words, or `list_endpoints` to browse by module.");
    return text(scored.map((x) => endpointLine(x.e)).join("\n") + "\n\nCall `get_endpoint` with the method and path for details.");
  },
);

server.registerTool(
  "get_endpoint",
  {
    title: "Get endpoint details",
    description: "Everything needed to call one endpoint: auth/permission, path/query/header params, JSON body and response as TypeScript interfaces (with validation rules), plus the matching docs and business rules. Accepts a template path (/api/v1/discounts/{id}) or a concrete one (/api/v1/discounts/7).",
    inputSchema: {
      path: z.string().describe("e.g. /api/v1/bookings/{id}/cancel, or 'PATCH /api/v1/bookings/12/cancel'"),
      method: z.string().optional().describe("GET, POST, PUT, PATCH, DELETE. Omit to get every method on the path."),
      include_docs: z.boolean().optional().describe("Include the markdown doc and business rules (default true)"),
    },
    annotations: { readOnlyHint: true },
  },
  async ({ path: p, method, include_docs = true }) => {
    fresh();
    const m = /^\s*(GET|POST|PUT|PATCH|DELETE|ANY)\s+(\S+)/i.exec(p);
    if (m) { method = method || m[1]; p = m[2]; }
    p = p.replace(/^https?:\/\/[^/]+/, "");
    const found = idx.find(method, p);
    if (!found.length) {
      const near = idx.find(null, p);
      if (near.length) return text(`No ${method} on ${p}. Methods on this path: ${near.map((e) => e.method).join(", ")}.`);
      return text(`No endpoint matches ${method || ""} ${p}. Use search_endpoints.`);
    }
    return text(found.map((e) => renderEndpoint(idx, e, { includeDoc: include_docs })).join("\n\n---\n\n"));
  },
);

server.registerTool(
  "get_type",
  {
    title: "Get type",
    description: "TypeScript interface for a backend DTO, entity or enum by Java class name (e.g. ResBookingDTO, ReqCreateDiscountDTO, DiscountUnit, Booking). Includes nested types, validation annotations and JSON field names.",
    inputSchema: { name: z.string() },
    annotations: { readOnlyHint: true },
  },
  async ({ name }) => {
    fresh();
    const t = idx.byName.get(name)?.[0];
    if (!t) {
      const near = [...idx.byName.keys()].filter((k) => k.toLowerCase().includes(name.toLowerCase())).slice(0, 20);
      return text(`No type "${name}".${near.length ? ` Did you mean: ${near.join(", ")}` : ""}`);
    }
    if (t.kind === "enum") return text(`\`\`\`ts\ntype ${t.name} = ${t.constants.map((c) => JSON.stringify(c)).join(" | ")};\n\`\`\`\n(${t.file}:${t.line})`);
    const { body } = idx.typeBlock(t.name, t);
    return text(`\`\`\`ts\n${body}\n\`\`\`\n(${t.file}:${t.line})`);
  },
);

server.registerTool(
  "search_docs",
  {
    title: "Search business docs",
    description: "Search the backend's markdown docs (docs/api, docs/modules: business specs for booking, discount, payment, roles...) for rules that are not visible in types, e.g. 'refund policy', 'discount overlapping', 'idempotency', 'booking token'. Returns matching sections.",
    inputSchema: { query: z.string(), limit: z.number().int().min(1).max(20).optional() },
    annotations: { readOnlyHint: true },
  },
  async ({ query, limit = 5 }) => {
    fresh();
    const hits = idx.docs.search(query, limit);
    if (!hits.length) return text("No doc section matches.");
    return text(hits.map((h) => `### ${h.file}#L${h.line}: ${h.heading}\n${h.text.length > 2500 ? h.text.slice(0, 2500) + "\n…(truncated; use get_doc)" : h.text}`).join("\n\n---\n\n"));
  },
);

server.registerTool(
  "get_doc",
  {
    title: "Read a doc",
    description: "Read one markdown doc (or one heading of it) from the backend repo's docs/ folder. Use the file path that search_docs or get_endpoint returned.",
    inputSchema: { file: z.string().describe("e.g. docs/modules/Discount/DISCOUNT_API.md"), heading: z.string().optional() },
    annotations: { readOnlyHint: true },
  },
  async ({ file, heading }) => {
    fresh();
    const f = idx.docs.files.find((x) => x.file === file || x.file.endsWith(file));
    if (!f) return text(`No doc ${file}. Available:\n${idx.docs.files.map((x) => `- ${x.file}`).join("\n")}`);
    if (!heading) return text(f.text.length > 40000 ? f.text.slice(0, 40000) + "\n…(truncated; pass heading)" : f.text);
    const s = f.sections.find((x) => x.heading.toLowerCase().includes(heading.toLowerCase()));
    return text(s ? s.text : `No heading "${heading}". Headings: ${f.sections.map((x) => x.heading).filter(Boolean).join(" | ")}`);
  },
);

server.registerTool(
  "login",
  {
    title: "Log in to the dev backend",
    description: `Log in to the running backend (${BASE_URL}) and keep the access token for call_endpoint. Default dev admin: admin@gmail.com / 123456.`,
    inputSchema: { email: z.string(), password: z.string() },
  },
  async ({ email, password }) => text(await http.login(email, password)),
);

server.registerTool(
  "call_endpoint",
  {
    title: "Call an endpoint",
    description: `Send a real HTTP request to the running backend (${BASE_URL}) to see the actual response. Uses the token from 'login' unless auth='none' or a token is given. Writes (POST/PUT/PATCH/DELETE) change real data in that environment, so check the target first. Only localhost is allowed unless MINI_OTA_ALLOW_REMOTE=1.`,
    inputSchema: {
      method: z.enum(["GET", "POST", "PUT", "PATCH", "DELETE"]),
      path: z.string().describe("Concrete path, e.g. /api/v1/discounts/7"),
      query: z.record(z.string(), z.union([z.string(), z.number(), z.boolean()])).optional(),
      body: z.any().optional().describe("JSON body"),
      headers: z.record(z.string(), z.string()).optional().describe("Extra headers, e.g. {\"Idempotency-Key\": \"<uuid>\"}"),
      auth: z.string().optional().describe("'session' (default, the token from login), 'none', or a raw access token"),
    },
    annotations: { destructiveHint: true, openWorldHint: true },
  },
  async (args) => text(await http.call(args)),
);

await server.connect(new StdioServerTransport());
