# Admin user search (email name / email domain / role filters)

Admin "Quản lý user" list with three optional filters, plus two small
endpoints that feed the filter dropdowns. Plain MySQL + JPA Criteria
(`Specification`), no Elasticsearch.

Specs this was built from: [email-domain.md](email-domain.md),
[UserfilterImplement.md](UserfilterImplement.md). Test plans:
[email-domain-testing.md](email-domain-testing.md),
[UsersFilterTesting.md](UsersFilterTesting.md). Test results:
[test-report.md](test-report.md).

## Frontend flow

1. On page load, call `GET /api/v1/admin/users/email-domains` → fill the
   "Email domain" dropdown (e.g. `gmail.com`, `miniota.dev`, ...).
2. Call `GET /api/v1/admin/roles/options` → fill the "Role" dropdown.
3. The admin types part of an email, picks e.g. `@gmail.com` and/or a role,
   and the page calls `GET /api/v1/admin/users?emailName=...&emailDomain=gmail.com&roleId=...&page=1&size=20`.
4. Any filter left empty is simply not sent (or sent blank) and is ignored.

## Code map

| Piece | File |
|---|---|
| Endpoints | [`UserController`](../../../src/main/java/com/Mini_OTA/rebuild/controller/UserController.java) — `searchUsers`, `getEmailDomains`, `getRoleOptions` |
| Search logic | [`UserService.searchUsers`](../../../src/main/java/com/Mini_OTA/rebuild/service/UserService.java), [`UserSpecification.search`](../../../src/main/java/com/Mini_OTA/rebuild/specification/UserSpecification.java) |
| Domain list | `UserService.getEmailDomains` → [`UserRepository.findDistinctEmailDomains`](../../../src/main/java/com/Mini_OTA/rebuild/repository/UserRepository.java) (native query) |
| Role list | [`RoleService.getRoleOptions`](../../../src/main/java/com/Mini_OTA/rebuild/service/RoleService.java) |
| Query params DTO | [`UserSearchRequest`](../../../src/main/java/com/Mini_OTA/rebuild/domain/request/Users/UserSearchRequest.java) (`emailName`, `emailDomain`, `roleId`) |
| Responses | [`ResUserPaginate`](../../../src/main/java/com/Mini_OTA/rebuild/domain/response/Users/ResUserPaginate.java), [`ResUser`](../../../src/main/java/com/Mini_OTA/rebuild/domain/response/Users/ResUser.java), [`ResRoleOption`](../../../src/main/java/com/Mini_OTA/rebuild/domain/response/Role/ResRoleOption.java) |
| 400 messages for bad query params | [`Global_exception`](../../../src/main/java/com/Mini_OTA/rebuild/error/Global_exception.java) (`bind_exception`, `type_mismatch`, `fieldErrorMessage`) |
| Page size cap | `spring.data.web.pageable.max-page-size=100` in [`application.properties`](../../../src/main/resources/application.properties) |

**No database change / no migration.** The spec proposed a stored
`users.email_domain` column; it was intentionally not implemented (owner's
decision). Both the domain filter and the domain list are computed from
`users.email` at query time.

## Response envelope

Every response uses the project envelope (`RestResponse`):
`statuscode`, `message`, `data`, `error`. On success `message` is the
endpoint's `@ApiMessage` text and `error` is `null`; on failure `data` is
`null` and the detail is in `error`.

All three endpoints require a bearer token whose role has the
**`USER_READ_ALL`** permission.

---

## `GET /api/v1/admin/users/email-domains`

Distinct email domains of all users, for the domain dropdown.

- **Auth:** `USER_READ_ALL`
- **Params:** none
- **Rules:**
  - domain = text after the **last** `@`, trimmed and lowercased;
  - distinct, sorted A–Z (MySQL collation order);
  - rows are skipped when `email` is `NULL`, empty, has no `@`, has nothing
    before the `@`, or has nothing (or only spaces) after it;
  - not filtered by the role-hierarchy rule — it lists domains of every user.
- **SQL** (native MySQL, because JPQL has no `SUBSTRING_INDEX`):
  ```sql
  SELECT DISTINCT LOWER(TRIM(SUBSTRING_INDEX(email, '@', -1))) AS domain
  FROM users
  WHERE email LIKE '%_@_%'
    AND TRIM(SUBSTRING_INDEX(email, '@', -1)) <> ''
  ORDER BY domain ASC
  ```
