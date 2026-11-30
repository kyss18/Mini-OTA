# Default role test cases

Run each case from a fresh fixture unless the case says otherwise.

| Role ID | Role | Level | Default |
|---|---|---|---|
| 1 | Owner | 1 | No |
| 2 | Admin | 2 | No |
| 3 | Editor | 3 | No |
| 4 | Member | 4 | Yes |
| 5 | Viewer | 5 | No |

Use an Admin with role-management permission as the caller. Give two users the Editor role, one user the Member role, and one user the Viewer role. Smaller level numbers mean more privilege.

## Set default role

| Case | Expected result |
|---|---|
| Admin sends `{ "roleId": 5 }`. | Success. Viewer becomes the only default. Member is no longer default. All existing users keep their roles. |
| Admin selects Editor at level 3. | Success. Editor becomes the only default. |
| Admin selects Member, which is already the default. | Success. Role flags and user assignments stay the same. |
| Admin selects Owner at level 1. | Reject. Member stays the default. |
| Admin selects Admin at level 2. | Reject. Member stays the default. |
| Caller selects an already-default role at or above their privilege. | Reject. Authorization still applies to a request that would make no changes. |
| Caller has no role-management permission, even though the target is below them. | Reject. Member stays the default. |
| Caller is unauthenticated or has no assigned role. | Reject. Member stays the default. |
| Request omits `roleId` or supplies `null`, a boolean, or a value in an invalid format. | Validation error. Member stays the default. |
| Request supplies a valid ID that does not exist. | Role-not-found error. Member stays the default. |
| Setting Viewer as default fails after clearing Member’s flag. | The transaction rolls back. Member stays the only default. |

## Create user

| Case | Expected result |
|---|---|
| Create a user with Member as the default. | The saved user has `roleId = 4`. Loading the user with its role returns Member. |
| Change the default to Viewer, then create a user. | The new user has `roleId = 5`. Previously created users keep their roles. |
| Send an Admin `roleId` in an ordinary signup request. | The request either rejects the field or ignores it and uses the default, per the API contract. The caller cannot select their signup role. |
| No default exists. | Return an error. No user is created. |
| Run the migration or seed on an empty database. | Exactly one initial default exists, and a new user can be created with that role. |

## Delete role

| Case | Expected result |
|---|---|
| Delete Editor while Member is the default and Member’s permissions are a subset of Editor’s. | Both Editors move to `roleId = 4`. Editor is deleted. Other users keep their roles. Reloading a reassigned user with its role returns Member. |
| Delete an eligible non-default role that no users have. | The role is deleted. All user assignments stay the same. |
| Delete Member while it is the default. | Reject. Member and all user assignments stay the same. |
| Delete Viewer while Member is the default and Member grants permissions Viewer lacks. | Reject. Viewer and its assigned user stay the same. |
| The fallback role ranks lower but grants a permission absent from the deleted role, in a system with independently configurable permissions. | Reject. The reassignment check uses effective permissions. |
| Caller lacks delete permission, is unauthenticated, or targets a role outside their deletion authority. | Reject. No role or user assignment changes. |
| Delete a role ID that does not exist. | Role-not-found error. No user assignment changes. |
| No default exists. | Reject. The target role and its users stay the same. |
| Deletion fails after users have been reassigned. | The transaction rolls back. The old role still exists, and all affected users still have it. |

## Database and concurrency

Use the real database for these cases. Run concurrent requests through separate connections and check the committed state.

| Case | Expected result |
|---|---|
| Try to mark a second role as default directly in the database. | The database rejects the write. Exactly one default remains. |
| Two authorized requests select different defaults at the same time. | Exactly one default remains. The result matches a valid order of the committed requests. |
| Set Editor as default while another request deletes Editor. | If the default change commits first, deletion is rejected. If deletion commits first, selecting Editor fails. |
| Change the default while creating a user. | The user gets the default from a valid ordering of the two operations. The saved `roleId` points to an existing role. |
| Change the default from Member to Viewer while deleting Editor, with both fallbacks safe. | Editor’s users all move to the same valid fallback. They get Member if the deletion happens first or Viewer if the default change happens first. |
| Create a user while deleting a role that previously served as the default. | The user references an existing role after both operations finish. No user points to the deleted role. |

For rejected requests, assert both the API error and the saved database state. Use the project’s existing error status and response conventions.