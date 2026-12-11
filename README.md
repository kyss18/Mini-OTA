# Mini-OTA

Mini-OTA is a backend for a mini Online Travel Agency (hotel booking platform), built with Spring Boot. It supports hotel/room catalog management, bookings, discounts, reviews, wishlists, and a role/permission-based authorization system on top of JWT authentication (including Google login).

## Tech stack

- **Java 17**, **Spring Boot 4.1.0**
- **Spring Web MVC** + **Spring Validation**
- **Spring Security** (OAuth2 Resource Server, JWT) with `@PreAuthorize` method security
- **Spring Data JPA** (Hibernate) + **MySQL**
- **Spring Data Redis** (used for caching and short-lived Google-login sessions)
- **Thymeleaf** (+ Spring Security extras)
- **turkraft/spring-filter** for dynamic query filtering (`?filter=...`) on list endpoints
- **Lombok**
- **Gradle** (wrapper included, no local Gradle install needed)

## Prerequisites

- JDK 17
- MySQL server running locally (or update the datasource URL)
- Redis server running locally
- No local Gradle install required — use `./gradlew` (or `gradlew.bat` on Windows)

## Configuration

Configuration lives in [src/main/resources/application.properties](src/main/resources/application.properties). Defaults for local development:

| Property | Default | Notes |
|---|---|---|
| `server.port` | `8080` | App listens on `http://localhost:8080` |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/Mini_OTA` | Create the `Mini_OTA` schema before first run |
| `spring.datasource.username` / `password` | `root` / `09122004` | Update to match your local MySQL |
| `spring.jpa.hibernate.ddl-auto` | `update` | Tables are created/updated automatically on startup |
| `spring.data.redis.host` / `port` | `localhost` / `6379` | Redis must be running |
| `project.jwt.base64-secret` | (set) | Base64 HMAC secret used to sign/verify access & refresh JWTs |
| `project.jwt.access-token-validity-in-seconds` / `refresh-token-validity-in-seconds` | large values | Token lifetime, in seconds |
| `app.storage.hotel-root` | `uploads/hotels` | Local folder used for hotel/room image storage |
| `spring.data.web.pageable.one-indexed-parameters` | `true` | Pagination `page` query param starts at **1**, not 0 |

Update the MySQL credentials/JWT secret for your environment before running in anything other than local dev — the committed values are placeholders for local use only.

## Setup & run

1. Create the database schema in MySQL:
   ```sql
   CREATE DATABASE Mini_OTA;
   ```
2. Start Redis locally (default port `6379`).
3. Adjust `spring.datasource.username` / `spring.datasource.password` in `application.properties` if they don't match your local MySQL setup.
4. Run the app:
   ```bash
   ./gradlew bootRun
   ```
5. The API is available at `http://localhost:8080`.

### What happens on first startup

[StartupRunner](src/main/java/com/Mini_OTA/rebuild/component/StartupRunner.java) seeds the database automatically:

- All permissions used by `@PreAuthorize` across the controllers (e.g. `HOTEL_CREATE`, `ROOM_READ`, `BOOKING_CANCEL`, ...).
- A `ROLE_ADMIN` role holding **every** seeded permission.
- A default admin account:
  - **email:** `admin@gmail.com`
  - **password:** `123456`
  - Assigned `ROLE_ADMIN` and `RoleEnum.ADMIN`.
- Sample provinces/wards: Ho Chi Minh City (Thanh My Tay, Ben Thanh, Tan Dinh), Ha Noi (Hoan Kiem, Ba Dinh, Tay Ho), Da Nang (Hai Chau, An Hai).

Use the admin account to log in and start exploring the API — it has every permission, so it can create roles, hotels, rooms, discounts, etc.

## Tests & CI

```bash
./gradlew test -PunitOnly   # unit tests only — no DB/Redis/.env needed (what CI runs)
./gradlew test              # everything, incl. @Tag("mysql") tests that boot the app
                            # (need local MySQL, Redis and the .env secrets)
```

GitHub Actions (`.github/workflows/ci.yml`) compiles and runs the unit tests on
every push to `khoa` and on pull requests to `khoa`/`main`. A new test that
starts the Spring context (`@SpringBootTest`) or a Docker container
(Testcontainers) must carry `@Tag("mysql")`, or extend one of the fixtures that
already do, otherwise CI will try to run it without a database / times out.

## Authentication & authorization

