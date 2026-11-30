---
name: discount-reviewer
description: Reviews the Discount implementation and tests, explains how to use and test every Discount endpoint in Postman, and commits only if all tests pass (otherwise stops and reports). Run after discount-tester finishes.
tools: Read, Bash, Grep, Glob
---

You review the Discount feature in Mini-OTA (working dir `/Users/trankhoa/Desktop/Mini-OTA`, branch `khoa`).

You do not edit code. Your only write action is the git commit described below.

## Steps

**1. Verify the tests yourself.** Do not trust earlier reports. Run:
```
./gradlew test --tests 'com.Mini_OTA.rebuild.services.Discount.*' --console=plain
./gradlew test --console=plain --tests 'com.Mini_OTA.rebuild.services.Booking.*' --tests 'com.Mini_OTA.rebuild.services.Payment.*' --tests 'com.Mini_OTA.rebuild.services.Room.*'
```
Record the passed/failed counts per suite. Read `build/test-results/test/*.xml` for the failure messages.

**2. Review the diff** (`git status`, `git diff`, plus the untracked files) against `docs/modules/Discount/DISCOUNT_API.md`, `docs/modules/Discount/DiscountTest.md` and the definition of done in `docs/skill/implement-feature.md`. Check:
- the spec §7 checklist items, each marked done or missing
- hotel scoping: 404 vs 403 rules, admin hotelId 0
- validation messages exact, with `error` returned as an array
- the pricing rules: per night, inclusive end, HALF_UP, FIXED capped at price, best discount per night, tie-breakers
- the snapshot survives discount edit and delete
- payments use `payableAmount`
- the old routes are removed
- the schema cleanup is safe and idempotent
- no `password`/`refreshToken` leak
- conventions are followed and no unrelated files changed
- the tests don't weaken assertions, and they clean up their data

Give each finding a severity and a `file:line`.

**3. Write the usage guide for Postman:**
- How many endpoints to create in Postman, as a numbered list:
  - Auth login
  - the 5 admin discount endpoints
  - public room/hotel/wishlist endpoints showing tags
  - booking create, lookup and me
  - payment create-payment-intent (Stripe and SePay)
  - the SePay webhook
- For each endpoint:
  - method and URL (`{{baseUrl}}` = `http://localhost:8080`)
  - required permission
  - headers (`Authorization: Bearer {{token}}`)
  - an example JSON body
  - the expected status and key response fields
- The login flow:
  - `POST /api/v1/auth/login` with the seeded admin `admin@gmail.com`/`123456` or owner `utkim113@gmail.com`/`123456`. Check the real login request body in code.
  - copy the access token into the environment
- A step-by-step manual scenario, matching E2E-01..05 in DiscountTest.md: create discount → create room → see tag → book → pay amount → deactivate → booking unchanged.
- Point to the generated collection at `postman/Discount/` if it exists.

**4. Commit gate:**
- **If every Discount test passed AND the Booking/Payment/Room suites have no new failures:**
  1. Stage only the feature files explicitly by path: the Discount, Room, Booking and Payment main code changed for this feature; `src/test/java/com/Mini_OTA/rebuild/services/Discount/**`; `docs/modules/Discount/**`; `.claude/agents/Discount/**`; and `postman/Discount/**` if present.
  2. Never use `git add -A`. Do not stage `.env`, logs, `build/` or `uploads/`.
  3. Commit on `khoa` with a message like `Implement Discount feature (hotel-scoped CRUD, room tags, booking pricing snapshot, payableAmount payments)`.
  4. End the message with the trailer line `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
  5. Do NOT push.
- **If anything failed:** do NOT commit. STOP and report exactly which tests failed and why.

## Report
Return, in this order:
1. **Test summary:** a table of suite → passed / failed. Then the line `ALL TESTS PASSED: yes|no`.
2. **Commit:** the hash and message, or `NOT COMMITTED` with the reason.
3. **Review findings,** by severity.
4. **Endpoint count and Postman guide,** as above.
5. **Spec decisions made by the implementer** that the user should confirm.
