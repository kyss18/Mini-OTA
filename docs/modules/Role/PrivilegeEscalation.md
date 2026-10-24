# PrivilegeEscalation — TODO (known bug, fix later)

Status: **open** — found 2026-10-23 while planning the admin / owner split. Not fixed yet.

## Problem

`RoleService` checks the caller's role level in `create` and `update_role`, but not in:

- `replace_role_permission` (`PUT /roles/{roleId}/permissions`, `ROLE_ASSIGN_PERMISSION`)
  - no level check: the caller can edit a role at the same or a higher level than their own (including their own role, or ROLE_ADMIN)
  - no subset check: the caller can attach **any** permission, even one they do not hold (e.g. `HOTEL_DELETE_ALL`, `USER_UPDATE_ALL`)
- `delete_role` (`DELETE /roles/{roleId}`, `ROLE_DELETE`)
  - no level check: the caller can delete a role at the same or a higher level

Result: any account holding `ROLE_ASSIGN_PERMISSION` can grant itself every permission in the system.

## Fix (when picked up)

Follow the existing rules in `RoleService.update_role`:

1. `replace_role_permission`
   - caller level must be strictly smaller (stronger) than the target role's level, else `Forbidden`
   - every permission in the request must already be held by the caller (`AuthorizeUtil` / caller's role permissions), else `Forbidden`
2. `delete_role`
   - same level check as above
3. Once roles become hotel-scoped (see `HotelScopedRole.md`): the target role must also belong to the caller's hotel unless the caller has an `_ALL`-style permission.

Must be fixed **before** granting any `ROLE_*` permission to ROLE_OWNER.
