# UserController

Base path: `/api/v1`
Source: [UserController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/UserController.java)

Account registration and management. Passwords are BCrypt-hashed server-side.

## `POST /api/v1/users`

- **Auth:** Public (registration)
- **Body:**
  ```json
  {
    "fullName": "Jane Doe",
    "username": "janedoe",
    "email": "jane@example.com",
    "password": "P@ssw0rd!",
    "phone": "0912345678"
  }
  ```
  `fullName`, `username`, `email`, `password`, `phone` are required; `email` must be valid; `phone` must match `^\+?[0-9]{10,15}$`.
- **Response** — `data`: created user as [`ResUser`](../../src/main/java/com/Mini_OTA/rebuild/domain/response/Users/ResUser.java):
  ```json
  {
    "id": 5,
    "email": "jane@example.com",
    "fullName": "Jane Doe",
    "username": "janedoe",
    "phone": "0912345678",
    "createdAt": "2026-08-24T10:00:00Z",
    "updatedAt": "2026-08-24T10:00:00Z",
    "createdBy": null,
    "updatedBy": null
  }
  ```

## `GET /api/v1/users/{id}`

- **Auth:** `USER_READ`
- **Path param:** `id` (Long)
- **Response** — `data`: `ResUser` (see above).

## `GET /api/v1/users`

- **Auth:** `USER_READ`
- **Query params:** standard Spring `Pageable` (`page`, `size`, `sort`) — note `page` is **1-indexed** — plus an optional `filter` query param (turkraft spring-filter syntax) applied as a `Specification<User>`, e.g. `?filter=email=='jane@example.com'`.
- **Response** — `data`: [`ResUserPaginate`](../../src/main/java/com/Mini_OTA/rebuild/domain/response/Users/ResUserPaginate.java):
  ```json
  {
    "meta": { "current": 1, "pageSize": 10, "totalPages": 3, "total": 25 },
    "result": [ { "id": 1, "email": "admin@gmail.com", "...": "..." } ]
  }
  ```

## `GET /api/v1/admin/users`

> Frontend integration (types, fetch client, React example): [UserSearchFrontend.md](UserSearchFrontend.md).

- **Auth:** `USER_READ_ALL`
- **Handler:** `UserController.searchUsers(@ModelAttribute UserSearchRequest req, Pageable pageable)` → `UserService.searchUsers`
- **Query params** (all optional, AND-ed, blank values ignored):
  - `emailName` — case-insensitive **contains** match on the part before `@`
    (`van` and `113` match `nguyenvana@…` / `utkim113@…`; `gmail` matches
    nothing by itself). If the text contains `@`, the whole email is searched.
  - `emailDomain` — case-insensitive **exact** domain, `gmail.com` or `@gmail.com`.
  - `roleId` — exact role id (non-number → `400 "roleId must be a number"`;
    a role at or above the caller's level → `403 "You don't have permission
    to view users of this role"`; unknown id → empty page). Take the ids
    from [`GET /api/v1/roles`](RoleController.md#get-apiv1roles).
  - `page` (**1-indexed**, default 1), `size` (default 20, max 100), `sort` (e.g. `email,asc`).
- Only users whose role `level` is greater than the caller's (lower
  privilege) are listed; users without a role are never listed.
- **Response** — `data`: [`ResUserPaginate`](../../src/main/java/com/Mini_OTA/rebuild/domain/response/Users/ResUserPaginate.java)
  (`meta {current, pageSize, totalPages, total}` + `result` of `ResUser`).
- Full rules and examples: [user-search.md](../modules/search/user-search.md#get-apiv1adminusers).

## `GET /api/v1/admin/users/email-domains`

- **Auth:** `USER_READ_ALL`
- **Response** — `data`: distinct email domains of all users, lowercased,
  sorted A–Z, e.g. `["gmail.com", "miniota.dev"]`.
- Details: [user-search.md](../modules/search/user-search.md#get-apiv1adminusersemail-domains).

## `DELETE /api/v1/users/{id}`

- **Auth:** `USER_DELETE`
- **Path param:** `id` (Long)
- **Response:** `200`, no body.

## `PUT /api/v1/admin/users/{userId}`

- **Auth:** `USER_UPDATE_ALL` — an admin/staff editing another user's profile.
  Caller may not touch themself, nor a target whose role is at the same or a
  stronger rank than the caller's own (smaller `Role.level` = stronger).
- **Path param:** `userId` (Long)
- **Body** — every field optional/partial-update: `null`/blank/absent means
  "leave this field as-is" (no way to clear a field back to empty through
  this endpoint):
  ```json
  {
    "email": "jane@example.com",
    "password": "NewP@ssw0rd!",
    "phone": "0912345678",
    "fullName": "Jane D.",
    "username": "janedoe",
    "hotelId": 3,
    "roleId": 2
  }
  ```
  - `hotelId`: the real hotel to put this user in charge of. `0` (the
    internal "Hệ thống" sentinel hotel) is rejected — reserved for the
    system admin account only.
  - `roleId`: replaces the user's role outright (ids from
    [`GET /api/v1/roles`](RoleController.md#get-apiv1roles)). Rejected if the
    target role's level is at or above the caller's own level — same
    same-or-stronger-rank rule `RoleController` enforces for role
    create/update. There used to be a separate
    `POST /api/v1/users/{userId}/roles` endpoint for this (accepting
    `{"roleIds": [...]}` against the old User↔Role many-to-many mapping and
    with no rank check at all) — removed once User↔Role became a real
    one-to-many (`users.role_id`); role assignment now goes through this
    same request as every other profile field.
  - Rejects with `400 "Nothing change"` if nothing in the body actually
    differs from the stored user.
- **Response** — `data`: updated `ResUser`, including `roleId`/`roleName` and
  `hotelId`.
