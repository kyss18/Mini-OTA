# Architecture

This page covers the main runtime flows. For setup, see the [README](../README.md).

- [Google OAuth2 login](#google-oauth2-login)
- [Stripe payment and webhook](#stripe-payment-and-webhook)
- [JWT access and refresh tokens](#jwt-access-and-refresh-tokens)
- [Authorization model](#authorization-model)
- [Response format](#response-format)

## Google OAuth2 login

Spring Security's `oauth2Login` handles the Google round trip. `OAuth2SuccessHandler` never places a token in the redirect URL. Instead, `AuthService.loginByGoogleOAuth` stores a random code in Redis and redirects the browser to the frontend callback with `?code=`. The Next.js route handler exchanges that code server-to-server.

```mermaid
sequenceDiagram
    autonumber
    actor U as Browser
    participant G as Google
    participant S as Spring
    participant R as Redis
    participant N as Next.js /api/account/oauth/callback
    U->>S: GET /oauth2/authorization/google
    S-->>U: 302 Google consent
    U->>G: Sign in
    G-->>U: 302 /login/oauth2/code/google
    U->>S: GET /login/oauth2/code/google
    alt Google login failed
        S-->>U: 302 FRONTEND_LOGIN_FAILED_URL (OAuth2FailureHandler)
    else Email already registered
        S->>R: SET oauth2-handoff:{code} {userId} (TTL 2 min)
        S-->>U: 302 FRONTEND_OAUTH_CALLBACK_URL?code={code}
    else New email
        S->>R: SET social:{sessionId} REGISTER_REQUIRED (TTL 7 min)
        S-->>U: 302 FRONTEND_OAUTH_CALLBACK_URL?code={sessionId}
    end
    U->>N: GET ?code=...
    N->>S: POST /api/v1/auth/oauth2/exchange {code}
    alt oauth2-handoff:{code} found
        S->>R: DEL oauth2-handoff:{code} (single use)
        S-->>N: LOGIN_SUCCESS + access_token, Set-Cookie refresh-token-Mini
    else social:{code} found
        S-->>N: REGISTER_REQUIRED (email, name, sessionId)
        Note over N,S: FE shows /complete-profile, then POST /api/v1/auth/session
    else neither
        S-->>N: 400 "Code is invalid or expired"
    end
```

Code: `component/OAuth2SuccessHandler.java`, `component/OAuth2FailureHandler.java`, `service/AuthService.java` (`loginByGoogleOAuth`, `exchangeOAuth2Code`). Spec: [docs/modules/Oauth/LoginByGoogleOAuth.md](modules/Oauth/LoginByGoogleOAuth.md).

## Stripe payment and webhook

Bookings are paid with a PaymentIntent that uses **manual capture**. Funds are first authorized and then captured by the backend, so the backend can check the amount, currency and booking before taking the money. The same capture logic (`StripeWebhookService.captureIfAuthorized`) runs from three places: the webhook, `BookingScheduler` (every 30 s and every 5 min), and `POST /api/v1/payments/{bookingId}/sync`. A missed webhook is therefore recovered by one of the other two.

```mermaid
sequenceDiagram
    autonumber
    actor C as Client (FE + Stripe.js)
    participant S as Spring
    participant DB as MySQL
    participant ST as Stripe
    C->>S: POST /api/v1/bookings
    S->>DB: booking (paymentStatus = Pending, expires after BOOKING_EXPIRATION_MINUTES)
    C->>S: POST /api/v1/payment/create-payment-intent {bookingId}
    S->>ST: create PaymentIntent (capture_method = manual)
    S-->>C: client_secret
    C->>ST: confirm card payment (Stripe.js)
    ST->>S: webhook payment_intent.amount_capturable_updated
    Note over S: POST /api/v1/payment/stripe/webhook, verified with STRIPE_WEBHOOK_SECRET
    S->>ST: retrieve intent, verify amount/currency/booking
    S->>DB: claim capture (short lock)
    S->>ST: capture
    S->>DB: finalizePaid (booking Paid)
    ST->>S: webhook payment_intent.succeeded (idempotent finalize)
    alt payment_intent.payment_failed
        S->>DB: revert to Pending (client may retry)
    else payment_intent.canceled
        S->>DB: mark capture failed, cancel booking if eligible
    end
    loop Fallback: BookingScheduler (30 s / 5 min) or POST /payments/{id}/sync
        S->>ST: look up intent for pending bookings
        S->>DB: capture / finalize / cancel by intent status
    end
```

Code: `controller/StripeController.java`, `controller/StripeWebhookController.java`, `service/StripeWebhookService.java`, `service/CaptureTransactionService.java`, `interFace/implement/Payment/StripePayment.java`, `scheduler/BookingScheduler.java`. Specs: [docs/modules/Payment/Stripe/](modules/Payment/Stripe/) (`Webhook.md`, `CronJob.md`, `Sync.md`, `AuthenticationPayment.md`).

SePay (bank transfer) is the second gateway. `create-payment-intent` with `paymentProvider = SEPAY` returns QR details, and SePay calls `POST /api/v1/payment/sepay/webhook`, which is authenticated with `SEPAY_WEBHOOK_API_KEY`.

## JWT access and refresh tokens

Both tokens are HMAC-signed JWTs (key: `JWT_BASE64_SECRET`) and carry a `tokenVersion` claim. Increasing `users.token_version` revokes every token the user holds. This happens on logout, password change, admin edits, and role or permission changes.

```mermaid
sequenceDiagram
    autonumber
    actor C as Client
    participant S as Spring
    participant R as Redis (auth cache)
    participant DB as MySQL
    C->>S: POST /api/v1/auth/login {email, password}
    S->>DB: verify password, store refresh-token hash
    S-->>C: data.access_token + Set-Cookie refresh-token-Mini (HttpOnly, path /api/v1)
    C->>S: GET /api/... Authorization: Bearer {access_token}
    S->>S: verify signature + expiry (oauth2ResourceServer)
    S->>R: GET auth:user:{id} (role, tokenVersion)
    S->>R: GET auth:role:{roleId} (permissions)
    alt claim tokenVersion ≠ cached tokenVersion
        S-->>C: 401 TOKEN_REVOKED (PasswordChangeRequiredFilter)
    else ok
        S-->>C: 200 (if @PreAuthorize permission matches)
    end
    C->>S: GET|POST /api/v1/auth/refresh (cookie only, no bearer)
    S->>DB: check signature, stored hash, tokenVersion (DB, not cache)
    S-->>C: new access_token + new refresh cookie
    C->>S: POST /api/v1/auth/logout
    S->>DB: clear refresh token, token_version + 1
    S-->>C: cookie cleared (all devices now revoked)
```

Code: `config/SecurityConfig.java`, `config/CustomJwtAuthenticationConverter.java`, `config/PasswordChangeRequiredFilter.java`, `cache/AuthCacheService.java`, `util/JwtUtils.java`, `controller/AuthController.java`. Spec: [docs/modules/Oauth/JwtVersion.md](modules/Oauth/JwtVersion.md).

## Authorization model

- Endpoints are protected by **permissions**, not roles: `@PreAuthorize("hasAuthority('SOME_PERMISSION')")`.
- A role is a named set of permissions. A user's authorities are the permissions of their role. `StartupRunner` seeds every permission plus `ROLE_ADMIN` (all permissions) and `ROLE_OWNER`.
- Public routes are listed in `SecurityConfig` (`PUBLIC_ENDPOINTS`, plus GET-only and POST-only lists). Browsing hotels, rooms and reviews, creating a booking, the payment webhooks and the login/registration endpoints need no token.
- `/api/manager/**` always requires login. The hotel is taken from the logged-in user.
- More detail: [docs/modules/architecture/Security.md](modules/architecture/Security.md), [docs/modules/Role/](modules/Role/).

## Response format

Successful JSON responses are wrapped by `util/FormatResponse.java`. The `message` comes from `@ApiMessage` on the controller method, or defaults to `"Call Api success"`:

```json
{ "statuscode": 200, "message": "Create a booking", "data": { } }
```

Errors are shaped by `error/Global_exception.java`. `error` is a string, or an array of strings when there are several validation errors:

```json
{ "statuscode": 400, "message": "Call API failed", "error": "Email is required" }
```

Controllers that return a plain `String` (for example the Stripe webhook) are not wrapped.
