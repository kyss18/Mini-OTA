# Tools

Every tool used to build, test and check a feature in Mini-OTA. Each entry says where the tool lives, what it does, and how to run it. The Discount feature is the worked example.

## 1. Claude Code agents

Agent definitions live in `.claude/agents/`. Claude Code loads them when a session starts. In a new session, call one by name, for example "use the discount-tester agent".

| Agent | File | Job | Writes to |
|---|---|---|---|
| `discount-implementer` | [.claude/agents/Discount/discount-implementer.md](../../.claude/agents/Discount/discount-implementer.md) | Implements [DISCOUNT_API.md](../modules/Discount/DISCOUNT_API.md) by following the implement-feature skill | `src/main/**` only |
| `discount-tester` | [.claude/agents/Discount/discount-tester.md](../../.claude/agents/Discount/discount-tester.md) | Writes and runs one test per case in [DiscountTest.md](../modules/Discount/DiscountTest.md). Reports main-code bugs and never fixes them | `src/test/**` only |
| `discount-reviewer` | [.claude/agents/Discount/discount-reviewer.md](../../.claude/agents/Discount/discount-reviewer.md) | Re-runs the tests, reviews the diff, writes a Postman guide. Commits only when every test passes, and never pushes | git commit |
| `discount-postman` | [.claude/agents/Discount/discount-postman.md](../../.claude/agents/Discount/discount-postman.md) | Phase A builds the Postman collection. Phase B starts the app, runs the collection and saves the history | `postman/Discount/**` |
| `role-default-implementer` | [.claude/agents/role-default-implementer.md](../../.claude/agents/role-default-implementer.md) | Implements the default-role spec | `src/main/**` |
| `role-default-tester` | [.claude/agents/role-default-tester.md](../../.claude/agents/role-default-tester.md) | Tests the default-role spec | `src/test/**` |

Order used for Discount:
1. `discount-implementer` and `discount-postman` Phase A run in parallel.
2. `discount-tester` runs next.
3. `discount-reviewer` and `discount-postman` Phase B run in parallel.

## 2. Skill

| Skill | File | Use |
|---|---|---|
| implement-feature | [docs/skill/implement-feature.md](../skill/implement-feature.md) | How to implement a spec from `docs/modules/<Module>/<Feature>.md`. It covers layers, naming, exceptions, `@PreAuthorize`, transactions and the definition of done. The implementer agents follow it. |

## 3. Gradle (build and tests)

Run these from the repo root.

| Command | What it does |
|---|---|
| `./gradlew compileJava compileTestJava --console=plain` | Compiles main and test code |
| `./gradlew test --tests 'com.Mini_OTA.rebuild.services.Discount.*' --console=plain` | Runs the Discount suite, about 80 tests against the real MySQL database |
| `./gradlew test --tests 'com.Mini_OTA.rebuild.services.Discount.*' --tests 'com.Mini_OTA.rebuild.services.Booking.*' --tests 'com.Mini_OTA.rebuild.services.Payment.*' --tests 'com.Mini_OTA.rebuild.services.Room.*' --console=plain` | Runs the Discount suite plus regression checks on Booking, Payment and Room, 309 tests in total |
| `./gradlew bootRun` | Starts the app on port 8080. It needs MySQL, Redis and `.env` |
| `./gradlew bootRun --args='--server.port=8081'` | Starts a second copy on port 8081, so you can test new code while 8080 keeps running |

Test results are written to `build/test-results/test/*.xml`.

## 4. Postman CLI

The binary is `/Users/trankhoa/.local/bin/postman` (version 1.73). It is **not on PATH**, so always type the full path.

