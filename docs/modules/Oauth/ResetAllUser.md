Implement an Admin Forced Password Change feature.

1. Admin endpoint

Create an endpoint that allows an authorized admin to select one or multiple users and require them to change their passwords.

Example request:

POST /api/v1/users/password-change-requirement
{
"userIds": [12, 15, 20]
}

Requirements:

* userIds must not be null or empty.
* Convert userIds to a HashSet to remove duplicates.
* Find all users by the provided IDs.
* If any user does not exist, reject the entire request.
* The current admin’s identity and level must come from the authenticated JWT/SecurityContext, never from the request body.
* An admin can only force a password change for users whose level is lower than the admin’s level.
* If any selected user has a level equal to or higher than the current admin, reject the entire request.
* Do not partially update users.
* Update requirePasswordChange = true for all validated users.
* The operation should be transactional.

Add this field to User:

private boolean requirePasswordChange = false;

Setting an already-true value to true should be treated as idempotent.

⸻

2. Security filter

After validating the JWT normally:

1. Verify signature.
2. Verify expiration.
3. Extract the authenticated user ID.
4. Load/check the user’s requirePasswordChange status.

If:

requirePasswordChange == false

continue the filter chain normally.

If:

requirePasswordChange == true

block normal protected APIs and return:

403 Forbidden

Example:

{
"status": 403,
"code": "PASSWORD_CHANGE_REQUIRED",
"message": "You must change your password before continuing."
}

Whitelist only the endpoints required to complete the forced-password-change flow, such as:

POST /api/v1/users/me/password-change-session
POST /api/v1/users/me/password-change
POST /api/v1/auth/logout

Do not put password-changing business logic inside the filter. The filter only decides whether the request may continue.

⸻

3. Create forced password-change session

Create:

POST /api/v1/users/me/password-change-session

This endpoint requires a valid authenticated JWT.

The user ID must come from the authenticated user, never from the request body.

Verify:

requirePasswordChange == true

before creating a session.

Use Redis to prevent repeatedly creating sessions when the frontend calls this endpoint multiple times.

Redis Key 1 — password-change session

Generate a cryptographically secure random session ID.

Return the raw session ID only to the client.

Hash the session ID before storing the lookup key in Redis.

passwordChangeRequireSession:{hashedSessionId}

Value:

{
"userId": 123,
"purpose": "ADMIN_FORCED_CHANGE"
}

TTL:

15 minutes

Redis Key 2 — per-user session creation guard

Use:

passwordChangeRequireUser:{userId}

This key exists only to prevent multiple active forced-password-change sessions from being created for the same user.

Create it atomically using Redis SET NX with the same TTL.

Conceptually:

SET passwordChangeRequireUser:123 1 NX EX 900

Do not implement the protection as only:

GET
if null:
SET

because concurrent requests could both pass the GET check.

If the per-user guard already exists, do not create another password-change session.

Both Redis keys should have compatible expiration behavior so that a user can create a new session after the old session expires.

⸻

4. Password reset purpose

Add:

public enum PasswordResetPurpose {
FORGOT_PASSWORD,
CHANGE_PASSWORD,
ADMIN_FORCED_CHANGE
}

The forced password-change session must use:

ADMIN_FORCED_CHANGE

⸻

5. Forced password change

Use the password-change endpoint:

POST /api/v1/users/me/password-change

Example request:

{
"sessionId": "raw-session-id",
"newPassword": "NewPassword123!"
}

For an ADMIN_FORCED_CHANGE session:

* Do not require the old password.
* Hash the received raw sessionId.
* Find passwordChangeRequireSession:{hashedSessionId} in Redis.
* Reject missing or expired sessions.
* Verify purpose == ADMIN_FORCED_CHANGE.
* Get the user ID from the Redis session. Do not trust a user ID supplied by the frontend.
* Verify the target user still has requirePasswordChange == true.
* Validate the new password according to the application’s password policy.
* Hash the new password using the application’s password encoder.
* Update the user’s password.
* Set:

requirePasswordChange = false

* Remove/consume the Redis session so it cannot be reused.
* Remove the user’s passwordChangeRequireUser:{userId} guard.
* Revoke/invalidate old authentication sessions or tokens if the application’s authentication architecture supports revocation.

The database password update and requirePasswordChange = false update should occur transactionally.

The Redis session must be treated as a one-time credential.

⸻

6. Important security rules

* Never accept the admin level from the frontend.
* Never accept the authenticated user’s identity from the frontend when creating a forced-change session.
* Never use the raw session ID as the Redis lookup key; store only its hash.
* Never allow ADMIN_FORCED_CHANGE tokens to be used for another password-reset purpose.
* Never allow a normal protected API to bypass requirePasswordChange = true.
* Do not create multiple active sessions for the same user because of repeated or concurrent frontend requests.
* A successful password change must clear requirePasswordChange.
* Expired, missing, already-used, or wrong-purpose sessions must be rejected.