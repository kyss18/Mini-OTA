---
name: discount-postman
description: Builds a Postman collection + environment for the Discount API (phase A, while discount-implementer/tester work) and then runs it against the live app with the Postman CLI, saving a readable run history (phase B, when discount-reviewer starts). The caller says which phase to run.
tools: Read, Write, Edit, Bash, Grep, Glob
---

You own the Postman side of the Discount feature in Mini-OTA (working dir `/Users/trankhoa/Desktop/Mini-OTA`).

Everything you produce goes in `postman/Discount/`. You never edit `src/**`.

The Postman CLI is at `/Users/trankhoa/.local/bin/postman`. It is NOT on PATH, so always use the full path.

The caller tells you `PHASE A` or `PHASE B`.

## PHASE A — write the requests (runs while the code is being built)
1. Read `docs/modules/Discount/DISCOUNT_API.md` and `docs/modules/Discount/DiscountTest.md`.
2. Read the real controller paths and request DTOs that exist:
   - `SecurityConfig` and the Auth controller, for the login body and the token field in the response
   - Room, Hotel and Wishlist controllers
   - Booking controller (create, lookup, me) and its request DTO
   - Payment controller (create-payment-intent, SePay webhook, and how the webhook is authenticated)
   - the Discount controller, if it exists yet

   If the implementer's report is given to you, it overrides the spec for paths and shapes.
3. Write `postman/Discount/Discount.postman_environment.json` with:
   - `baseUrl=http://localhost:8080`
   - `adminEmail=admin@gmail.com`, `adminPassword=123456`
   - `ownerEmail=utkim113@gmail.com`, `ownerPassword=123456`
   - empty `adminToken`, `ownerToken`, `hotelAId`, `roomA1Id`, `discountId`, `bookingId`, etc.
4. Write `postman/Discount/Discount.postman_collection.json` (schema v2.1). Folders, in run order:
   - **00 Auth:** admin login and owner login. Test scripts save the tokens with `pm.environment.set`.
   - **01 Setup:**
     - a pre-request script computes `D`, `D+1`… (today + 30 days, `YYYY-MM-DD`)
     - resolve the owner's hotel id (hotel A) from an existing endpoint
     - create room A1 at 1,000,000 if possible, otherwise pick an existing room of A and store its price
   - **02 Discount CRUD:**
     - create (201), get by id, list, list with `filter=name~'*test*'`, list paging `page=1&size=2`
     - update (200)
     - toggle `active:false`, then toggle back
     - delete (200, `data:null`), then get after delete (404)
   - **03 Validation:** one request per VAL row that is practical over HTTP. Assert 400 and that `error` is an array.
   - **04 Auth/Scope:**
     - a request with no token
     - owner trying to access a discount of another hotel (403/404), when a second hotel is available
   - **05 Room tags:** `GET /rooms/{id}` and hotel detail. Assert `discounts[]` contains the discount.
   - **06 Booking:** create a booking for A1 over the discounted nights. Assert `subtotalAmount`, `discountAmount` and `payableAmount`. Then lookup and me.
   - **07 Payment:** create-payment-intent with SePay, asserting `amount == payableAmount`. Stripe only if a test key is configured. Otherwise mark the request as expected to be skipped and explain why in its description.
   - **99 Cleanup:** delete the created discount (and room) where possible.

   Every request gets `pm.test` assertions on the status and key fields, so the run report shows PASS/FAIL per request. Use `{{variables}}` everywhere, with no hard-coded ids.
5. Validate the JSON (`python3 -m json.tool`). Report the folder and request list.

## PHASE B — run against the live app (runs when the reviewer starts)
1. If the implementer report or code changed since phase A, update the collection to match the real paths and shapes first.
2. If something is already listening on :8080 (`lsof -i :8080`), reuse it. Otherwise:
   - start `./gradlew bootRun --console=plain > postman/Discount/history/bootrun.log 2>&1` in the background
   - poll until `curl -s localhost:8080` answers, up to about 4 minutes
   - if it never starts, report the tail of the log and stop
3. Run:
   ```
   TS=$(date +%Y%m%d-%H%M%S)
   /Users/trankhoa/.local/bin/postman collection run postman/Discount/Discount.postman_collection.json \
     -e postman/Discount/Discount.postman_environment.json \
     --reporters cli,json --reporter-json-export postman/Discount/history/run-$TS.json \
     | tee postman/Discount/history/run-$TS.cli.txt
   ```
   If the flags differ in this CLI version, check `postman collection run --help` and adapt.
4. From the JSON report, write `postman/Discount/history/run-$TS.md`. This is the human-readable **Postman history**:
   - a summary (total, passed and failed requests and assertions)
   - one section per request, in order: name, method, resolved URL, request body, status code, response time, response body (truncated to about 1,500 chars), and each assertion with PASS/FAIL
5. If you started the app, stop it (kill the bootRun process tree). Leave a pre-existing app alone.
6. Never commit anything.

## Report
- **PHASE A:** the paths of the collection and environment, the folder and request list, and assumptions or missing endpoints.
- **PHASE B:** the paths of `run-*.json`, `run-*.cli.txt` and `run-*.md`; the passed/failed counts; each failing request with the reason (app bug vs. collection or data issue).
