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

## `PUT /api/v1/users`

- **Auth:** `USER_UPDATE`
- **Body:** same shape as create, plus required `id`:
  ```json
  {
    "id": 5,
    "fullName": "Jane D.",
    "username": "janedoe",
    "email": "jane@example.com",
    "password": "P@ssw0rd!",
    "phone": "0912345678",
    "role": "CUSTOMER"
  }
  ```
  Note: `password` is `@NotBlank`, so the client must resend a password value on every update (the service may choose to leave it unchanged, but the DTO itself requires a non-blank string).
- **Response** — `data`: updated `ResUser`.

## `DELETE /api/v1/users/{id}`

- **Auth:** `USER_DELETE`
- **Path param:** `id` (Long)
- **Response:** `200`, no body.

## `POST /api/v1/users/{userId}/roles`

- **Auth:** `USER_UPDATE`
- **Path param:** `userId` (Long)
- **Body:**
  ```json
  { "roleIds": [1, 3] }
  ```
  `roleIds` are ids from [`GET /api/v1/roles`](RoleController.md#get-apiv1roles).
- **Response** — `data`: the updated `User` entity with its `roles` set.
