# Test report — User search & email-domains

Run date: 2026-12-01 · Branch: `khoa` · Orchestrator: `.claude/agents/Searching/Agents-Searching.md`

Features under test:
- **Track A** — `GET /api/v1/admin/users/email-domains` (spec: `email-domain.md`, test spec: `email-domain-testing.md`)
- **Track B** — `GET /api/v1/admin/users` filtered search + `GET /api/v1/admin/roles/options` (spec: `UserfilterImplement.md`, test spec: `UsersFilterTesting.md`)

Feature docs: [user-search.md](user-search.md)

## Summary

| Suite | Total cases | PASS | ADAPTED (passed, changed assertion) | SKIPPED | FAIL |
|---|---|---|---|---|---|
| Track A — `UserEmailDomainsIntegrationTest` (35 spec cases) | 35 | 24 | 7 | 4 | 0 |
| Track B — `UserSearchIntegrationTest` (53 spec cases + 3 extra; 38 JUnit tests) | 56 | 36 | 3 | 8 skipped + 9 covered by Track A | 0 |
| Postman / Postman CLI run (`Users › Searching`) | 13 requests / 32 assertions | 13 / 32 | – | – | 0 |
| Full project suite on merged `khoa` | 510 tests | 498 | – | 4 (Track A skips) | **8 (pre-existing, see below)** |

