# UserController

Base path: `/api/v1`
Source: [UserController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/Users/UserController.java)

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
    "phone": "0912345678",
    "role": "CUSTOMER"
  }
  ```
  `fullName`, `username`, `email`, `password`, `phone` are required; `email` must be valid; `phone` must match `^\+?[0-9]{10,15}$`. `role` is one of `RoleEnum`: `CUSTOMER`, `ADMIN` (optional — defaults are service-controlled).
- **Response** — `data`: created user as [`ResUser`](../../src/main/java/com/Mini_OTA/rebuild/domain/response/Users/ResUser.java):
  ```json
  {
    "id": 5,
    "email": "jane@example.com",
    "fullName": "Jane Doe",
    "username": "janedoe",
    "phone": "0912345678",
    "role": "CUSTOMER",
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
- **Response** — `data`: [`ResUserPagniate`](../../src/main/java/com/Mini_OTA/rebuild/domain/response/Users/ResUserPagniate.java):
  ```json
  {
    "meta": { "page": 1, "pageSize": 10, "pages": 3, "total": 25 },
    "result": [ { "id": 1, "email": "admin@gmail.com", "...": "..." } ]
  }
  ```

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
