Implement default-role management in my existing project. A role can belong to many users, and each user has one role through `roleId`. Roles have a `level` and an `isDefault` flag. Smaller level numbers mean more privilege.

**Set default role endpoint**

- Accept `{ "roleId": ... }` in the request body.
- Check that the caller has permission to manage roles and that the requested role exists.
- Require `targetRole.level > caller.role.level`. For example, a level 2 caller can select levels 3, 4, and 5. Reject levels 1 and 2.
- If the requested role is already the default, return success after the authorization checks.
- In one transaction, set the current default’s `isDefault` to `false` and the selected role’s `isDefault` to `true`.

**Create user**

- Look up the role where `isDefault = true` and assign its ID to the new user on the server.
- If no default exists, return an error without creating the user.
- Ensure setup provides an initial default using the project’s existing migration or seed conventions.

**Delete role**

- Check that the caller is authorized to delete the requested role and that it exists.
- Reject deletion if the role is the current default.
- In one transaction, bulk-update all users assigned to the role so their `roleId` points to the current default, then delete the old role. If no default exists, abort.
- Prevent automatic reassignment from granting extra access. If the fallback role grants permissions that the deleted role did not have, reject the deletion before changing any users. If role level fully determines privileges, this means rejecting the deletion when `defaultRole.level < deletedRole.level`.

Use the project’s existing routes, authorization, database access, and error conventions. Enforce at most one default role in the database, and coordinate concurrent default changes, user creation, and role deletion so users always reference a valid role. Run the relevant existing checks and summarize the changes.