- All new tests passed on their **first run**. No implementation bug was found, so **0 of the 6 allowed fix rounds were used**.
- The one Postman failure on the first run was a bug in the test script itself: it used JavaScript string ordering, which differs from MySQL collation. The script was fixed and is counted as PASS.
- Every test runs against the **local dev MySQL** inside a rolled-back transaction. That was your decision, and it is the main reason some cases are skipped or adapted (see [Cases that could not be tested](#cases-that-could-not-be-tested)).

## Track A — `GET /api/v1/admin/users/email-domains`

Test file: `src/test/java/com/Mini_OTA/rebuild/services/User/UserEmailDomainsIntegrationTest.java`
Gradle: `tests=35, failures=0, errors=0, skipped=4`

Dev DB state during the run: 134 users, domains `gmail.com` (2 users) and `miniota.local` (132). The DB was left clean afterwards.

| # | Case | Result | Note |
|---|---|---|---|
| 1 | Base seed → 4 domains, 200 | ADAPTED | Dev DB has other domains, so the test checks that all 4 seeded domains are present and the list is well-formed, not the exact list |
| 2 | gmail.com appears once | PASS | |
| 3 | Sorted A–Z | PASS | Whole list, including pre-existing domains |
| 4 | Size = 4 (no duplicates) | ADAPTED | Checks there are no duplicates in the whole list and each seeded domain appears exactly once |
| 5 | Empty users table → `[]` | **SKIPPED** | Not possible on the dev DB (see below) |
| 6 | Only `x@outlook.com` → `["outlook.com"]` | **SKIPPED** | Not possible on the dev DB; #21 covers outlook.com appearing |
| 7 | `levand@GMAIL.COM` merges into gmail.com | PASS | |
| 8 | `mixed@GmAiL.cOm` merges | PASS | |
| 9 | Trailing space merges | PASS | Also checked on a unique domain |
| 10 | `ABC@NEWDOMAIN.VN` is lowercased | PASS | |
| 11 | mail.company.vn ≠ company.vn | PASS | |
| 12 | `sub.domain.co.uk` kept as is | PASS | |
| 13 | `first.last+tag@gmail.com` | PASS | |
| 14 | `a_b@company.vn` | PASS | |
| 15 | `weird@a@b.com` → `b.com` | PASS | |
| 16 | NULL email excluded | PASS | Inserted with JDBC |
| 17 | `""` excluded | PASS | |
| 18 | `invalidemail` excluded | PASS | |
| 19 | `abc@` excluded | PASS | Also `x@ ` (only whitespace after '@') |
| 20 | `@gmail.com` excluded | ADAPTED | gmail.com already exists in the dev DB, so exclusion is shown with a unique `@noLocal-<tag>.vn` |
| 21 | Add `x@outlook.com` → included | PASS | |
| 22 | Delete the only yahoo user → gone | PASS | Deletes only the seeded row |
| 23 | Delete one of two gmail users → still there | ADAPTED | Always true on the dev DB, which has real gmail users, so it is also tested on a unique domain |
| 24 | yahoo → hotmail update | PASS | |
| 25 | Soft-delete the only yahoo user | **SKIPPED** | User has no soft delete |
| 26 | Soft-delete one gmail user | **SKIPPED** | User has no soft delete |
| 27 | No token → 401 | PASS | |
| 28 | Invalid / expired token → 401 | PASS | Real expired HS512 JWT, a garbage string, and a tampered signature |
| 29 | No `USER_READ_ALL` → 403 | PASS | |
| 30 | With `USER_READ_ALL` → 200 | PASS | |
| 31 | Content-Type is JSON | PASS | |
| 32 | POST/PUT/DELETE → 405 | ADAPTED (deviation) | POST → 405. PUT/DELETE → **400**, because the path matches the existing `PUT/DELETE /admin/users/{id}` and `email-domains` is not a Long |
| 33 | Extra query params ignored | PASS | |
| 34 | Every element non-blank, no '@' or space | PASS | |
| 35 | 1,000 users across 50 domains | ADAPTED | All 50 tagged domains present once and sorted; the test cannot assert the total is exactly 50 |

## Track B — `GET /api/v1/admin/users` (search) and `GET /api/v1/admin/roles/options`

Test file: `src/test/java/com/Mini_OTA/rebuild/services/User/UserSearchIntegrationTest.java`
Gradle: `tests=38, failures=0, errors=0`

Isolation: the caller has a test role at level 700 with `USER_READ_ALL`. Seeded users get test roles at levels 701/702/703. Dev users are all at levels 1–2, so they are hidden by the role hierarchy, which lets the search cases assert **exact** sets and totals.

| # | Case | Result | Note |
|---|---|---|---|
| 1–3 | emailDomain auto-set on save / update | **SKIPPED** | No `email_domain` column (your decision) |
| 4 | No params → all 6 | PASS | Exact set, total 6 |
| 4b | User with no role is never returned | PASS (extra) | Effect of keeping the role-hierarchy filter |
| 5 | emailName=nguyen | PASS | |
| 6 | emailDomain=gmail.com | PASS | |
| 7 | roleId=USER | PASS | |
| 8 | emailName + emailDomain | PASS | |
| 9 | emailName + roleId | PASS | |
| 10 | emailDomain + roleId | PASS | |
| 11 | All three → empty | PASS | |
| B1 | `emailDomain=@gmail.com` same as #6 | PASS (extra) | |
| B2 | `emailDomain=company.vn` excludes `hr@mail.company.vn` | PASS (extra) | |
| 12 | emailName empty | PASS | |
| 13 | emailName whitespace | PASS | |
| 14 | emailDomain empty | PASS | |
| 15 | NGUYEN (case-insensitive) | PASS | |
| 16 | Padded " nguyen " | PASS | |
| 17 | Gmail.COM | PASS | |
| 18 | Padded " gmail.com " | PASS | |
| 19 | Full email as emailName | PASS | |
| 20 | `van` → empty (prefix only) | PASS | |
| 21 | `a_b` → only a_b (underscore escaped) | PASS | |
| 22 | `a%` → empty (percent escaped) | PASS | |
| 23 | emailDomain=abc.xyz → empty, 200 | PASS | |
| 24 | roleId=999999 → empty, 200 | PASS | |
| 25 | roleId=abc → 400 | PASS | `{"statuscode":400,"message":"Call API failed","error":"roleId must be a number"}` |
| 26 | `emailname` (wrong case) ignored | PASS | |
| 27 | First page, size 2 → 2 items, total 6, 3 pages | ADAPTED | Paging is one-indexed: sent as `page=1`. `page=0` is also the first page |
| 28 | page=999 → empty, total 6 | ADAPTED | One-indexed |
| 29 | size=100000 → capped at 100 | PASS | |
| 30 | gmail, sort asc, size 2 | PASS | Exact order |
| 31 | gmail, sort desc | PASS | Exact order |
| 32 | roleId=USER, second page | ADAPTED | One-indexed: sent as `page=2` |
| 33 | ManyToMany duplicate check | **SKIPPED** | User–Role is ManyToOne |
| 34–35 | Soft delete | **SKIPPED** | No soft delete |
| 36 | Soft delete + email-domains | **SKIPPED** | No soft delete; email-domains is covered by Track A |
| 37–45 | Section F (email-domains) | Covered by Track A | See the Track A table |
| 46 | roles/options items have only id, name | PASS | |
| 47 | No roles → `[]` | **SKIPPED** | Not possible on the dev DB |
| 48 | No token → 401 | PASS | Both endpoints |
| 49 | Invalid / expired token → 401 | PASS | Garbage string and a real expired JWT |
| 50 | No `USER_READ_ALL` → 403 | PASS | Both endpoints |
| 51 | With `USER_READ_ALL` → 200 | PASS | Both endpoints |
| 52 | No `ResUserPagniate` / `fetch_all_permission` left | PASS | grep finds nothing |
| 53 | Full existing suite still passes | PASS* | No new failures; *8 failures existed before this change (see below) |

## Cases that could not be tested

| Case | Why it could not be tested | What would be needed |
|---|---|---|
| A#5 — empty users table → `[]` | Tests use the shared dev MySQL, which has 134 real users. Deleting them is not acceptable. | An isolated DB per test run (e.g. Testcontainers MySQL) |
| A#6 — only one user → exactly `["outlook.com"]` | The result always includes the dev DB's real domains, so an exact single-element list is impossible | Isolated DB |
| A#25, A#26, B#34, B#35, B#36 — soft delete | `User` has no soft-delete flag (`deleted` / `isDeleted` / `status`) | Only relevant if soft delete is added later |
| B#1–3 — emailDomain auto-set | You decided not to add an `email_domain` column; the domain filter works directly on `users.email` | Not applicable |
| B#33 — user with 2 roles appears once | `User.roleEntity` is ManyToOne, so a user cannot have 2 roles | Not applicable |
| B#47 — no roles → `[]` | The dev DB's roles (ADMIN/OWNER/STAFF/CUSTOMER) are needed by the app and existing tests | Isolated DB |

### Adapted cases (passed, but with weaker or changed assertions)

| Case | Original expectation | What was asserted instead | Reason |
|---|---|---|---|
| A#1, A#4 | Exact list / size 4 | Seeded domains each present once; no duplicates; sorted | Dev DB has other domains |
| A#20 | `@gmail.com` adds nothing | Shown with a unique domain | gmail.com already exists in the dev DB |
| A#23 | gmail.com still present after deleting one | Also verified on a unique domain | Always true on the dev DB |
| A#32 | 405 for POST/PUT/DELETE | POST 405, PUT/DELETE 400 | Path collides with the existing `/admin/users/{id}` handlers |
| A#35 | Exactly 50 domains | All 50 tagged domains present once | Dev DB has other domains |
| B#27, B#28, B#32 | page=0 = first page, page=1 = second | page=1 = first, page=2 = second | `spring.data.web.pageable.one-indexed-parameters=true` |

## Failures

**No test written for this feature failed.**

Full suite: **8 failures, all present before this change**. The baseline run on `khoa` before any edits had 12 failures out of 437 tests. This change fixed 4 of them: the `UserGetAllPermission*` tests, whose `newUser(role)` helper never assigned the role. The other 8 are unrelated to this feature and were not touched:

| Test | Cause (pre-existing) |
|---|---|
| `GuestUserCreationIntegrationTest.shouldCreateUserAfterOtpVerification` | Duplicate `admin@gmail.com` in the dev DB |
| `UserDeleteLocalTest` (2 tests) | Mockito `UnnecessaryStubbingException` (stale stubs) |
| `UserUpdateAllIntegrationTest` (2 tests) | Stale role-level setup |
| `UserUpdateAllLocalTest` (2 tests) | Stale role-level setup |
| `UserUpdateOwnLocalTest.update_own_local` | Stale test |

Fix-round log: none were needed (0 of 6).

## Postman run

Location: Postman collection **Spring** → folder `Mini_OTA › Users › Searching`. There is no collection named "Mini-OTA".
The Postman CLI was not logged in, so the folder was exported and run locally with the Postman CLI (v1.73.0): **13 requests, 32 assertions, 0 failures.**

| Request | Status | Result |
|---|---|---|
| Get email domains | 200 | `["gmail.com","miniota.dev","miniota.local"]` (sorted, lowercase, unique) |
| Search users (no filter) | 200 | total 134, pageSize 20, no ROLE_ADMIN rows (hierarchy) |
| emailName=nguyen | 200 | 0 rows (no such dev users) |
| emailName=SEED.Owner1 | 200 | Case-insensitive prefix match |
| emailDomain=gmail.com | 200 | 1 row |
| emailDomain=@gmail.com | 200 | 1 row (same) |
| roleId=2 | 200 | 133 rows, all role 2 |
| Combined filters | 200 | 0 rows |
| page=1&size=5&sort=email,asc | 200 | current 1, pageSize 5, total 134, totalPages 27 |
| Get role options | 200 | `[{id:1,ROLE_ADMIN},{2,ROLE_OWNER},{3,ROLE_STAFF},{4,CUSTOMER}]` |
| roleId=abc | 400 | `"roleId must be a number"` |
| No token | 401 | |
| No permission (CUSTOMER) | 403 | |
