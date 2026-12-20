// Turns ApiIndex data into markdown that an AI assistant (or a human) can act on.
import { parseGeneric } from "./index.js";

export const ENVELOPE_TS = `// Every successful JSON response is wrapped like this (util/FormatResponse.java):
interface ApiResponse<T> {
  statuscode: number;   // same as the HTTP status
  message: string;      // from @ApiMessage on the handler, else "Call Api success"
  data: T;
  error?: null;
}
// Every error (status >= 400) looks like this (error/Global_exception.java):
interface ApiError {
  statuscode: number;
  message: string;            // usually "Call API failed"
  error: string | string[];   // array when several validation errors fail at once
}
// Paginated lists put this in data:
interface Paginated<T> {
  meta: { current: number; pageSize: number; totalPages: number; total: number };
  result: T[];
}`;

export function authText(e) {
  const a = e.auth;
  const permitNote = a.permitAllBy ? ` (SecurityConfig permitAll: ${a.permitAllBy.join(", ")})` : "";
  switch (a.mode) {
    case "public":
      return `**Public**: no token needed${permitNote}. If you send \`Authorization: Bearer <token>\` anyway, the backend may use it (e.g. to link the logged-in user).`;
    case "token":
      return `**Logged-in user**: send \`Authorization: Bearer <access_token>\`. No specific permission is checked${a.expression ? ` (\`${a.expression}\`)` : ""}.`;
    case "permission":
      return `**Permission required**: send \`Authorization: Bearer <access_token>\`; the user's roles must grant ${a.any ? "**any one** of " : ""}${a.permissions.map((p) => `\`${p}\``).join(a.any ? ", " : " and ")}. Missing permission → 403.${a.permitAllBy ? " (The path is permitAll in SecurityConfig, but @PreAuthorize still applies, so a token is still required.)" : ""}`;
    default:
      return `**Custom rule**: \`${a.expression}\`. Send \`Authorization: Bearer <access_token>\`.`;
  }
}

const authShort = (e) =>
  e.auth.mode === "public" ? "public" : e.auth.mode === "token" ? "login" : e.auth.mode === "permission" ? e.auth.permissions.join(e.auth.any ? "|" : "&") : "custom";

export function endpointLine(e) {
  return `- \`${e.method} ${e.path}\`${e.summary ? ` — ${e.summary}` : ""} · auth: ${authShort(e)}${e.doc ? "" : " · (no markdown doc)"}`;
}

function responseInfo(idx, e) {
  const g = parseGeneric(e.returnType);
  const inner = /^(ResponseEntity|Optional|CompletableFuture|HttpEntity)$/.test(g.name) ? g.args[0] || { name: "?", args: [] } : g;
  if (!e.isBody) return { text: `Not a JSON endpoint: \`${e.controller}\` is an MVC controller returning \`${e.returnType}\` (a view name or redirect).`, defs: "" };
  if (/^(String)$/.test(inner.name)) return { text: "Body is a **plain string** (not wrapped in ApiResponse).", ts: "string", defs: "" };
  if (/^(Resource|byte\[\])$/.test(inner.name)) return { text: "Body is **binary** (not wrapped).", ts: "Blob", defs: "" };
  if (/^(Void|void)$/.test(inner.name)) return { text: "Body: `ApiResponse<null>` (no data).", ts: "ApiResponse<null>", defs: "" };
  if (inner.name === "?") return { text: "Body type is `?` in code (varies); expect `ApiResponse<any>`.", ts: "ApiResponse<any>", defs: "" };
  const { ts, body } = idx.typeBlock(inner, e.ctx);
  return { text: "", ts: `ApiResponse<${ts}>`, defs: body };
}

