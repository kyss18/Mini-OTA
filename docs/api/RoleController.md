# RoleController

Base path: `/api/v1/roles`
Source: [RoleController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/RoleController.java)

Manages `Role` entities — named bundles of permissions that get assigned to users. See [PermissionController](PermissionController.md) for the available permission catalog, and [UserController](UserController.md#post-apiv1usersuseridroles) for assigning roles to a user.

## `POST /api/v1/roles`

- **Auth:** `ROLE_CREATE`
- **Body:**
  ```json
  {
    "roleName": "MANAGER",
    "description": "Hotel manager",
    "level": 2,
    "permissionIds": [1, 2, 3]
  }
  ```
  `roleName`, `level` (must be ≥ 1), and `permissionIds` are required. `permissionIds` are ids from the [Permission catalog](PermissionController.md).
- **Response** — `data`: the created `Role`, `201 Created` — response envelope reports `200` status text from `@ApiMessage` regardless; the HTTP status itself is not explicitly set by this endpoint (defaults to `200`).

## `GET /api/v1/roles`

- **Auth:** `ROLE_READ`
- **Response** — `data`: array of the `Role`s **below the caller** (role
  `level` number greater than the caller's own; bigger number = less
  privilege), ordered by `level` ascending. Each item has `id`, `roleName`,
  `description`, `active`, `isDefault`, `level` and its `permissions` set.
  Roles without any permission are not listed. A caller with no role gets
  `403 "You don't have a role"`.
- Also feeds the "Role" filter of the admin user search
  ([UserSearchFrontend.md](UserSearchFrontend.md)): every role returned
  here is a valid `roleId` for `GET /api/v1/admin/users`.

## `GET /api/v1/roles/{roleId}`

- **Auth:** `ROLE_READ`
- **Path param:** `roleId` (Long)
- **Response** — `data`: the matching `Role`.

## `PATCH /api/v1/roles/{roleId}`

- **Auth:** `ROLE_UPDATE`
- **Status:** not yet implemented — currently always returns `null` data regardless of input. Body/behavior should not be relied on yet.

## `DELETE /api/v1/roles/{roleId}`

- **Auth:** `ROLE_DELETE`
- **Path param:** `roleId` (Long)
- **Response:** `200`, no body.

## `PUT /api/v1/roles/{roleId}/permissions`

- **Auth:** `ROLE_ASSIGN_PERMISSION`
- **Purpose:** replaces (not merges) the full permission set of a role.
- **Path param:** `roleId` (Long)
- **Body:**
  ```json
  { "permissionIds": [1, 4, 7] }
  ```
- **Response** — `data`: the updated `Role` with its new `permissions` set.
