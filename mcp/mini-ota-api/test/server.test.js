// End-to-end: start the MCP server over stdio and call its tools like an AI client would.
import { test, before, after } from "node:test";
import assert from "node:assert/strict";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { Client } from "@modelcontextprotocol/sdk/client/index.js";
import { StdioClientTransport } from "@modelcontextprotocol/sdk/client/stdio.js";

const here = path.dirname(fileURLToPath(import.meta.url));
let client;
const call = async (name, args = {}) => {
  const r = await client.callTool({ name, arguments: args });
  return r.content.map((c) => c.text).join("\n");
};

before(async () => {
  client = new Client({ name: "test", version: "0" });
  await client.connect(new StdioClientTransport({
    command: process.execPath,
    args: [path.join(here, "../src/server.js")],
    env: { ...process.env, MINI_OTA_BASE_URL: "http://127.0.0.1:59999" },
  }));
});
after(() => client.close());

test("exposes the expected tools", async () => {
  const { tools } = await client.listTools();
  assert.deepEqual(tools.map((t) => t.name).sort(),
    ["api_overview", "call_endpoint", "get_doc", "get_endpoint", "get_type", "list_endpoints", "login", "search_docs", "search_endpoints"]);
});

test("overview lists modules and the envelope", async () => {
  const t = await call("api_overview");
  assert.match(t, /interface ApiResponse<T>/);
  assert.match(t, /- Discount: 5/);
  assert.match(t, /"email": "\.\.\.", "password"/);
});

test("search finds booking cancel", async () => {
  const t = await call("search_endpoints", { query: "cancel booking" });
  assert.match(t.split("\n")[0], /PATCH \/api\/v1\/bookings\/\{id\}\/cancel/);
});

test("get_endpoint: POST /bookings has header, validated body, public auth, docs", async () => {
  const t = await call("get_endpoint", { path: "POST /api/v1/bookings" });
  assert.match(t, /\*\*Public\*\*/);
  assert.match(t, /`Idempotency-Key`/);
  assert.match(t, /interface ReqCreateBookingDTO \{/);
  assert.match(t, /roomIds: number\[\]; \/\/ @NotEmpty → "Room ids are required"/);
  assert.match(t, /checkIn: string \/\* "YYYY-MM-DD" \*\//);
  assert.match(t, /guestEmail\?: string/);
  assert.match(t, /type Response = ApiResponse<ResBookingDTO>/);
  assert.match(t, /## Documentation \(docs\/api\/BookingController\.md/);
});

test("get_endpoint resolves a concrete path and permissions", async () => {
  const t = await call("get_endpoint", { method: "PUT", path: "/api/v1/discounts/7" });
  assert.match(t, /# PUT \/api\/v1\/discounts\/\{id\}/);
  assert.match(t, /`DISCOUNT_UPDATE`/);
  assert.match(t, /discountUnit\??: "PERCENT" \| "FIXED_AMOUNT"/);
});

test("undocumented endpoints are still described from code", async () => {
  const t = await call("get_endpoint", { path: "PUT /api/v1/tours/scenes/{id}" });
  assert.match(t, /HOTEL_UPDATE_OWN/); // @PreAuthorize(CAN_EDIT) constant resolved
  assert.match(t, /There is no markdown doc/);
  assert.match(t, /interface UpdateSceneRequest/);
});

test("list_endpoints filters", async () => {
  const t = await call("list_endpoints", { module: "discount" });
  assert.equal((t.match(/^- `/gm) || []).length, 5);
  const pub = await call("list_endpoints", { auth: "public" });
  assert.match(pub, /GET \/api\/v1\/hotels`/);
  assert.doesNotMatch(pub, /DISCOUNT_/);
});

test("get_type renders enums and nested classes", async () => {
  assert.match(await call("get_type", { name: "DiscountUnit" }), /"PERCENT" \| "FIXED_AMOUNT"/);
  const login = await call("get_type", { name: "RestLoginDTO" });
  assert.match(login, /access_token\?: string/);
  assert.match(login, /interface UserLogin/);
});

test("search_docs returns business rules", async () => {
  assert.match(await call("search_docs", { query: "overlapping discounts" }), /saves the most/);
});

test("call_endpoint explains an unreachable backend", async () => {
  assert.match(await call("call_endpoint", { method: "GET", path: "/hi" }), /backend is not running/);
});

test("@JsonFormat pattern overrides the default date format", async () => {
  assert.match(await call("get_type", { name: "User" }), /createdAt\?: string \/\* "yyyy-MM-dd HH:mm:ss" \(@JsonFormat\) \*\//);
});

test("password fields marked @JsonIgnore are hidden", async () => {
  assert.doesNotMatch(await call("get_type", { name: "User" }), /^\s+password\??:/m);
});
