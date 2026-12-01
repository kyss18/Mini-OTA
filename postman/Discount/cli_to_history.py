#!/usr/bin/env python3
"""Turn a `postman collection run --verbose` CLI log into run-<ts>.json + run-<ts>.md.

This Postman CLI build has no JSON reporter, and --output needs `postman login`,
so the readable history is rebuilt from the verbose CLI text.
Usage: python3 cli_to_history.py history/run-<ts>.cli.txt
"""
import json, re, sys

src = sys.argv[1]
base = src[:-len('.cli.txt')]
lines = open(src, encoding='utf-8').read().split('\n')

REQ = re.compile(r'^  (GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS) (\S+)')
STAT = re.compile(r'^  (\d{3}) (.*?) \* (\S+ m?s) time')
ASSERT_OK = re.compile(r'^  (Pass|Fail|Skip)\s+(.*)$')
ASSERT_FAILNUM = re.compile(r'^  \d+\. (.*)$')

items, folder, cur, mode = [], None, None, None
for ln in lines:
    if ln.startswith('Folder '):
        folder = ln[len('Folder '):].strip(); continue
    if ln.startswith('Sub-folder '):
        cur = {"folder": folder, "name": ln[len('Sub-folder '):].strip(), "method": None, "url": None,
               "status": None, "statusText": None, "time": None, "requestBody": [], "responseBody": [],
               "assertions": [], "console": [], "skipped": False}
        items.append(cur); mode = None; continue
    if cur is None:
        continue
    if ln.startswith('  #  failure') or ln.startswith('+---') or ln.startswith('|   '):
        cur = None; continue
    m = REQ.match(ln)
    if m and cur["method"] is None:
        cur["method"], cur["url"] = m.group(1), m.group(2); continue
    m = STAT.match(ln)
    if m and cur["status"] is None:
        cur["status"], cur["statusText"], cur["time"] = int(m.group(1)), m.group(2), m.group(3); continue
    if ln.startswith('  - ^'):
        mode = 'req'; continue
    if ln.startswith('  - v'):
        mode = 'res'; continue
    if ln.rstrip() == '  -' or ln.rstrip() == '  - ':
        if mode in ('req', 'res', 'con'):
            mode = None
        else:
            mode = 'con'
        continue
    if ln.startswith('  | '):
        txt = ln[4:]
        if mode == 'req': cur["requestBody"].append(txt)
        elif mode == 'res': cur["responseBody"].append(txt)
        else: cur["console"].append(txt)
        continue
    m = ASSERT_OK.match(ln)
    if m:
        cur["assertions"].append({"name": m.group(2).strip(), "result": m.group(1).upper()}); continue
    m = ASSERT_FAILNUM.match(ln)
    if m:
        cur["assertions"].append({"name": m.group(1).strip(), "result": "FAIL"}); continue

for it in items:
    it["requestBody"] = "\n".join(it["requestBody"]).strip()
    it["responseBody"] = "".join(it["responseBody"]).strip()   # CLI wraps the body at a fixed width
    it["console"] = "".join(it["console"]).strip()
    it["skipped"] = it["method"] is None

summary = {
    "requestsTotal": len(items),
    "requestsExecuted": sum(1 for i in items if not i["skipped"]),
    "requestsSkipped": sum(1 for i in items if i["skipped"]),
    "requestsWithFailures": sum(1 for i in items if any(a["result"] == "FAIL" for a in i["assertions"])),
    "assertionsTotal": sum(len(i["assertions"]) for i in items),
    "assertionsPassed": sum(1 for i in items for a in i["assertions"] if a["result"] == "PASS"),
    "assertionsFailed": sum(1 for i in items for a in i["assertions"] if a["result"] == "FAIL"),
}
# take the CLI's own totals table too
for ln in lines:
    m = re.match(r'^\|\s+(requests|test-scripts|prerequest-scripts|assertions)\s+\|\s+(\d+)\s+\|\s+(\d+)\s+\|', ln)
    if m:
        summary["cli_" + m.group(1)] = {"executed": int(m.group(2)), "failed": int(m.group(3))}

json.dump({"source": src, "summary": summary, "executions": items},
          open(base + '.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=2)

def trunc(s, n=1500):
    return s if len(s) <= n else s[:n] + ' ...[truncated %d chars]' % (len(s) - n)

out = ["# Postman history - %s" % base.split('/')[-1], "",
       "Collection: `postman/Discount/Discount.postman_collection.json`  ",
       "Environment: `postman/Discount/Discount.postman_environment.json`  ",
       "Raw CLI log: `%s`" % src.split('/')[-1], "", "## Summary", "",
       "| | total | passed | failed |", "|---|---|---|---|",
       "| requests (executed / skipped) | %d | %d executed | %d skipped, %d with failing assertions |" % (
           summary["requestsTotal"], summary["requestsExecuted"], summary["requestsSkipped"], summary["requestsWithFailures"]),
       "| assertions | %d | %d | %d |" % (summary["assertionsTotal"], summary["assertionsPassed"], summary["assertionsFailed"]), ""]
fails = [i for i in items if any(a["result"] == "FAIL" for a in i["assertions"])]
if fails:
    out += ["### Failing requests", ""] + ["- %s / %s" % (i["folder"], i["name"]) for i in fails] + [""]
out += ["## Requests", ""]
cur_f = None
for n, it in enumerate(items, 1):
    if it["folder"] != cur_f:
        cur_f = it["folder"]; out += ["### %s" % cur_f, ""]
    out.append("#### %d. %s" % (n, it["name"]))
    if it["skipped"]:
        out += ["", "**SKIPPED**" + (" - %s" % it["console"].strip("'") if it["console"] else ""), ""]
        continue
    out += ["", "- **%s** `%s`" % (it["method"], it["url"]),
            "- Status: **%s %s**, time %s" % (it["status"], it["statusText"], it["time"])]
    if it["console"]:
        out.append("- Console: %s" % it["console"].strip("'"))
    if it["requestBody"]:
        out += ["- Request body:", "", "```json", it["requestBody"], "```"]
    out += ["- Response body:", "", "```json", trunc(it["responseBody"]) or "(empty)", "```", "- Assertions:"]
    out += ["  - %s %s" % ("PASS" if a["result"] == "PASS" else a["result"], a["name"]) for a in it["assertions"]] or ["  - (none)"]
    out.append("")
open(base + '.md', 'w', encoding='utf-8').write("\n".join(out))
print(json.dumps(summary, indent=1))
