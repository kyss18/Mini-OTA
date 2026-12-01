#!/usr/bin/env node
// Docs coverage report: endpoints that exist in code but have no docs/api section,
// and doc sections that describe endpoints which no longer exist.
// Usage: npm run check            (exit 0, report only)
//        npm run check -- --strict (exit 1 if a doc section points at a removed endpoint)
import path from "node:path";
import { fileURLToPath } from "node:url";
import { ApiIndex } from "../src/index.js";
import { normPath } from "../src/docs.js";

const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(process.env.MINI_OTA_ROOT || path.join(here, "../../.."));
const idx = new ApiIndex(root);

const undocumented = idx.endpoints.filter((e) => !e.doc);
const codeKeys = new Set(idx.endpoints.flatMap((e) => (e.method === "ANY" ? ["GET", "POST", "PUT", "PATCH", "DELETE"] : [e.method]).map((m) => `${m} ${normPath(e.path)}`)));
const stale = [...idx.docs.endpointMap].filter(([k]) => !codeKeys.has(k));

console.log(`Endpoints in code: ${idx.endpoints.length}, documented: ${idx.endpoints.length - undocumented.length}\n`);
console.log(`Undocumented (${undocumented.length}). The MCP server still serves these from code:`);
for (const e of undocumented) console.log(`  ${e.method.padEnd(6)} ${e.path.padEnd(52)} ${e.source}`);
console.log(`\nDoc sections with no matching endpoint in code (${stale.length}):`);
for (const [k, d] of stale) console.log(`  ${k.padEnd(58)} ${d.file}:${d.line}`);
if (process.argv.includes("--strict") && stale.length) process.exit(1);
