# Mini-OTA

A Spring Boot REST backend for a small online travel agency (OTA). Guests and members search for and book hotel rooms and pay with Stripe or a SePay bank transfer. Hotel owners and admins manage their catalog through permission-based APIs. It is built to serve a Next.js frontend.

<!-- TODO: add a screenshot or demo link -->

## Key features

- **Auth:** email/password, Google OAuth2 (redirect + one-time code), email OTP login/registration, forgot/reset password, guest OTP
- **JWT sessions:** a short-lived access token and an HttpOnly refresh cookie, with `tokenVersion` revocation
- **Roles and permissions:** every endpoint is protected by `@PreAuthorize` permissions, with roles managed through the API
- **Hotel catalog:** hotels, room types, rooms, amenities, views, images (Cloudflare R2 presigned upload), 360° panorama tours
- **Search:** hotel search and "nearby" search powered by Elasticsearch
- **Bookings:** guest or member booking (idempotent), lookup by id and email, cancellation, manager booking list, auto-expiry of unpaid bookings
- **Payments:** Stripe PaymentIntents (manual capture plus webhook) and SePay bank-transfer QR with a webhook
- **Extras:** discounts, hotel and room reviews, wishlist, provinces and wards

## Tech stack

| Area | Technology |
|---|---|
| Language / build | Java 17 (Gradle toolchain), Gradle 9.5.1 wrapper |
| Framework | Spring Boot 4.1.0 (Web MVC, Validation, Data JPA, Cache, Mail, Actuator, Thymeleaf) |
| Security | Spring Security 7.1.0: OAuth2 Client (Google) + OAuth2 Resource Server (JWT) |
| Database | MySQL 8.4 (Docker Compose) via `mysql-connector-j` 9.7.0, Hibernate `ddl-auto=update` |
| Cache / sessions | Redis (Lettuce 7.5.2), Caffeine |
| Search | Elasticsearch 9.5.6 server (Docker Compose), `elasticsearch-java` 9.4.2 client |
| Payments | `stripe-java` 33.4.0, SePay |
| Storage | Cloudflare R2 via AWS SDK v2 2.29.52 |
| API docs | springdoc-openapi 3.2.1 (Swagger UI) |
| Other | spring-filter 3.1.9, google-api-client 2.8.1, Lombok 1.18.46 |

## Architecture: Google login

Tokens are never placed in the redirect URL. Spring hands the frontend a one-time code that is valid for 2 minutes. The frontend exchanges it server-to-server.

```mermaid
sequenceDiagram
    autonumber
    actor U as Browser
    participant G as Google
    participant S as Spring (OAuth2SuccessHandler)
    participant R as Redis
    participant N as Next.js /api/account/oauth/callback
    U->>S: GET /oauth2/authorization/google
    S-->>U: 302 to Google consent
    U->>G: Sign in
    G-->>U: 302 /login/oauth2/code/google?code=...
    U->>S: GET /login/oauth2/code/google
    S->>R: store one-time code (oauth2-handoff:{code}, TTL 2 min)
    S-->>U: 302 FRONTEND_OAUTH_CALLBACK_URL?code={code}
    U->>N: GET /api/account/oauth/callback?code={code}
    N->>S: POST /api/v1/auth/oauth2/exchange {code} (server-to-server)
    S->>R: read and delete code
    S-->>N: access_token + Set-Cookie refresh-token-Mini
    N-->>U: session established
```

The Stripe payment/webhook flow, JWT access/refresh tokens and the full OAuth branches are in [docs/architecture.md](docs/architecture.md).

## Getting started

### a. Prerequisites

- **JDK 17**
- **Docker** 24 or newer with Docker Compose v2 (for MySQL, Redis and Elasticsearch)
- **Stripe CLI** (latest), to receive webhooks locally
- Git. Gradle is not required because the wrapper (`./gradlew`) is included.

### b. Clone

```bash
git clone git@github.com:kyss18/Mini-OTA.git
cd Mini-OTA
```

### c. Configure environment

```bash
cp .env.example .env        # Windows: copy .env.example .env
```

