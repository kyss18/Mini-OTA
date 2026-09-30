# Feature Implementation Guide

## 1. Context

This feature allows a logged-in user to change their password.
The user asks for a change, the server emails them a one-time reset link, and the
user sets a new password from that link. The link is valid for 15 minutes.

## 5. Feature Requirements

You can create a new controller or service if needed.

### Requirement 1 — Request a password change

When the user clicks the "Change Password" button, the FE calls
`POST /api/v1/users/me/password-change-request` with the access token in the header.

- Validate the JWT and get the userId from it.
- Find the user. If the user does not exist, return user not found.
- Generate a RAW random token (UUID).
- Hash it with SHA-256 and save it on Redis:

```
key:   password-reset:{SHA-256(rawToken)}
value: {
  "userId": 123,
  "expiresAt": now + 15 minutes
}
TTL:   15 minutes
```

- Send an email (template engine, same as the register OTP email in SendEmailService)
  with a button linking to the FE reset password page:

```
app.frontend.reset-password-url + "?token={RAW_TOKEN}"
example: http://localhost:5173/reset-password?token=abcXYZ
```

`app.frontend.reset-password-url` must be added to application properties.

### Requirement 2 — Verify the reset token

When the FE opens the reset password page it takes `token` from the URL and calls
`GET /api/v1/auth/password-reset/verify?token=...` (`@RequestParam token`).

- Hash the raw token with SHA-256 and look up `password-reset:{HASH}` on Redis.
- Not found → 400 with `valid: false`.
- Found → 200 with `valid: true` and `expiresAt`.

FE behavior (for reference only, no FE code needed):
if valid, show the form and a countdown using `expiresAt`; otherwise show an error.

### Requirement 3 — Change the password

When the user submits the form, the FE calls `POST /api/v1/users/me/password-change`
with the raw token and the new password.

- Hash the raw token with SHA-256 and look it up on Redis again.
- Not found → 400 "Reset token is invalid or expired".
- Found → get userId → find user.
- Validate `newPassword`. If blank or empty, return an error.
- `passwordEncoder.encode(newPassword)` and update the DB.
- Delete `password-reset:{HASH}` from Redis so the link cannot be reused.
- Send a "Your password was changed" notification email to the user (with the time of the change).
- Return 200 "Password changed successfully".

### Requirement 4 — Forgot password

For a user who is not logged in, the FE calls `POST /api/v1/auth/forgot-password` with their email.

- Find the user by email.
- Found → create the reset token and send the same reset email as Requirement 1.
- Not found → send nothing.
- Always return the same 200 response, so the caller can't tell whether the email has an account.
- The user then continues with Requirement 2 and Requirement 3.

## 6. API Requirements

### Endpoint 1

`POST /api/v1/users/me/password-change-request`

### Request

Header only:

```
Authorization: Bearer <access-token>
```

### Response

```
200 + message: "Please check your email to change password"
404 user not found
```

### Endpoint 2

`GET /api/v1/auth/password-reset/verify?token={RAW_TOKEN}`

### Response

Valid token (200):

```json
{
  "valid": true,
  "expiresAt": "2026-09-29T18:30:00Z"
}
```

Invalid or expired token (400):

```json
{
  "valid": false,
  "expiresAt": null
}
```

### Endpoint 3

`POST /api/v1/users/me/password-change`

### Request

```json
{
  "token": "RAW_TOKEN_FROM_URL",
  "newPassword": "NewPassword123!"
}
```

### Response

```
200 + message: "Password changed successfully"
400 + message: "Reset token is invalid or expired"
400 if newPassword is blank or empty
```

### Endpoint 4

`POST /api/v1/auth/forgot-password`

### Request

```json
{
  "email": "user@example.com"
}
```

### Response

```
200 + message: "If this email is registered, you will receive a password reset link"
    (same response whether or not the email exists)
400 if email is blank or invalid
```

## 7. Flow

```
[1] User is logged in → clicks "Change Password"
      ↓
    FE: POST /api/v1/users/me/password-change-request
        Authorization: Bearer <access-token>

[2] BE
      validate JWT → get userId → find User
      ├── not found → error
      └── found
            ↓
          generate RAW random token
            ↓
          SHA-256(rawToken)
            ↓
          Redis SET password-reset:{HASH} = { userId, expiresAt: now + 15 min }
          TTL = 15 minutes

[3] BE sends email
      app.frontend.reset-password-url + ?token={RAW_TOKEN}
      e.g. http://localhost:5173/reset-password?token=abcXYZ

[4] User clicks the email link
      FE: /reset-password?token=abcXYZ
      FE reads the raw token
      FE: GET /api/v1/auth/password-reset/verify?token=abcXYZ

[5] BE verify
      SHA-256(abcXYZ) → Redis GET password-reset:{HASH}
      ├── missing → 400 { "valid": false, "expiresAt": null }
      └── exists  → 200 { "valid": true,  "expiresAt": "2026-09-29T18:30:00Z" }

[6] FE
      valid = true → show form → show countdown from expiresAt

[7] User submits
      POST /api/v1/users/me/password-change
      { "token": "abcXYZ", "newPassword": "NewPassword123!" }

[8] BE verifies again
      SHA-256(rawToken) → Redis GET
      ├── missing → 400 "Reset token is invalid or expired"
      └── exists
            ↓
          get userId → find user → validate newPassword
            ↓
          passwordEncoder.encode(newPassword) → update DB
            ↓
          Redis DELETE password-reset:{HASH}
            ↓
          send "password changed" email
            ↓
          200 { "message": "Password changed successfully" }
```

[implement-feature.md](../../skill/implement-feature.md)
