# mini-ota-api MCP server

This server lets a frontend developer's AI assistant (Claude Code, Cursor, VS Code Copilot, …) answer "which endpoint do I call, and with what?" for the Mini-OTA backend, so nobody has to read backend docs or Java code.

It reads the **backend source on every change**:

| What | Read from |
|---|---|
| Routes, HTTP methods, path/query/header params | `@RestController` + `@*Mapping` + `@PathVariable`/`@RequestParam`/`@RequestHeader` |
| Auth: public, any logged-in user, or a specific permission | `SecurityConfig` permitAll lists + `@PreAuthorize` |
| Request/response shapes as **TypeScript interfaces** | DTO/entity fields, `@NotNull`/`@Size`/… validation, `@JsonIgnore`, `@JsonProperty`, `@JsonFormat`, enums, field comments |
| Business rules, error messages, examples | `docs/api/*.md` (matched per endpoint) and `docs/modules/**` |

Because the endpoint list comes from code, endpoints that have no markdown doc are still fully described.

## Tools

| Tool | Use |
|---|---|
| `api_overview` | Base URL, login flow, `ApiResponse<T>` / `ApiError` / `Paginated<T>` types, pagination, filters, modules |
| `search_endpoints` | "cancel booking", "upload room image", "discount" → matching endpoints |
| `list_endpoints` | Browse by module, auth level (`public` / `login` / `permission`), or `undocumented` |
| `get_endpoint` | Everything for one route: auth, params, body + response as TS, docs, business rules. Accepts `/api/v1/discounts/{id}` or `/api/v1/discounts/7` |
| `get_type` | TS interface for any DTO, entity or enum (`ResBookingDTO`, `DiscountUnit`, …) |
| `search_docs`, `get_doc` | Business rules that types can't show (pricing, cancellation, payment flows) |
| `login`, `call_endpoint` | Try a real request against a running backend. Only localhost is allowed unless `MINI_OTA_ALLOW_REMOTE=1` |

## Setup

Requires Node 18+ and a checkout of this backend repo (frontend devs: `git pull` it to get the latest endpoints).

```bash
cd mcp/mini-ota-api && npm install
```

**Claude Code, inside this repo:** nothing else to do. `.mcp.json` at the repo root registers the server; approve it when Claude Code asks.

**Claude Code, from the frontend repo:**
```bash
claude mcp add mini-ota-api -s user \
  -e MINI_OTA_BASE_URL=http://localhost:8080 \
  -- node /ABSOLUTE/PATH/TO/Mini-OTA/mcp/mini-ota-api/src/server.js
```

**Cursor** (`.cursor/mcp.json`) or **VS Code** (`.vscode/mcp.json`, key `servers` instead of `mcpServers`):
```json
{
  "mcpServers": {
    "mini-ota-api": {
      "command": "node",
      "args": ["/ABSOLUTE/PATH/TO/Mini-OTA/mcp/mini-ota-api/src/server.js"],
      "env": { "MINI_OTA_BASE_URL": "http://localhost:8080" }
    }
  }
}
```

| Env var | Default | Meaning |
|---|---|---|
| `MINI_OTA_ROOT` | the repo this folder lives in | Backend repo to read |
| `MINI_OTA_BASE_URL` | `http://localhost:8080` | Where `login` / `call_endpoint` send requests |
| `MINI_OTA_ALLOW_REMOTE` | unset | Set to `1` to let `call_endpoint` hit a non-localhost server |

Then ask your assistant things like:
- "Build the checkout form for creating a booking, using the mini-ota-api MCP for the types."
- "What does an owner need to call to create a 20% discount on two rooms?"
- "Log in as admin and show me what GET /api/v1/discounts returns."

## For backend developers

- No build step and no annotations to add. The server re-reads `src/main/java` and `docs/` whenever a file changes.
- `npm run check` lists endpoints that have no `docs/api` section and doc sections whose endpoint no longer exists (`--strict` exits 1 on the latter; use it in CI).
- `npm test` starts the server over stdio and calls every tool.
- The parser handles the patterns this codebase uses. If you add something new (e.g. `@PreAuthorize` with a SpEL bean call, or a custom argument resolver) and `get_endpoint` shows it wrong, extend `src/index.js` (`buildEndpoint`).