| Command | What it does |
|---|---|
| `postman collection run postman/Discount/Discount.postman_collection.json -e postman/Discount/Discount.postman_environment.json --verbose > postman/Discount/history/run-<ts>.cli.txt` | Runs the 93-request Discount collection and saves the full log |
| `... --env-var baseUrl=http://localhost:8081` | Runs against another port |
| `... --env-var dOffset=60` | Moves the test dates to today + 60 days. Use this when an existing discount overlaps the default dates (today + 30) |
| `... --env-var runStripe=true --env-var stripeSecretKey=sk_test_...` | Turns on the Stripe check (TEST key only) |
| `... --env-var sepayWebhookApiKey=<SEPAY_WEBHOOK_API_KEY>` | Turns on the SePay webhook checks |
| `postman whoami` / `postman login` | Shows or sets the Postman account. A login is needed only to publish runs to the cloud |

Version 1.73 has no JSON reporter, so use `--verbose` together with the scripts in section 5.

## 5. Postman scripts (`postman/Discount/`)

| Script | Usage | What it does |
|---|---|---|
| [gen_collection.py](../../postman/Discount/gen_collection.py) | `python3 postman/Discount/gen_collection.py postman/Discount` | Regenerates `Discount.postman_collection.json` and `Discount.postman_environment.json`. Edit this script, not the JSON files |
| [cli_to_history.py](../../postman/Discount/cli_to_history.py) | `cd postman/Discount && python3 cli_to_history.py history/run-<ts>.cli.txt` | Turns the `--verbose` log into `run-<ts>.json` |
| [history_to_md.py](../../postman/Discount/history_to_md.py) | `python3 postman/Discount/history_to_md.py postman/Discount/history/run-<ts>.json` | Builds a readable `run-<ts>.md`: summary, results per folder, one table row per request, skipped requests with reasons, and the request and response bodies. Login tokens are redacted |

Full run, start to finish:
```bash
TS=$(date +%Y%m%d-%H%M%S)
/Users/trankhoa/.local/bin/postman collection run postman/Discount/Discount.postman_collection.json \
  -e postman/Discount/Discount.postman_environment.json --verbose \
  > postman/Discount/history/run-$TS.cli.txt
cd postman/Discount && python3 cli_to_history.py history/run-$TS.cli.txt \
  && python3 history_to_md.py history/run-$TS.json
```

`postman/Discount/history/` is **not committed**, because the `.cli.txt` and `.json` files contain real login tokens. Share only the `.md` report.

## 6. Postman collections

| Collection | Where | Use |
|---|---|---|
| `Discount.postman_collection.json` + environment | repo: `postman/Discount/` | Automated suite with 93 requests in folders `00 Auth` to `99 Cleanup`. It cleans up after itself |
| **Spring → Mini_OTA** | Postman workspace "Khoa 3Đ's Workspace" | Requests for manual testing. Run `Discount → 0. Login admin` first. It saves `{{token}}`, and the other requests use it |

Collection variables in the Spring collection:

| Variable | Set by |
|---|---|
| `token` | `Discount → 0. Login admin` |
| `discountId` | `Discount → Create` |
| `bookingId`, `payableAmount` | `Booking → Reserve` |
| `sepayWebhookApiKey` | You, by hand. Copy it from `.env` |

## 7. Postman MCP (from Claude Code)

The MCP server `postman` lets Claude Code read and edit your Postman workspace directly. These are the tools used so far:

| Tool | Used for |
|---|---|
| `getWorkspaces`, `getCollections`, `getCollection` | Finding the workspace and the Spring collection |
| `getCollectionFolder`, `getCollectionRequest` | Reading the existing requests before rewriting them |
| `updateCollectionRequest` | Rewriting requests in place (URL, body, auth, tests, description) |
| `createCollectionRequest` | Adding missing requests (Login admin, Lookup, SePay Webhook, ...) |
| `createCollection`, `deleteCollection` | Creating and removing a separate test collection |
| `deleteCollectionRequest`, `deleteCollectionFolder` | Removing requests. Claude Code's permission check may block these. To allow them, add a permission rule in settings |

## 8. Test accounts (seeded by `StartupRunner`)

| Account | Password | Notes |
|---|---|---|
| `admin@gmail.com` | `123456` | System admin (`hotelId = 0`), has every permission |
| `utkim113@gmail.com` | `123456` | Owner. **Has no hotel** by default, so owner-only tests are skipped until you assign one |