- **Request:**
  ```bash
  curl -s http://localhost:8080/api/v1/admin/users/email-domains \
    -H "Authorization: Bearer $TOKEN"
  ```
- **200:**
  ```json
  {
    "statuscode": 200,
    "message": "get all email domains",
    "data": ["gmail.com", "miniota.dev", "miniota.local"],
    "error": null
  }
  ```
  An empty table returns `"data": []`.

## `GET /api/v1/admin/users`

Paginated user list with optional filters. (Before this change the same
path took only `Pageable`; existing callers without filters get the same
result as before.)

- **Auth:** `USER_READ_ALL`
- **Query params** (all optional):

  | Param | Type | Meaning |
  |---|---|---|
  | `emailName` | string | Case-insensitive **prefix** of the email. |
  | `emailDomain` | string | Case-insensitive **exact** domain; `gmail.com` and `@gmail.com` are the same. |
  | `roleId` | number | Exact role id (from `/admin/roles/options`). |
  | `page` | number | **1-indexed** page, default 1. |
  | `size` | number | Page size, default 20, max 100. |
  | `sort` | string | `field,asc\|desc`, e.g. `sort=email,asc`. Repeatable. |

### Filter rules

- Filters are combined with **AND**. Blank or whitespace-only values are
  ignored, so `?emailName=&emailDomain=` behaves like no filter.
  `emailDomain=@` alone is also ignored.
- Filtering happens in the SQL query, before pagination and sorting, so
  `meta.total` is the number of matching users.
- **`emailName`** — trimmed, lowercased, matched as
  `LOWER(email) LIKE '<value>%'`. It is prefix-only:
  `emailName=nguyen` matches `nguyenvana@gmail.com`, but `emailName=van`
  does **not**. `%`, `_` and `\` in the value are escaped and matched
  literally (`a_b` does not match `abc@...`; `%` does not match everything).
- **`emailDomain`** — trimmed, lowercased, one leading `@` removed, then
  matched as `LOWER(TRIM(email)) LIKE '%@<domain>'`. Anchored on the `@`,
  so it is an exact domain match: `company.vn` does **not** match
  `hr@mail.company.vn`, and `gmail.com` does not match `gmail.com.vn`.
  It is matched against `users.email` (there is no `email_domain` column).
- **`roleId`** — `role.id = roleId`. A non-numeric value gives 400
  (see below).

### Role-hierarchy visibility (unchanged from the old endpoint)

- The caller only sees users whose role `level` number is **greater** than
  the caller's own (a bigger number = less privilege; ADMIN is level 1).
  An admin therefore never sees other admins.
- Users **without a role** are never listed (inner join on the role).
- The filters are AND-ed on top of this rule. Because
  `/admin/roles/options` returns every role, picking a role at or above
  your own level (e.g. ADMIN as an admin) returns an empty page, not an
  error.

### Pagination

- `page` is **one-indexed**
  (`spring.data.web.pageable.one-indexed-parameters=true`); `page=0` is
  also treated as the first page.
- `size` defaults to 20; values above 100 are capped to 100
  (`spring.data.web.pageable.max-page-size=100`).
- `meta`: `current` (1-based page), `pageSize`, `total` (matching users),
  `totalPages`. A page past the end returns `result: []` with the correct
  `total`.

### Examples

```bash
# all visible users, first page
curl -s "http://localhost:8080/api/v1/admin/users" -H "Authorization: Bearer $TOKEN"

# gmail users whose email starts with "nguyen", role 4, sorted by email
curl -s "http://localhost:8080/api/v1/admin/users?emailName=nguyen&emailDomain=@gmail.com&roleId=4&page=1&size=20&sort=email,asc" \
  -H "Authorization: Bearer $TOKEN"
