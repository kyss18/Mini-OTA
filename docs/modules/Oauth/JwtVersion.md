# Task: Add `token_version` for JWT revocation + merge it into the `user:auth:{id}` cache

## Context (read the code to confirm before changing anything)
- Spring Boot + Spring Security OAuth2 Resource Server (JWT), MySQL, Redis, Gradle. `ddl-auto=update`.
- The `users` table already has a `require_password_change` column. Some rows are NULL.
- Users are cached in Redis via `RedisTemplate`, key `user:auth:{id}`, containing `id`, `role`, `requirePasswordChange`.
- `PasswordChangeRequiredFilter` reads this cache to block requests when the user must change their password.
- Before coding: read `PasswordChangeRequiredFilter`, `JwtUtils` (where access/refresh tokens are created), `UserService`, `SecurityConfig`, every place that writes `user:auth:*`, and every place that sets `requirePasswordChange`. Report the current structure briefly, then make changes.

## Requirements

### 1. Database (write SQL to run manually, do NOT rely on ddl-auto)
```sql
UPDATE users SET require_password_change = 0 WHERE require_password_change IS NULL;
ALTER TABLE users MODIFY require_password_change BIT(1) NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN token_version INT NOT NULL DEFAULT 0;
```
(Confirm the real column names before running.) Entity: `private int tokenVersion = 0;` with `nullable = false`.

### 2. Repository
- `incrementTokenVersion(Long id)`: `UPDATE ... SET tokenVersion = tokenVersion + 1` (atomic, `@Modifying`).

### 3. JWT
- Add a `ver` claim = `tokenVersion` to BOTH access and refresh tokens.
- On refresh: load the user from the DB and compare the refresh token's `ver` with the DB. Mismatch → 401. New tokens take `ver` and role from the DB, never copied from the old token.

### 4. Cache `user:auth:{id}`
- Add a `tokenVersion` field to the cached object.
- `AuthUserCacheService`:
  - `get(userId)`: read Redis → if missing, read the DB and write it back (TTL 1h). If Redis errors, log a warning and fall back to the DB. Must NOT return 500.
  - `evictAfterCommit(userId)`: delete the key AFTER the transaction commits (use `TransactionSynchronizationManager.registerSynchronization` + `afterCommit`). If there is no active transaction, delete immediately.
- Read `requirePasswordChange` null-safely (`Boolean.TRUE.equals(...)`). Never call `Set.of(...).contains(x)` where x may be null.

### 5. Filter
In `PasswordChangeRequiredFilter` (keep its current position, after `BearerTokenAuthenticationFilter`), check in this order:
1. Not a JWT → pass through.
2. Load the cached user. No user, or the `ver` claim is missing/different from `tokenVersion` → **401** `{"statuscode":401,"error":"TOKEN_REVOKED",...}`.
3. `requirePasswordChange = true` and the URI is not whitelisted (change password, logout, get current account) → **403** `PASSWORD_CHANGE_REQUIRED`.
4. Otherwise → pass through.
Error responses must keep the project's `{statuscode, error, message, data}` envelope.

### 6. Events to handle (one method each, `@Transactional`, call `evictAfterCommit` at the end)

| # | Event | requirePasswordChange | tokenVersion | Return new tokens |
|---|---|---|---|---|
| 2 | User self-registers | = 0 | = 0 | As currently |
| 3 | Admin resets password | 0 → 1 | +1 | No |
| 4 | User changes password while forced | 1 → 0 | +1 | Yes (current device) |
| 5 | User changes password voluntarily | stays 0 | +1 | Yes |
| 6 | Forgot password (if feature exists) | → 0 | +1 | No |
| 7 | Logout | unchanged | +1 | No |
| 8 | Admin changes role | unchanged | +1 | No |
| 9 | Admin locks account (if exists) | unchanged | +1 | No |
| 10 | Assign/remove user from a hotel | unchanged | +1 | No |
| 11 | Admin edits a role's permissions | unchanged | +1 for EVERY user with that role | No |
| 12 | Admin deletes user | — | — | No (evict only) |

- #3 and #4: update both columns in the SAME transaction.
- Change password: verify the old password is correct and the new one differs from the old. Otherwise → 400 and do NOT increment the version.
- If an event's feature doesn't exist in the code, skip it and say so explicitly.
- Do NOT increment the version on: login, refresh, editing name/phone/avatar.

## Constraints
- Compare `Long` values with `.equals()` / `Objects.equals`, never `==`.
- Don't change response formats or existing endpoints beyond what's listed above.
- Don't delete or modify unrelated logic.
- `./gradlew compileJava` must be clean at the end.

## Final report
- Files changed + a short summary per file.
- SQL that was run.
- Which events in the table were implemented / skipped (with reasons).
- Every place that writes `user:auth:*` and every