export function renderEndpoint(idx, e, { includeDoc = true } = {}) {
  const out = [];
  out.push(`# ${e.method} ${e.path}${e.summary ? ` — ${e.summary}` : ""}`);
  out.push(`Module: **${e.module}** · Handler: \`${e.controller}.${e.handler}\` (${e.source})`);
  if (e.method === "ANY") out.push("Mapped with a bare `@RequestMapping`, so every HTTP method works. Use **GET**.");
  out.push(`\n## Auth\n${authText(e)}`);

  out.push("\n## Request");
  const P = e.params;
  const row = (p) => `| \`${p.name}\` | \`${idx.toTs(p.type, e.ctx).ts}\` | ${p.required === false ? "no" : "yes"} | ${[p.default !== undefined ? `default \`${p.default}\`` : "", p.note || ""].filter(Boolean).join("; ")} |`;
  if (P.path.length) out.push(`**Path params**\n| name | type | required | notes |\n|---|---|---|---|\n${P.path.map(row).join("\n")}`);
  if (P.query.length) out.push(`**Query params**\n| name | type | required | notes |\n|---|---|---|---|\n${P.query.map(row).join("\n")}`);
  if (P.header.length) out.push(`**Headers**\n| name | type | required | notes |\n|---|---|---|---|\n${P.header.map(row).join("\n")}`);
  if (P.cookie.length) out.push(`**Cookies**: ${P.cookie.map((c) => `\`${c.name}\``).join(", ")} (sent automatically by the browser with \`credentials: "include"\`)`);
  if (P.multipart.length) out.push(`**multipart/form-data parts**\n${P.multipart.map((m) => `- \`${m.name}\`: \`${m.type}\`${m.required ? " (required)" : ""}`).join("\n")}`);
  if (P.modelAttribute) {
    const { ts, body } = idx.typeBlock(P.modelAttribute.type, e.ctx);
    out.push(`**Query/form fields** bound to \`${ts}\`:\n\`\`\`ts\n${body}\n\`\`\``);
  }
  if (P.body) {
    const { ts, body } = idx.typeBlock(P.body.type, e.ctx);
    const v = P.body.validated ? "Validated with `@Valid`: fields marked @NotNull/@NotBlank/... return 400 with their message." : "Not annotated `@Valid`, so the validation annotations below are **not** enforced automatically. The service may still check fields by hand.";
    out.push(`**JSON body** (\`Content-Type: application/json\`): \`${ts}\`${P.body.required === false ? " (optional)" : ""}\n${v}\n\`\`\`ts\n${body || `type Body = ${ts};`}\n\`\`\``);
  }
  if (!P.path.length && !P.query.length && !P.header.length && !P.body && !P.multipart.length && !P.modelAttribute) out.push("No parameters.");

  out.push("\n## Response");
  const r = responseInfo(idx, e);
  if (r.text) out.push(r.text);
  if (r.ts) out.push(`\`\`\`ts\ntype Response = ${r.ts};\n${r.defs ? "\n" + r.defs : ""}\n\`\`\``);
  out.push("Errors use `ApiError` (see `api_overview`). The doc below lists specific codes/messages when known.");

  if (e.codeComment) out.push(`\n## Backend code comment\n> ${e.codeComment}`);

  if (includeDoc) {
    if (e.doc) out.push(`\n## Documentation (${e.doc.file}#L${e.doc.line})\n${e.doc.text.replace(/^#+ .*\n?/, "").trim()}`);
    else out.push("\n## Documentation\nThere is no markdown doc for this endpoint. Everything above was read directly from the code. Use `search_docs` for related business specs.");
    const intro = idx.docs.controllerIntro(e.controller);
    if (intro && intro.text.length < 6000) out.push(`\n## Module rules (${intro.file})\n${intro.text.replace(/^# .*\n/, "").trim()}`);
    else if (intro) out.push(`\n## Module rules\nSee ${intro.file}. Too long to inline; call \`search_docs\` with a keyword.`);
    const specs = relatedSpecs(idx, e);
    if (specs.length) out.push(`\n## Related business specs\n${specs.map((s) => `- ${s.file}#L${s.line}: ${s.snippet}`).join("\n")}\nRead one with \`search_docs\` or \`get_doc\`.`);
  }
  return out.join("\n");
}

function relatedSpecs(idx, e) {
  const re = new RegExp(e.path.split("/").filter(Boolean).map((s) => (s.startsWith("{") ? "[^/\\s`]+" : s.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"))).join("/") + "(?![\\w/])");
  const hits = [];
  for (const f of idx.docs.files) {
    if (!f.file.startsWith("docs/modules/")) continue;
    const lines = f.text.split("\n");
    const i = lines.findIndex((l) => re.test(l));
    if (i !== -1) hits.push({ file: f.file, line: i + 1, snippet: lines[i].trim().slice(0, 140) });
  }
  return hits.slice(0, 8);
}