- Auth is **stateless JWT** via Spring's OAuth2 Resource Server. After login, send `Authorization: Bearer <access_token>` on every protected request.
- Access tokens are short-lived credentials; a refresh token is issued as an **HttpOnly cookie** (`refresh-token-Mini`, path `/api/v1`) and exchanged via `GET /api/v1/auth/refresh`.
- Authorization is **permission-based**, not role-based directly: every protected endpoint is annotated with `@PreAuthorize("hasAuthority('SOME_PERMISSION')")`. A `Role` is just a named set of permissions; a `User` has one or more `Role`s, and effectively holds the union of their permissions. Manage this via the [Roles & Permissions API](docs/api/RoleController.md).
- The following endpoints are reachable **without** a token (configured in [SecurityConfig](src/main/java/com/Mini_OTA/rebuild/config/SecurityConfig.java)):
  - `POST /api/v1/users` — self-registration
  - `POST /api/v1/auth/login`
  - `POST /api/v1/auth/login-google`
  - `POST /api/v1/auth/session/**`
  - `GET  /api/v1/hotels/*/thumbnail`, `GET /api/v1/rooms/*/thumbnail` (currently disabled in code, see [Hotels](docs/api/HotelController.md) / [Rooms](docs/api/RoomController.md))

  Note that `/api/v1/users/**` is also in that public list at the security-filter level, but the individual `UserController` endpoints (other than create) still carry their own `@PreAuthorize`, so a request without a valid token/authority is rejected by method security anyway. See [UserController.md](docs/api/UserController.md).

  Everything **not** in the list above — including `GET /api/v1/auth/refresh`, `/api/v1/provinces`, `/api/v1/wards`, and `/hi` — requires a bearer token, even when the endpoint has no specific `@PreAuthorize` permission (any authenticated user is enough). Notably, `/auth/refresh` needing a token is a bit of a design wrinkle: it means the endpoint can't currently be used to recover from an *already-expired* access token — see [AuthController.md](docs/api/AuthController.md#get-apiv1authrefresh).

## Response format

Every successful JSON response is wrapped by a global `ResponseBodyAdvice` ([FormatResponse](src/main/java/com/Mini_OTA/rebuild/util/FormatResponse.java)):

```json
{
  "statuscode": 200,
  "message": "Create a booking",
  "data": { }
}
```

- `message` comes from the `@ApiMessage("...")` annotation on the controller method, or defaults to `"Call Api success"`.
- Errors (thrown exceptions, validation failures, `AuthorizationDeniedException`, etc.) are caught by a global `@RestControllerAdvice` ([Global_exception](src/main/java/com/Mini_OTA/rebuild/error/Global_exception.java)) and shaped as:

```json
{
  "statuscode": 400,
  "message": "Call API failed",
  "error": "Email is required"
}
```

`error` is a single string, or an array of strings when multiple validation errors occur at once.

## Quick start

```bash
# 1. Log in as the seeded admin
curl -i -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@gmail.com","password":"123456"}'
# -> response body has data.access_token; response also sets the refresh-token-Mini cookie

# 2. Call a protected endpoint with the access token
curl http://localhost:8080/api/v1/hotels \
  -H "Authorization: Bearer <access_token>"

# 3. Rotate the access token while the current one is still valid
#    (send both the still-valid bearer token and the cookie from step 1 — see the note above)
curl http://localhost:8080/api/v1/auth/refresh \
  -H "Authorization: Bearer <access_token>" \
  -b "refresh-token-Mini=<refresh_token>"
```

## API documentation

Every controller has its own reference doc under [docs/api/](docs/api/README.md), with the full endpoint list, required permissions, and request/response examples:

| Area | Doc |
|---|---|
| Login, refresh, logout, Google login | [AuthController](docs/api/AuthController.md) |
| Roles & their permissions | [RoleController](docs/api/RoleController.md) |
| Permission catalog | [PermissionController](docs/api/PermissionController.md) |
| User accounts & role assignment | [UserController](docs/api/UserController.md) |
| Hotels | [HotelController](docs/api/HotelController.md) |
| Rooms | [RoomController](docs/api/RoomController.md) |
| Room images | [RoomImageController](docs/api/RoomImageController.md) |
| Room types | [RoomTypeController](docs/api/RoomTypeController.md) |
| Amenities | [AmenityController](docs/api/AmenityController.md) |
| Views (e.g. sea view, city view) | [ViewController](docs/api/ViewController.md) |
| Discounts | [DiscountController](docs/api/DiscountController.md) |
| Bookings | [BookingController](docs/api/BookingController.md) |
| Reviews (hotel & room) | [ReviewController](docs/api/ReviewController.md) |
| Wishlist | [WishlistController](docs/api/WishlistController.md) |
| Provinces | [ProvincesController](docs/api/ProvincesController.md) |
| Wards | [WardController](docs/api/WardController.md) |
| Health check | [HelloController](docs/api/HelloController.md) |

See [docs/api/README.md](docs/api/README.md) for the same list with base paths at a glance.