```

**200** (`?page=1&size=5&sort=email,asc`; `meta` is from the Postman run, the user row is illustrative and only one of the 5 is shown):
```json
{
  "statuscode": 200,
  "message": "get all user",
  "data": {
    "meta": { "current": 1, "pageSize": 5, "totalPages": 27, "total": 134 },
    "result": [
      {
        "id": 12,
        "email": "seed.owner1@miniota.dev",
        "fullName": "Seed Owner 1",
        "username": "seedowner1",
        "phone": "0900000001",
        "roleId": 2,
        "roleName": "OWNER",
        "hotelId": 3,
        "createdAt": "2026-11-20T08:00:00Z",
        "updatedAt": "2026-11-20T08:00:00Z",
        "createdBy": null,
        "updatedBy": null
      }
    ]
  },
  "error": null
}
```

No match → `"meta": { "current": 1, "pageSize": 20, "totalPages": 0, "total": 0 }, "result": []`.

## `GET /api/v1/admin/roles/options`

Role dropdown for the filter: id + name only (no permissions, no users).

- **Auth:** `USER_READ_ALL`
- **Params:** none
- **Order:** by `level` ascending, then name.
- Returns **all** roles; it does not apply the role-hierarchy rule (see the
  note above about empty pages).
- **Request:**
  ```bash
  curl -s http://localhost:8080/api/v1/admin/roles/options -H "Authorization: Bearer $TOKEN"
  ```
- **200:**
  ```json
  {
    "statuscode": 200,
    "message": "get role options",
    "data": [
      { "id": 1, "name": "ADMIN" },
      { "id": 2, "name": "OWNER" },
      { "id": 3, "name": "STAFF" },
      { "id": 4, "name": "CUSTOMER" }
    ],
    "error": null
  }
  ```

---

## Errors (all three endpoints)

| Status | When | Body |
|---|---|---|
| 400 | `roleId` (or another numeric param) is not a number, e.g. `?roleId=abc` | `{"statuscode":400,"message":"Call API failed","data":null,"error":"roleId must be a number"}` |
| 401 | missing, malformed or expired token | `{"statuscode":401,"message":"Token incorrect","data":null,"error":"Access Denied"}` (observed in the Postman run) |
| 403 | valid token without `USER_READ_ALL` (e.g. a CUSTOMER) | `{"statuscode":403,"message":"Call API failed","data":null,"error":"Access Denied"}` |

### Known behavior: other methods on `/admin/users/email-domains`

- `PUT` and `DELETE /api/v1/admin/users/email-domains` return **400**: they
  are routed to the existing `PUT /admin/users/{userId}` and
  `DELETE /admin/users/{id}` handlers, and `"email-domains"` fails the
  numeric id conversion (`"... must be a number"`). Nothing is modified.
- `POST /api/v1/admin/users/email-domains` returns **405**.

## Renames done in this change

| Before | After |
|---|---|
| `ResUserPagniate` (class) | `ResUserPaginate` |
| `UserService.fetch_all_permission` | `UserService.searchUsers` |
| `UserController.getUserAllPermission` | `UserController.searchUsers` |

## Postman

- Workspace **"Khoa 3Đ's Workspace"** → collection **Spring** → folder
  `Mini_OTA › Users › Searching` (13 requests: email domains, search without
  filter, `emailName`, case-insensitive `emailName`, `emailDomain` with and
  without `@`, `roleId`, combined filters, pagination + sort, role options,
  `roleId=abc` → 400, no token → 401, no permission → 403).
- Collection variables used by the folder:
  - `baseUrl` — `http://localhost:8080`
  - `token` — admin JWT (log in as the seeded admin via `POST /api/v1/auth/login`)
  - `tokenNoPermission` — JWT of a CUSTOMER user (no `USER_READ_ALL`)
- Run it either:
  - in the Postman app: Collection Runner → select the `Searching` folder → Run; or
  - with the Postman CLI (requires `postman login` first):
    ```bash
    /Users/trankhoa/.local/bin/postman collection run <collection-id> \
      -i <Searching-folder-id> \
      --env-var baseUrl=http://localhost:8080 \
      --env-var token=<admin JWT> \
      --env-var tokenNoPermission=<customer JWT>
    ```
- Never save real tokens or passwords into the collection or into docs.

## Tests

- [`UserEmailDomainsIntegrationTest`](../../../src/test/java/com/Mini_OTA/rebuild/services/User/UserEmailDomainsIntegrationTest.java) — `/admin/users/email-domains`.
- [`UserSearchIntegrationTest`](../../../src/test/java/com/Mini_OTA/rebuild/services/User/UserSearchIntegrationTest.java) — `/admin/users` filters, pagination, role options, security.
- Both are `@SpringBootTest` + MockMvc against the **local dev MySQL**
  (`.env` datasource), each test in a rolled-back transaction, so seeded
  rows never persist and existing rows are not modified. The MySQL server
  must be running.
- Run: `./gradlew test --tests '*UserEmailDomainsIntegrationTest' --tests '*UserSearchIntegrationTest'`
- Full results: [test-report.md](test-report.md).
