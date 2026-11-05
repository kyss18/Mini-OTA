# AuthController

Base path: `/api/v1/auth`
Source: [AuthController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/Auth/AuthController.java)

Handles email/password login, refresh-token rotation, logout, and Google sign-in (a two-step provider flow backed by Redis).

## `POST /api/v1/auth/login`

- **Auth:** Public
- **Body:**
  ```json
  {
    "email": "admin@gmail.com",
    "password": "123456"
  }
  ```
  Both fields required; `email` must be a valid email address.
- **Response** — `data`:
  ```json
  {
    "access_token": "<jwt>",
    "user": { "id": 1, "email": "admin@gmail.com", "name": null }
  }
  ```
- Also sets a `Set-Cookie: refresh-token-Mini=<jwt>; Path=/api/v1; Max-Age=8640000` (HttpOnly) response header.
- Returns `400` with `"Email or password is incorrect"` on bad credentials.

## `GET /api/v1/auth/refresh`

- **Auth:** Bearer JWT **and** the `refresh-token-Mini` cookie set by `/login` (rejected with a missing-cookie error if the cookie is absent).
  > ⚠️ This path is **not** in `SecurityConfig`'s public allowlist, so a request still needs a valid `Authorization: Bearer <access_token>` header to pass the security filter chain before the controller even runs the cookie check. In practice this means the endpoint only works while the caller's current access token is still valid — it cannot currently be used to silently recover from an *expired* access token. Treat this as a known limitation rather than intended behavior; call it proactively before the access token expires.
- **Response** — same shape as `/login`'s `data`, and rotates the refresh-token cookie.

```bash
curl http://localhost:8080/api/v1/auth/refresh \
  -H "Authorization: Bearer <still-valid access_token>" \
  -b "refresh-token-Mini=<refresh_token>"
```

## `POST /api/v1/auth/logout`

- **Auth:** Bearer JWT (any authenticated user)
- **Body:** none
- **Behavior:** clears the current user's stored refresh token and expires the `refresh-token-Mini` cookie.
- Returns `400 "You are already logout"` if the user has no active refresh token.

## `POST /api/v1/auth/login-google`

- **Auth:** Public
- **Body:**
  ```json
  { "credential": "<google-id-token>" }
  ```
- Verifies the Google ID token. Behavior depends on whether the Google account is already linked to a user:
  - **Existing user:** `data.session` includes `accessToken` (a normal access token you can use immediately) plus `status`.
  - **New user:** `data.session` includes a short-lived `sessionId` (stored in Redis under `social:<sessionId>`) and `status`, but no `accessToken` — the client must complete registration via `POST /session`.

## `POST /api/v1/auth/session`

- **Auth:** Public
- **Purpose:** completes account creation for a brand-new Google sign-in, using the `sessionId` returned by `/login-google`.
- **Body:**
  ```json
  {
    "username": "jane_doe",
    "phone": "0912345678",
    "sessionId": "<sessionId from login-google>"
  }
  ```
  All fields required.
- **Behavior:** looks up `social:<sessionId>` in Redis; `404`/error if not found or expired. On success, creates the user, deletes the Redis session key, and returns a normal login payload.
- **Response** — `data`: same shape as `/login`'s `data` (`access_token` + `user`), and sets the refresh-token cookie.

## `POST /api/v1/auth/guest/send-otp`

- **Auth:** Public
- **Purpose:** emails a six-digit OTP so a guest can confirm a booking. The email's subject is "Confirm Booking" and the code expires in 15 minutes.
- **Body:**
  ```json
  {
    "email": "abc@gmail.com"
  }
  ```
  Required; must be a valid lowercase email.
- **Behavior:** stores an HMAC-SHA-256 hash of the email and OTP in Redis under `guest_booking:<email>` with a 15-minute TTL. A resend replaces the previous OTP and restarts the TTL.
- **Response** — `200` with `message: "Send Email success"` and no `data`, only after the mail server accepts the email. The OTP and its hash are never returned.
- **Errors:** `400` for an invalid email; `503` if the email could not be sent.

## `POST /api/v1/auth/guest/verify-otp`

- **Auth:** Public
- **Purpose:** checks the OTP sent by `/guest/send-otp`. A code works only once.
- **Body:**
  ```json
  {
    "email": "abc@gmail.com",
    "otp": "012345"
  }
  ```
  Both required. `otp` is a string of exactly six digits.
- **Behavior:** compares the OTP with the hash in `guest_booking:<email>` and deletes the entry on success. The fifth wrong guess invalidates the OTP; a resend issues a new OTP with a fresh count, stored under `guest_booking_attempts:<email>:<hash>`.
- **Response** — `200` with `message: "Verified success"` and no `data`.
- **Errors:** `400` with `error: "This OTP invalid"` if the OTP is wrong, expired, already used, invalidated, or was never issued. `400` with a validation message if the email or OTP is malformed.
