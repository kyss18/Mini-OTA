# Task: Real tests (curl + redis-cli + MySQL) for the token_version feature

Start the backend + Redis. For EACH case, record the command run, the actual result (HTTP status, DB value, Redis value), and PASS/FAIL. Do not infer results from reading code. Use dedicated test accounts and clean up test data afterwards.

Shared check commands:
- Redis: `GET user:auth:{id}`, `TTL user:auth:{id}`
- MySQL: `SELECT id, role, token_version, require_password_change FROM users WHERE id = ?;`

## A. Login & normal use
- A1 Login → token's `ver` equals the DB value.
- A2 Call an API → Redis has `user:auth:{id}` with the correct `tokenVersion`.
- A3 Log in on a second device (T2) → version unchanged; both T1 and T2 work.
- A4 Token without a `ver` claim → 401.

## B. Logout
- B1 Logout with T1 → DB version +1, Redis key deleted.
- B2 T1 → 401. B3 T2 → 401.
- B4 Refresh with the old refresh token → 401.
- B5 Log in again → works.

## C. Admin changes permissions while Redis ALREADY has a cache entry
- Setup: user calls an API so Redis is populated; record the value.
- C1 Admin changes role → DB version +1, Redis key = (nil).
- C2 User uses the old token → 401.
- C3 Log in again → token has the new role/permissions.
- C4 Downgrade OWNER → CUSTOMER, old token calls an owner-only API → 401.
- C5 Admin edits a role's permissions → every user with that role gets 401 on old tokens.

## D. Admin resets password (both columns change)
- D1 Reset → DB `require_password_change=1`, version +1, Redis key deleted.
- D2 Old token (every device) → 401.
- D3 Login with old password → fails. D4 Login with temp password → OK.
- D5 Call a normal API → 403 `PASSWORD_CHANGE_REQUIRED`.
- D6 Call change password / logout / current account → allowed.

## E. Change password (both columns change)
- E1 Correct change → 200 with new tokens; DB `require_password_change=0`, version +1.
- E2 Old token → 401. E3 New token → 200.
- E4 Wrong old password → 400, version UNCHANGED.
- E5 New password same as old → 400.

## F. Redis & edge cases
- F1 `DEL user:auth:{id}` then call an API → 200, key is written back.
- F2 Stop Redis → APIs still work (DB fallback), no 500.
- F3 Stop Redis, admin changes role, start Redis → old token must get 401.
- F4 Send 2 logout requests concurrently → no error, version increments correctly.
- F5 User with legacy data (previously NULL) → no NPE.

## Report
Table: Case | Command | Actual result | PASS/FAIL. For FAIL cases, give the cause and a suggested fix (don't fix it yet).