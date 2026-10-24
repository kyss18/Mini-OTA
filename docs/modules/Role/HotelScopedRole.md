# HotelScopedRole — decision + spec (not implemented yet)

Status: **decided 2026-10-23**, not implemented. Part of the admin / owner management split.

## Decision

- An owner can **create roles for their own hotel** and assign them to that hotel's staff.
- An owner **cannot create permissions**. Permissions are a fixed system catalog (seeded in `StartupRunner`); the owner only picks from it.
- The current seeded `ROLE_STAFF` is the example of a role an owner would create: a hotel-level role holding a subset of the owner's permissions.

## Current state (why this needs work)

- `Roles` has no hotel column — every role is global, and `roleName` is unique across the whole system.
- An owner editing a role would change it for every hotel.
- `replace_role_permission` / `delete_role` have no level or subset checks — see `PrivilegeEscalation.md`.

## Spec (when picked up)

1. **Fix `PrivilegeEscalation.md` first.**
2. Add `roles.hotel_id` (nullable FK → Hotels):
   - `null` = system role (ROLE_ADMIN, ROLE_OWNER, CUSTOMER), managed by the admin only
   - non-null = hotel role, created by that hotel's owner
3. Role name unique per `(hotel_id, roleName)` instead of globally.
4. Rules for a caller without an `_ALL`-style role permission (owner):
   - create: `hotel_id` = caller's hotel; level must be weaker than the caller's level
   - read / update / delete / assign permissions: only roles of the caller's hotel
   - assigned permissions must be a subset of the caller's own permissions
   - assigning a role to a user: the user must belong to the same hotel
5. Then grant ROLE_OWNER the role permissions (`ROLE_CREATE`, `ROLE_READ`, `ROLE_UPDATE`, `ROLE_DELETE`, `ROLE_ASSIGN_PERMISSION`, `PERMISSION_READ`) — **not before steps 1–4**.
6. Open question: what to do with the existing global `ROLE_STAFF` — keep it as a system template, or copy it into each hotel and point the hotel's staff at their hotel's copy.