Fill in `.env` **before** the first `docker compose up`. MySQL reads `DB_USERNAME`, `DB_PASSWORD` and `DB_ROOT_PASSWORD` only once, when it initializes its empty data volume. Changing them later has no effect until you reset the volume (see [Troubleshooting](#h-troubleshooting)).

- **Local infrastructure** (DB, Redis, Elasticsearch): pre-filled with working local defaults. Leave them as they are.
- **Generated secrets** (required): `JWT_BASE64_SECRET` (`openssl rand -base64 64`) and `GUEST_OTP_HMAC_SECRET` (`openssl rand -base64 48`).
- **Third-party keys:** `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` are required for the app to **start**. Stripe, Mail, R2 and SePay can stay empty, and then only the features that use them fail. See [Environment variables](#environment-variables).

The same `.env` is read by Docker Compose (container settings) and by Spring (`spring.config.import=optional:file:.env[.properties]`), so `./gradlew bootRun` works from a plain terminal. `.env` is git-ignored.

### d. Start MySQL, Redis and Elasticsearch

```bash
docker compose up -d                    # MySQL 8.4, Redis 7, Elasticsearch 9.5.6 (single node, security off)
docker compose ps                       # wait until all three show "(healthy)"
docker compose --profile tools up -d    # optional: also Kibana at http://localhost:5601
```

The app needs all three at startup and exits if Elasticsearch is unreachable. All ports are bound to `127.0.0.1` only. Data is kept in named volumes (`mysql-data`, `redis-data`, `es-data`) between restarts. `docker compose down` stops the containers and keeps the data, and `docker compose down -v` also deletes it. Tables are created on the first app run by `ddl-auto=update`.

The Elasticsearch and Kibana images use the `9.5.6-arm64` tag (Apple Silicon). On an x86_64 machine, change both to `9.5.6` in `docker-compose.yml`.

### e. Run the app

```bash
./gradlew bootRun           # Windows: gradlew.bat bootRun
```

The API runs at **http://localhost:8080**, with the `dev` profile active by default.

### f. Receive Stripe webhooks locally

In a second terminal:

```bash
stripe login
stripe listen \
  --events payment_intent.amount_capturable_updated,payment_intent.succeeded,payment_intent.payment_failed,payment_intent.canceled \
  --forward-to localhost:8080/api/v1/payment/stripe/webhook
```

Copy the printed `whsec_...` value into `STRIPE_WEBHOOK_SECRET` in `.env` and restart the app. On Windows, `stripe-listen.bat` runs the same command using the key from `.env`.

### g. Verify

- Open **http://localhost:8080/swagger-ui/index.html**. The API list should load.
- Test Google login by running the frontend (TODO: link the frontend repo) on `http://localhost:3000` and signing in with Google. That opens `/oauth2/authorization/google` on this backend.

### h. Troubleshooting

| Symptom | Fix |
|---|---|
| `Access denied for user 'mini_ota'` (app) or MySQL stays unhealthy | The MySQL volume was created with different credentials than the ones now in `.env` (MySQL reads them only on first initialization). Run `docker compose down -v` and then `docker compose up -d`. **This deletes all local DB data** (and the Redis/Elasticsearch volumes). |
| `docker compose up` fails with `port is already allocated` / `address already in use` on 3306, 6379 or 9200 | Something else holds the port. Stop a locally installed MySQL/Redis (for example `brew services stop mysql` / `brew services stop redis`) or another Elasticsearch container (`docker ps`, then `docker stop <name>`) first. |
| `required variable DB_PASSWORD is missing a value` from `docker compose` | `.env` is missing or incomplete. Run `cp .env.example .env` in the project root. |
| `Port 8080 was already in use` | Find the process with `lsof -i :8080` (Windows: `netstat -ano \| findstr :8080`) and stop it, or run on another port: `./gradlew bootRun --args='--server.port=8081'` |
| `Could not resolve placeholder 'XYZ'` at startup | A required variable is missing from `.env`, or the app was started outside the project root (so `.env` wasn't found). |
| `Client id of registration 'google' must not be empty` | `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` are empty. Fill them in (any placeholder lets the app start, but Google login then fails). |
| Google error `redirect_uri_mismatch` | In Google Cloud Console → Credentials → your OAuth client, add `http://localhost:8080/login/oauth2/code/google` as an authorized redirect URI. |

## Environment variables

All variables live in `.env` (template: [.env.example](.env.example)). "Required" means the app does not start without the variable. This was checked by booting with each third-party key empty. Keys marked "no" can stay empty, and only the feature named in brackets fails. Keep every line from `.env.example` in `.env`, even if empty: placeholders without a default (for example `${STRIPE_SECRET_KEY}`) fail when the variable is missing entirely.

| Variable | Required | Purpose | Where to get it |
|---|---|---|---|
| `DB_NAME` | no | Database the MySQL container creates (default `Mini_OTA`). Must match the name in `DB_URL`. | Pre-filled |
| `DB_URL` | no | JDBC URL (default `jdbc:mysql://localhost:3306/Mini_OTA`) | Pre-filled |
| `DB_USERNAME` / `DB_PASSWORD` | yes | MySQL app user, created by the container on first start. Must not be `root`. | Pre-filled local defaults |
| `DB_ROOT_PASSWORD` | yes (Compose only) | MySQL root password, used only by the container | Pre-filled local default |
| `ELASTICSEARCH_URIS` | no | Elasticsearch URL (default `http://localhost:9200`) | Pre-filled |
| `ELASTICSEARCH_USERNAME` / `ELASTICSEARCH_PASSWORD` | no | Basic auth. Leave empty for the Compose node (security disabled), and set them only for a secured cluster. | Your cluster |
| `REDIS_HOST` / `REDIS_PORT` | no | Redis (defaults `localhost`, `6379`) | Pre-filled |
| `JWT_BASE64_SECRET` | yes | Base64 HMAC key that signs access and refresh JWTs | `openssl rand -base64 64` |
| `GUEST_OTP_HMAC_SECRET` | yes | Key used to hash guest booking OTPs | `openssl rand -base64 48` |
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | yes (startup fails if empty) | Google OAuth2 login | Google Cloud Console → APIs & Services → Credentials → OAuth client (Web) |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | no (sending OTP/password emails fails) | Gmail SMTP for OTP and password emails | Your Gmail address plus a Gmail App Password (Google Account → Security → App passwords) |
| `STRIPE_SECRET_KEY` | no (Stripe payments fail) | Stripe API key (use a test key locally) | Stripe Dashboard → Developers → API keys |
| `STRIPE_WEBHOOK_SECRET` | no (webhook verification fails) | Verifies Stripe webhook signatures | Output of `stripe listen` (local) or Dashboard → Webhooks → endpoint signing secret |
| `R2_ACCOUNT_ID` / `R2_ACCESS_KEY` / `R2_SECRET_KEY` | no (image upload/delete fails) | Cloudflare R2 image storage | Cloudflare Dashboard → R2 → Manage API tokens |
| `R2_BUCKET` | no | Bucket name (default `mini-ota-images`) | Cloudflare Dashboard → R2 |
| `R2_PUBLIC_BASE_URL` | no (image URLs are wrong) | Public read URL for images (not the `r2.cloudflarestorage.com` endpoint) | R2 bucket → Settings → Public Development URL or custom domain |
| `SEPAY_ACCOUNT_NUMBER` / `SEPAY_BANK_CODE` / `SEPAY_BANK_NAME` / `SEPAY_WEBHOOK_API_KEY` | no | SePay bank-transfer QR and webhook (empty means SePay is disabled) | SePay dashboard |
| `FRONTEND_ORIGIN` | no | CORS: origin(s) allowed to call the API with cookies, comma-separated (default `http://localhost:3000`) | Your frontend URL |
| `FRONTEND_OAUTH_CALLBACK_URL` | no | Where Google login redirects with `?code=` (default `http://localhost:3000/api/account/oauth/callback`) | Your frontend URL |
| `FRONTEND_LOGIN_FAILED_URL` / `FRONTEND_RESET_PASSWORD_URL` | no | Frontend pages for a failed social login and for the password-reset link | Your frontend URL |
| `BOOKING_EXPIRATION_MINUTES` | no | How long an unpaid booking is held (default `15`) | Your choice |
| `SEARCH_NEARBY_RADIUS_KM` | no | Radius for "nearby" hotel search (default `3`) | Your choice |
| `APP_SEED_RESET` | no | `true` **wipes** and re-seeds the catalog on startup. Set it once, then set it back to `false`. | Your choice |
| `SEED_ADMIN_EMAIL` / `SEED_ADMIN_PASSWORD` / `SEED_OWNER_EMAIL` / `SEED_OWNER_PASSWORD` | no | Admin and owner accounts created at startup (skipped if empty) | Your choice |

## API documentation

The API is documented with springdoc (OpenAPI 3). Swagger is the source of truth for endpoints. It is enabled only in the `dev` profile, which is the default.

- Swagger UI: http://localhost:8080/swagger-ui/index.html (`/swagger-ui.html` redirects there)
- OpenAPI JSON: http://localhost:8080/v3/api-docs (can be imported into Postman)

To call protected endpoints from Swagger:
1. Run `POST /api/v1/auth/login` and copy `data.access_token` from the response.
2. Click **Authorize** (the `bearerAuth` scheme) and paste the token only, without the `Bearer ` prefix.

Key endpoints at a glance:

| Endpoint | Purpose |
|---|---|
| `POST /api/v1/auth/login` | Email/password login. Returns an access token and sets the refresh cookie. |
| `POST /api/v1/auth/oauth2/exchange` | Exchanges the Google-login one-time code for a session |
| `GET /api/v1/hotels` | Lists and filters hotels (public) |
| `POST /api/v1/bookings` | Creates a booking (public, so guests can book) |
| `POST /api/v1/payment/create-payment-intent` | Starts a Stripe or SePay payment for a booking |

Older per-controller notes are in [docs/api/](docs/api/README.md).

## Project structure

```
src/main/java/com/Mini_OTA/rebuild/
├── controller/            REST controllers (controller/dev = dev-profile-only seed/test endpoints)
├── service/               Business logic (auth, booking, payments, discounts, search, media, ...)
├── domain/                JPA entities, request/response DTOs, exception types
├── repository/            Spring Data JPA repositories
├── config/                Security, JWT, OpenAPI, Redis, cache, R2, CORS
├── component/             OAuth2 success/failure handlers, StartupRunner (seeding), storage helpers
├── interFace/implement/   Payment gateways (Stripe, SePay)
├── search/                Elasticsearch documents, repositories, sync events
├── cache/                 Redis auth cache and cache tracking
├── scheduler/             Booking expiry and payment-capture jobs
├── filter/, error/, util/ Request timing, global exception handler, response wrapper and JWT utilities
src/main/resources/        application*.properties, seed/ JSON data, email templates
docs/                      Architecture, development notes, per-module specs
```

Seeding, tests/CI, the response format and the Docker image are covered in [docs/development.md](docs/development.md).

Contributor guides (English and Vietnamese), such as adding a new CRUD entity, are in [docs/guides/](docs/guides/README.md).
