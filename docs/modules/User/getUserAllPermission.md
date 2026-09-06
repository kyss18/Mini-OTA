# getUserAllPermission

## Goal

Implement the existing `getUserAllPermission` endpoint in `UserController`.

This endpoint allows an authenticated user with the `USER_READ_ALL`
permission to retrieve users whose role level is LOWER than the caller's role.

Role hierarchy rule:

- Smaller level number = higher role.
- Larger level number = lower role.

Example:

ADMIN level = 1
USER level = 2

ADMIN can see USER.
USER cannot see ADMIN.
A user cannot see users with the same role level.

---

## Controller

Use the existing controller method in `UserController`.

Endpoint:

GET /api/v1/admin/users

Authorization:

@PreAuthorize("hasAuthority('USER_READ_ALL')")

Requirements:

- No request body.
- JWT access token is required in the Authorization header.
- Do not create a new endpoint if the controller method already exists.
- Return `ResponseEntity`.
- Controller should delegate business logic to `UserService`.

---

## Service

Implement the service method used by this controller.

Flow:

1. Get the authenticated user's ID using the existing JWT utility.

2. Retrieve the authenticated user and their roles.

3. Determine the caller's effective role level using the existing role
   hierarchy rules in this project.

4. Query users whose effective role level is GREATER than the caller's level.

   Example:

   Caller level = 1

   Can retrieve:
   - level 2
   - level 3
   - level 4

   Cannot retrieve:
   - level 1
   - any level smaller than 1

5. Return the resulting users to the controller.

---

## Repository

The service may call `UserRepository`.

Requirements:

- Avoid N+1 queries.
- Use JPQL with `JOIN FETCH` when role information must be loaded.
- Reuse an existing repository method if an appropriate one already exists.
- Otherwise create the minimum necessary repository query.
- Do not use native SQL unless necessary.

Because User ↔ Role is ManyToMany, do not return duplicate users if a user
has multiple roles.

---

## Response

Return the user information using the project's existing response pattern.

Reuse the existing User response DTO if one already exists.

Do not create a new response format unnecessarily.

Do not expose fields that are intentionally protected, including:
- password
- refreshToken

---

## Authorization Rules

`USER_READ_ALL` controls whether the caller can access this endpoint.

Role level controls WHICH users the caller is allowed to see.

Example:

ADMIN:
level = 1
permission = USER_READ_ALL

→ can access endpoint
→ can see users with effective level > 1


USER:
level = 2
permission = USER_READ_ALL

→ can access endpoint
→ can see users with effective level > 2
→ cannot see level 1 or level 2 users


User without USER_READ_ALL:

→ request must be rejected by the existing @PreAuthorize authorization.

---

## Tests

Add unit tests for the service implementation.

Test at minimum:

1. Caller level 1 returns users with levels > 1.

2. Caller level 2 returns users with levels > 2.

3. Users with the same level as the caller are not returned.

4. Users with a higher privilege than the caller
   (smaller level number) are not returned.

5. Verify the expected repository methods are called.

Tests must follow the existing testing style and be runnable with the
project's current test setup.

---

## Implementation Rules

Before implementing, read:

- docs/architecture/Database.md
- docs/architecture/Security.md
- docs/architecture/Conventions.md
- UserController
- UserService
- UserRepository
- User
- Role

Follow the existing project architecture and conventions.

Do not:
- modify unrelated modules
- create a new authorization system
- replace the existing RBAC system
- use the legacy RoleEnum to determine hierarchy
- refactor unrelated existing code
- change existing API paths unless required