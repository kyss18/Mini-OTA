# PermissionController

Base path: `/api/v1/permissions`
Source: [PermissionController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/Role/PermissionController.java)

Read-only access to the permission catalog seeded at startup (see [StartupRunner](../../src/main/java/com/Mini_OTA/rebuild/component/StartupRunner.java)) — the full list of `MODULE_ACTION` strings usable in `permissionIds` when creating/editing a [Role](RoleController.md).

> **Note:** both endpoints below are currently stubs that return `null`. They are documented as designed (per their `@PreAuthorize`/mapping), but callers should not depend on a populated response yet.

## `GET /api/v1/permissions`

- **Auth:** `PERMISSION_READ`
- **Intended response** — `data`: array of `Permission` (`id`, `permissionName`, `module`).

## `GET /api/v1/permissions/{permissionId}`

- **Auth:** `PERMISSION_READ`
- **Path param:** `permissionId` — declared in the route but not currently bound to a method parameter.
- **Intended response** — `data`: a single `Permission`.

## Known permission names

Seeded permissions, grouped by module (`module` value in parentheses):

- **AMENITY** (`AMENITY`): `AMENITY_CREATE`, `AMENITY_READ`, `AMENITY_UPDATE`, `AMENITY_DELETE`
- **BOOKING** (`BOOKING`): `BOOKING_CREATE`, `BOOKING_VIEW_ALL`, `BOOKING_VIEW_OWN`, `BOOKING_CANCEL`
- **DISCOUNT** (`DISCOUNT`): `DISCOUNT_CREATE`, `DISCOUNT_READ`, `DISCOUNT_UPDATE`, `DISCOUNT_DELETE`
- **HOTEL** (`HOTEL`): `HOTEL_CREATE`, `HOTEL_READ`, `HOTEL_UPDATE`, `HOTEL_DELETE`
- **REVIEW** (`REVIEW`): `REVIEW_CREATE`, `REVIEW_READ`, `REVIEW_UPDATE`, `REVIEW_DELETE`
- **ROOM** (`ROOM`): `ROOM_CREATE`, `ROOM_READ`, `ROOM_UPDATE`, `ROOM_DELETE`
- **ROOM_IMAGE** (`ROOM_IMAGE`): `ROOM_IMAGE_CREATE`, `ROOM_IMAGE_DELETE`
- **ROOM_TYPE** (`ROOM_TYPE`): `ROOM_TYPE_CREATE`, `ROOM_TYPE_READ`, `ROOM_TYPE_UPDATE`, `ROOM_TYPE_DELETE`
- **USER** (`USER`): `USER_CREATE`, `USER_READ`, `USER_UPDATE`, `USER_DELETE`
- **VIEW** (`VIEW`): `VIEW_CREATE`, `VIEW_READ`, `VIEW_UPDATE`, `VIEW_DELETE`
- **WISHLIST** (`WISHLIST`): `WISHLIST_CREATE`, `WISHLIST_READ`, `WISHLIST_DELETE`
- **ROLE** (`ROLE`): `ROLE_CREATE`, `ROLE_READ`, `ROLE_UPDATE`, `ROLE_DELETE`, `ROLE_ASSIGN_PERMISSION`
- **PERMISSION** (`PERMISSION`): `PERMISSION_READ`

The seeded `ROLE_ADMIN` role holds every permission above. Use `GET /api/v1/roles` (with an admin token) to fetch the actual permission ids in your database, since ids are assigned on insert.
