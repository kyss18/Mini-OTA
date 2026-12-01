#!/usr/bin/env python3
"""Render a Postman run JSON (from cli_to_history.py) as a readable Markdown report.

Usage: python3 postman/Discount/history_to_md.py postman/Discount/history/run-<ts>.json [out.md]
Default output: same path with .md. JWTs are redacted.
"""
import json
import re
import sys
from collections import OrderedDict
from pathlib import Path
from urllib.parse import urlsplit

JWT = re.compile(r"eyJ[\w-]+\.[\w-]+\.[\w-]+")
MAX_BODY = 4000


def redact(s):
    return JWT.sub("<JWT redacted>", s) if isinstance(s, str) else s


def pretty(body):
    if body is None or body == "":
        return None, ""
    body = redact(body)
    try:
        text = json.dumps(json.loads(body), indent=2, ensure_ascii=False)
        lang = "json"
    except (ValueError, TypeError):
        text, lang = body, ""
    if len(text) > MAX_BODY:
        text = text[:MAX_BODY] + f"\n... ({len(text) - MAX_BODY} more chars truncated)"
    return lang, text


def path_of(url):
    if not url:
        return ""
    p = urlsplit(url)
    return p.path + (f"?{p.query}" if p.query else "")


def result_of(e):
    if e.get("skipped") or e.get("status") is None:
        return "⏭️ SKIP"
    if any(a.get("result") != "PASS" for a in e.get("assertions") or []):
        return "❌ FAIL"
    return "✅ PASS"


def cell(s):
    return str(s).replace("|", "\\|").replace("\n", " ")


def console_text(e):
    c = e.get("console")
    if not c:
        return ""
    if isinstance(c, list):
        c = " / ".join(map(str, c))
    return redact(str(c).strip().strip("'\""))


def main():
    src = Path(sys.argv[1])
    out = Path(sys.argv[2]) if len(sys.argv) > 2 else src.with_suffix(".md")
    data = json.loads(src.read_text())
    s = data["summary"]
    ex = data["executions"]

    folders = OrderedDict()
    for i, e in enumerate(ex, 1):
        e["_n"] = i
        e["_res"] = result_of(e)
        folders.setdefault(e.get("folder") or "(root)", []).append(e)

    failed = [e for e in ex if e["_res"].startswith("❌")]
    skipped = [e for e in ex if e["_res"].startswith("⏭")]
    verdict = "✅ ALL PASSED" if not failed and s.get("assertionsFailed", 0) == 0 else f"❌ {len(failed)} REQUEST(S) FAILED"

    L = []
    w = L.append
    w(f"# Postman run report — {src.stem.replace('run-', '')}")
    w("")
    w(f"**Result: {verdict}**")
    w("")
    w("| Collection | Environment | Raw log |")
    w("|---|---|---|")
    w(f"| `postman/Discount/Discount.postman_collection.json` | `postman/Discount/Discount.postman_environment.json` | `{Path(data.get('source', '')).name}` |")
    w("")
    w("> Login tokens (JWT) are redacted in this report.")
    w("")

    w("## Summary")
    w("")
    w("| Metric | Value |")
    w("|---|---:|")
    w(f"| Requests in collection | {s.get('requestsTotal', len(ex))} |")
    w(f"| ✅ Executed & passed | {s.get('requestsExecuted', 0) - s.get('requestsWithFailures', 0)} |")
    w(f"| ❌ Executed with failures | {s.get('requestsWithFailures', 0)} |")
    w(f"| ⏭️ Skipped | {s.get('requestsSkipped', len(skipped))} |")
    w(f"| Assertions passed / total | {s.get('assertionsPassed', 0)} / {s.get('assertionsTotal', 0)} |")
    w("")

    w("## By folder")
    w("")
    w("| Folder | Requests | ✅ Pass | ❌ Fail | ⏭️ Skip | Assertions |")
    w("|---|---:|---:|---:|---:|---:|")
    for f, items in folders.items():
        p = sum(e["_res"].startswith("✅") for e in items)
        x = sum(e["_res"].startswith("❌") for e in items)
        k = sum(e["_res"].startswith("⏭") for e in items)
        a = [a for e in items for a in (e.get("assertions") or [])]
        ap = sum(a_.get("result") == "PASS" for a_ in a)
        w(f"| {cell(f)} | {len(items)} | {p} | {x} | {k} | {ap}/{len(a)} |")
    w("")

    if failed:
        w("## ❌ Failures")
        w("")
        for e in failed:
            w(f"- **#{e['_n']} {cell(e['name'])}** — `{e.get('method')} {path_of(e.get('url'))}` → {e.get('status')}")
            for a in e.get("assertions") or []:
                if a.get("result") != "PASS":
                    msg = f": {redact(a.get('error'))}" if a.get("error") else ""
                    w(f"  - {cell(a.get('name'))}{cell(msg)}")
        w("")

    w("## All requests")
    w("")
    w("| # | Folder | Request | Method | Path | Status | Time | Checks | Result |")
    w("|---:|---|---|---|---|---:|---:|---:|---|")
    for e in ex:
        a = e.get("assertions") or []
        ap = sum(x.get("result") == "PASS" for x in a)
        checks = f"{ap}/{len(a)}" if a else "–"
        status = e.get("status") if e.get("status") is not None else "–"
        p = path_of(e.get("url"))
        p = f"`{cell(p)}`" if p else "–"
        w(f"| {e['_n']} | {cell(e.get('folder', ''))} | [{cell(e['name'])}](#r{e['_n']}) | {e.get('method') or '–'} | {p} | {status} | {e.get('time') or '–'} | {checks} | {e['_res']} |")
    w("")

    if skipped:
        w("## ⏭️ Skipped requests and why")
        w("")
        w("| # | Request | Reason |")
        w("|---:|---|---|")
        for e in skipped:
            w(f"| {e['_n']} | {cell(e['name'])} | {cell(console_text(e) or 'skipped by collection script')} |")
        w("")

    w("## Details")
    w("")
    for f, items in folders.items():
        w(f"### {f}")
        w("")
        for e in items:
            w(f'<a id="r{e["_n"]}"></a>')
            w(f"#### #{e['_n']} {e['_res']} — {e['name']}")
            w("")
            if e.get("method"):
                st = f"**{e['status']} {e.get('statusText') or ''}**".strip() if e.get("status") is not None else "not sent"
                w(f"`{e['method']} {redact(e.get('url') or '')}` → {st}" + (f" · {e['time']}" if e.get("time") else ""))
                w("")
            c = console_text(e)
            if c:
                w(f"> 💬 {c}")
                w("")
            a = e.get("assertions") or []
            if a:
                for x in a:
                    mark = "✅" if x.get("result") == "PASS" else "❌"
                    err = f" — `{cell(redact(x['error']))}`" if x.get("error") else ""
                    w(f"- {mark} {cell(x.get('name'))}{err}")
                w("")
            for label, key in (("Request body", "requestBody"), ("Response body", "responseBody")):
                lang, text = pretty(e.get(key))
                if text:
                    w(f"<details><summary>{label}</summary>")
                    w("")
                    w(f"```{lang}")
                    w(text)
                    w("```")
                    w("")
                    w("</details>")
                    w("")
        w("")

    out.write_text("\n".join(L))
    print(f"wrote {out}")


if __name__ == "__main__":
    main()
