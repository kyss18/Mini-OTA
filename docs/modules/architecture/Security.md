# Security Architecture

This document reflects the current security-related code only
(`config/`, `util/JwtUtils.java`, `controller/Auth/`, `service/AuthService.java`,
`service/UserDetailCustom.java`, `domain/User.java`, `domain/Role.java`,
`domain/Permission.java`, `util/constant/RoleEnum.java`, and every
`@PreAuthorize` in `controller/`). No behavior is inferred beyond what is
written in code.

## Overview

The app is a Spring Security **OAuth2 resource server** validating self-issued
JWT bearer tokens (`SecurityConfig.filterChain`,
`.oauth2ResourceServer(oauth2 -> oauth2.jwt(...))`). `@EnableMethodSecurity` is
active, so most fine-grained authorization is enforced via `@PreAuthorize` on
controller methods rather than URL matchers.

Two coexisting authorization models are present in the code:
- The real one: `User` ↔ `Role` ↔ `Permission` entities, whose permission codes
  back every `@PreAuthorize` check and are resolved fresh from the database on
  every request via `CustomJwtAuthenticationConverter`.
- A legacy one: `User.role` (`RoleEnum.CUSTOMER`/`ADMIN`), used only in a few
  hand-written `if` checks inside `ReviewService` and `BookingService`,
  independent of the Permission graph (see [Security Risks](#security-risksinconsistencies)).

There are also two independent ways a user reaches an authenticated state:
password login (`/api/v1/auth/login`, backed by `UserDetailsService` +
`AuthenticationManager`) and a manually-implemented Google ID-token login
(`/api/v1/auth/login-google`, not using Spring's OAuth2 client machinery).

## Authentication

**Password login** — `POST /api/v1/auth/login` (`AuthController`, lines 45–83):
1. Builds `UsernamePasswordAuthenticationToken(email, password)` and calls
   `AuthenticationManager.authenticate(...)`.
2. Spring's `DaoAuthenticationProvider` calls
   `UserDetailCustom.loadUserByUsername(email)` (`service/UserDetailCustom.java`),
   which looks up `User` by email (`UserService.getUser_by_email` →
   `UserRepository.findByEmail`) and throws `BadCredentialsException` if not
   found.
3. The found `User` is wrapped in `CustomUserDetailloading`
   (`config/CustomUserDetailloading.java`), which exposes the stored BCrypt
   hash via `getPassword()`. `DaoAuthenticationProvider` compares it against
   the submitted password using the `PasswordEncoder` bean.
4. On success, `JwtUtils.createAccessToken(Authentication)` /
   `createRefToken(Authentication)` mint the tokens (see [JWT](#jwt)).

Note: `CustomUserDetailloading.getAuthorities()` is hardcoded to always return
a single `SimpleGrantedAuthority("ROLE_USER")`, ignoring whatever authorities
were passed into its constructor. This return value is never actually consumed
for an authorization decision — it only exists transiently during this login
call, purely to satisfy the `UserDetails` interface, before JWTs (and the
per-request permission converter described below) take over.

**Google login** — see [Google OAuth2](#google-oauth2). This does not go
through `AuthenticationManager`/`UserDetailsService` at all; it is a
hand-written controller/service flow.

**Per-request authentication** — once a client holds an access token, every
subsequent request authenticates via the JWT resource-server filter
(`oauth2ResourceServer().jwt(...)`), not via `UserDetailsService`. The decoded
`Jwt` becomes the `Authentication` principal directly (a `JwtAuthenticationToken`), and its authorities come from `CustomJwtAuthenticationConverter` (below).

## JWT

**Signing** — `JwtUtils.JWT_ALGORITHM = MacAlgorithm.HS512` (symmetric). The
key is built from `project.jwt.base64-secret` (Base64-decoded into a
`SecretKeySpec`) by both `SecurityConfig.getSecretKey()` and
`JwtUtils.getSecretKey()` (two independent copies of the same logic). Signing
uses the `JwtEncoder` bean (`NimbusJwtEncoder` over an `ImmutableSecret`);
decoding uses the `JwtDecoder` bean (`NimbusJwtDecoder.withSecretKey(...).macAlgorithm(HS512)`), which logs `">>> JWT error: <message>"` to stdout and
rethrows on any decode failure.

**Access token** (`JwtUtils.createAccessToken`):
- Subject = user email.
- Claim `user` = `{id, email, name}` (a `RestLoginDTO.UserLogin` object).
- Expiry = now + `project.jwt.access-token-validity-in-seconds`.
- Two overloads exist: one takes the login `Authentication` (reads
  `CustomUserDetailloading`); the other takes a `User` directly (used by the
  Google-login/session-completion flows) and **hardcodes
  `.claim("role", RoleEnum.CUSTOMER)` regardless of the user's real role**
  (`JwtUtils.java:117`).

**Refresh token** (`JwtUtils.createRefToken`):
- Same subject/`user` claim shape, plus a `role` claim.
- The `Authentication`-based overload correctly uses
  `refreshTokenValidityInSeconds` for expiry and sets `role` from
  `CustomUserDetailloading.getRole()` (the legacy `RoleEnum`).
- The `User`-based overload (used by Google login / session completion) has
  two bugs: it computes expiry from `this.accessTokenValidityInSeconds`
  instead of `refreshTokenValidityInSeconds` (`JwtUtils.java:126`), and it
  hardcodes `.claim("role", "Role-user")` as a literal string
  (`JwtUtils.java:134`) rather than the enum used elsewhere.

**Validation** — `JwtUtils.checkRefValid(token)` builds its own
`NimbusJwtDecoder` (not the `JwtDecoder` bean) and decodes/verifies signature +
expiry, throwing on failure. Access tokens on protected endpoints are
validated by the standard resource-server mechanism (the `JwtDecoder` bean).

**Obtaining the current user** — `JwtUtils.getCurrentUserLogin()` reads
`SecurityContextHolder`'s `Jwt` principal and returns its subject (email).
`JwtUtils.getIdUserLogin()` reads the `user` claim map and extracts `id` (no
null-safety — throws if the claim/authentication is absent).

**Authorization claims resolution** — `CustomJwtAuthenticationConverter`
(`config/CustomJwtAuthenticationConverter.java`) is registered as the
`jwtAuthenticationConverter` on the resource server. On every authenticated
request it:
1. Reads the JWT's `user` claim, extracts `id`.
2. Queries `PermissionsRepository.findAllPermissionsByUser(id)` — a live JPQL
   query joining `Permission → Role → User` (no caching; a comment notes
   `"caching permission comming soom"`).
3. Maps each `Permission.permissionName` directly (no prefix) to a
   `SimpleGrantedAuthority`.
4. Returns a `JwtAuthenticationToken` whose authorities are exactly those
   permission-code strings — this is what every `hasAuthority(...)` check
   evaluates against. The `role` claim inside the JWT itself is not consulted
   here.

**Delivery** — access token is always returned in the JSON response body.
Refresh token is always set as a cookie, never returned in the body (see
[Refresh Token](#refresh-token)).

**Expiration** — both `project.jwt.access-token-validity-in-seconds` and
`project.jwt.refresh-token-validity-in-seconds` are configured in
`application.properties` (values not reproduced here). Both currently hold the
same large numeric value, making effective access-token and refresh-token
lifetimes identical rather than the more typical short-access/long-refresh
split.

## Google OAuth2

Two separate, disconnected code paths exist. Only the second is exercised by
the visible controller/service logic; the first appears to be leftover test
wiring.

**Path A — Spring's built-in `.oauth2Login()`** (`SecurityConfig.java:140–195`):
Standard Spring Security browser redirect flow (`/oauth2/**`,
`/login/oauth2/**` are `permitAll`). No custom `OidcUserService`/
`OAuth2UserService` is registered, so Spring's default `OidcUserService`
handles the Google token exchange — it never touches the local `User` table.
- `successHandler`: casts the principal to `OidcUser`, reads email/name, and
  writes a **hardcoded fake token** `"test-jwt-123"` as the JSON response body
  (comment: "Tạm thời giả JWT để test response trước" — "temporarily fake JWT
  to test the response first"). No real JWT is generated and nothing is
  persisted.
- `failureHandler`: registered **twice** in the builder; the second
  registration silently overwrites the first, so the only failure behavior
  that actually runs is `res.sendRedirect("https://youtube.com")` — the first
  handler (401 JSON `"Google login failed"`) is dead code.
- Nothing in this path calls `JwtUtils` or `AuthService`.

**Path B — manual Google ID-token verification** (the actual production
flow): `POST /api/v1/auth/login-google` (`AuthController`, lines 135–143)
```
Browser/Frontend                Spring app                          Google
      |  POST /login-google           |                                |
      |  { credential: <id_token> } -->|                                |
      |                                | GoogleLoginProvider.authenticate()
      |                                |  GET tokeninfo?id_token=... -->|
      |                                |<-- {email, name, ...} ---------|
```
1. `GoogleLoginProvider` (`interFace/implement/GoogleLoginProvider.java`)
   calls Google's `https://oauth2.googleapis.com/tokeninfo?id_token={token}`
   directly and returns the raw attribute map, or throws on failure. Only
   `email` and `name` are ever read from this map; `sub`/`picture` are not
   used.
2. `AuthService.loginByGoogle` looks up `userRepository.findByEmail(email)`:
   - **Existing user** → builds a `LOGIN_SUCCESS` response, generates access +
     refresh tokens via `JwtUtils.createAccessToken(user)` /
     `createRefToken(user)`, persists the new refresh token on the user row,
     sets the `refresh-token-Mini` cookie. No fields (name, etc.) are synced
     from Google onto the existing row.
   - **No matching user** → does not create an account. Generates a random
     `sessionId`, caches a `ResSession` (email, name, `sessionExpiredAt` = now
     + 7 minutes) in Redis under key `social:<sessionId>` (7-minute TTL), and
     returns `REGISTER_REQUIRED` + the `sessionId` to the client. No redirect
     — this is a JSON API response, not a browser redirect.
3. **Profile completion** — `POST /api/v1/auth/session`
   (`AuthController`, lines 144–159): client submits the `sessionId` plus
   additional required fields (username, phone). The controller validates the
   Redis key exists (else `ExceptMessage("Session not found")`), reads back
   the cached session, **deletes the Redis key** (single-use), and calls
   `AuthService.createAccountFromProvider`, which creates a new `User`
   (`role = RoleEnum.CUSTOMER`, `password = null`, email/name from the cached
   Google session, username/phone from the request), issues access + refresh
   tokens, sets the cookie, and returns the login DTO.

There is no literal `completeProfile`/`isProfileComplete` flag in the code —
`StatusAccount.REGISTER_REQUIRED` plus the Redis-backed session is the closest
equivalent mechanism.

## Authorization / RBAC

**Model**: `User` ←N:M→ `Role` (join table `user_roles`) ←N:M→ `Permission`
(join table `RolePermissions`).
- `Role.level` (Integer, not null) is a hierarchy rank — used only by
  `RoleService` to gate role create/update (a caller may only manage roles
  with a numerically higher/weaker level than their own minimum role level).
  It is **not** referenced anywhere in `@PreAuthorize` or the JWT converter.
- `Permission.permissionName` is the exact string used as the Spring Security
  authority (e.g. `USER_READ`, `BOOKING_READ_OWN`, `ROLE_ASSIGN_PERMISSION`),
  grouped by `Permission.module` (BOOKING, AMENITY, DISCOUNT, HOTEL, REVIEW,
  ROOM, ROOM_IMAGE, ROOM_TYPE, USER, VIEW, WISHLIST, ROLE, PERMISSION).

**How permissions are checked**: `CustomJwtAuthenticationConverter` re-queries
`PermissionsRepository.findAllPermissionsByUser(id)` on every request (from
the JWT's `user.id` claim) and exposes the result as `GrantedAuthority`
strings — i.e. authorization always reflects the user's *current* DB state,
not anything baked into the token itself.

**`@PreAuthorize` patterns**: every occurrence across all controllers uses
`hasAuthority('CODE')` or `hasAnyAuthority('A', 'B', ...)` with raw permission
codes — never `hasRole(...)`, never `hasPermission(...)` (no
`PermissionEvaluator` is implemented). Representative examples:
- Single permission: `RoleController` (`ROLE_CREATE/READ/UPDATE/DELETE/ASSIGN_PERMISSION`), `PermissionController` (`PERMISSION_READ`), `HotelController` (`HOTEL_CREATE`), `AmenityController`, `ViewController`, `RoomController`, `RoomImageController`, `RoomTypeController`, `WishlistController`, `DiscountController`, `ReviewController`, `UserController` (`USER_READ/UPDATE/DELETE` variants).
- `hasAnyAuthority` for "own vs. hotel-scoped vs. all" variants: e.g.
  `BookingController` (`BOOKING_READ_ALL`/`BOOKING_READ_OWN`/`BOOKING_READ_HOTEL`,
  `BOOKING_CANCEL_OWN`/`BOOKING_CANCEL_ROOM`/`BOOKING_CANCEL_ALL`),
  `HotelController`/`RoomController` (`*_UPDATE_OWN`/`*_UPDATE_ALL`,
  `*_DELETE_OWN`/`*_DELETE_ALL`).
- `UserService.update` additionally does a manual (non-annotation) authority
  check by string-comparing `SecurityContextHolder` authorities against the
  literal `"USER_UPDATE"` — a third, ad hoc pattern alongside `@PreAuthorize`.

**Legacy `RoleEnum`** (`util/constant/RoleEnum.java`: `CUSTOMER`, `ADMIN`) —
still live, stored on `User.role`, but never used in `@PreAuthorize` or the
JWT converter. Actual usages:
- `UserService`/`AuthService` default new users' `role` to `CUSTOMER`
  (explicitly documented in `UserService` as "just a display enum, grants no
  real permission").
- **Manual ownership-or-admin checks** duplicating/bypassing the
  Permission-based checks: `ReviewService` (`review.getUser().getId().equals(user_id) || currentUser.getRole() == RoleEnum.ADMIN`) and `BookingService`
  (same pattern in `fetch_id`) — these run *in addition to* the
  `@PreAuthorize("hasAuthority('REVIEW_DELETE')")`/similar checks already on
  the corresponding controller methods.
- `StartupRunner` seeds admin/owner accounts with both `RoleEnum.ADMIN` set
  *and* the corresponding `Role` entity (`ROLE_ADMIN`/`ROLE_OWNER`) assigned —
  the two systems are populated in parallel for seed data but are not kept in
  sync by any code path.
- `JwtUtils.createAccessToken(User)` hardcodes `role = RoleEnum.CUSTOMER`
  regardless of the real user (see [JWT](#jwt)).

## Endpoint Security

Defined once in `SecurityConfig` as three static path lists, checked in this
order before the catch-all:
- **`PUBLIC_ENDPOINTS`** (permitAll regardless of HTTP method): `/api/v1/users`
  + `/api/v1/users/**`, `/api/v1/auth/login`, `/api/v1/auth/login-google`,
  `/api/v1/auth/login-google2`, `/api/v1/auth/session/**`,
  `/api/v1/hotels/*/thumbnail`, `/api/v1/rooms/*/thumbnail`, `/oauth2/**`,
  `/login/oauth2/**`.
- **`PUBLIC_GET_ENDPOINTS`** (permitAll for GET only): hotel/room/amenity/view/
  roomtype/review browsing, provinces/wards reference data, and public booking
  lookup by id+email. A code comment explains this split explicitly: it lets
  guests browse catalog data without login while still requiring
  authentication (and the matching `@PreAuthorize`) for POST/PUT/DELETE on the
  same paths; `@PreAuthorize` was deliberately removed from the GET controller
  methods listed here (`HotelController`, `RoomController`,
  `AmenityController`, `ViewController`, `RoomTypeController`,
  `ReviewController`).
- **`PUBLIC_POST_ENDPOINTS`** (permitAll for POST only): `/api/v1/bookings` —
  guest checkout without an account.
- **Everything else**: `anyRequest().authenticated()`. No `hasRole`/
  `hasAuthority` is used at this URL-matcher level — all fine-grained
  permission checks happen via `@PreAuthorize` on the controller methods (see
  [Authorization / RBAC](#authorization--rbac)).

## Password Security

Single `PasswordEncoder` bean: `new BCryptPasswordEncoder()`
(`SecurityConfig.java:98–101`), default strength (no cost factor override).
Used implicitly by `DaoAuthenticationProvider` during `/login`, and explicitly
in `AuthService.validateUser` via `passwordEncoder.matches(rawPassword, storedHash)`. Google-provisioned accounts are created with `password = null`
(no local password set).

## Refresh Token

There is no separate `RefreshToken` entity or table.
- **Storage**: a single string column, `User.refreshToken`
  (`MEDIUMTEXT`, `@JsonIgnore`) — one active refresh token per user, no
  history/multi-session table.
- **Generation**: `JwtUtils.createRefToken(...)` (see [JWT](#jwt) for the two
  overloads and their differing bugs).
- **Rotation**: every successful `/login`, `/refresh`, `/login-google`, and
  `/session` call generates a brand-new refresh token and overwrites the
  stored column (`AuthService.save_ref`) — the previous token is implicitly
  invalidated by being overwritten, not by an explicit revocation list.
- **Validation** (`GET /api/v1/auth/refresh`, `AuthController.java:85–113`):
  reads the `refresh-token-Mini` cookie, decodes/verifies it via
  `JwtUtils.checkRefValid` (signature + expiry), extracts the email subject,
  then requires an **exact string match** between the presented token and the
  value currently stored on that user's row
  (`UserService.findByRefreshTokenAndEmail`) — this is what makes an
  already-rotated (previously used) token fail even if not yet expired.
- **Delivery**: `Set-Cookie: refresh-token-Mini`, `maxAge=8640000` (~100 days),
  `path=/api/v1`. The cookie set during `/login` does **not** set
  `httpOnly(true)`. `/logout` clears the user's stored `refreshToken` (set to
  null) and clears the cookie with `maxAge(0)` but a **different path
  (`/`)** than it was originally set with (`/api/v1`) — browsers match cookies
  by path, so this clear may not actually remove the original cookie.
- **Expiration**: governed by the JWT's own `exp` claim
  (`project.jwt.refresh-token-validity-in-seconds`) and separately bounded by
  the cookie's own `maxAge`; no additional DB-side expiry check beyond the
  string-match lookup above.

## Session / CSRF / CORS

- **CSRF**: disabled entirely (`.csrf(csrf -> csrf.disable())`).
- **Session**: `SessionCreationPolicy.IF_REQUIRED` (creates an HTTP session
  only if something requires one) — not `STATELESS`, despite the app otherwise
  being a JWT bearer-token resource server.
- **CORS**: `.cors(Customizer.withDefaults())` is enabled on the filter chain,
  but **no `CorsConfigurationSource` bean, `WebMvcConfigurer.addCorsMappings`,
  or `@CrossOrigin` annotation exists anywhere in the codebase**. With no such
  bean present, there is no explicit allowed-origins/methods/headers
  configuration in code.

## Sensitive Data Protection

- `User.password` and `User.refreshToken` are annotated `@JsonIgnore`. An
  in-code comment on `User` records that this was a deliberate fix after a
  confirmed leak: `Review.user` previously serialized the full `User` object
  (including password hash and refresh token) in public review responses.
- `User.role` (legacy `RoleEnum`) and `User.roleEntity` (the `Role`/
  `Permission` graph — `User↔Role` is now a real one-to-many, not the old
  many-to-many `roles` collection) are **not** excluded from serialization.
  `Role.permissions` and `Permission` fields are also not excluded (only
  their inverse `mappedBy` sides — `Role.users`, `Permission.roles` — carry
  `@JsonIgnore`). Concretely, `UserController.getById`
  (`GET /admin/users/{userId}`) and `fetch_id_all` return the raw `User`
  entity, which serializes that user's full role and permission graph in the
  response body. (The former example here, `addRole`/
  `POST /users/{userId}/roles`, no longer exists — role assignment was folded
  into `PUT /admin/users/{userId}`, see [UserController.md](../../api/UserController.md).)

## Security Risks / Inconsistencies

- **Dual authorization systems**: legacy `RoleEnum.ADMIN` manual checks in
  `ReviewService`/`BookingService` run independently of, and can disagree
  with, the `@PreAuthorize`/Permission-based checks on the same endpoints — a
  user's `RoleEnum` and their assigned `Role`/`Permission` set are not kept in
  sync by any code path.
- `CustomUserDetailloading.getAuthorities()` is hardcoded to `ROLE_USER`,
  discarding its constructor-supplied authorities — currently harmless only
  because nothing consults it for authorization, but misleading dead code.
- `JwtUtils.createAccessToken(User)` hardcodes the `role` claim to
  `RoleEnum.CUSTOMER` regardless of the actual user (affects Google-login and
  session-completion issued tokens).
- `JwtUtils.createRefToken(User)` computes its expiry from the *access*-token
  validity constant instead of the refresh-token one, and hardcodes
  `role = "Role-user"` as a literal string.
- Spring's built-in `.oauth2Login()` success/failure handlers
  (`SecurityConfig.java:140–195`) are vestigial/test code — a hardcoded fake
  access token and a hardcoded redirect to `https://youtube.com` — left active
  in the filter chain alongside the real, separate manual Google-login flow.
  Registering `.failureHandler()` twice means the first handler is silently
  dead code.
- `AuthEntryPointJwt` (`config/AuthEntryPointJwt.java`) is an unused,
  empty-bodied `AuthenticationEntryPoint`, never wired into the filter chain —
  dead code alongside the actually-used `CustomAuthenticationEntryPoint`.
- No `AccessDeniedHandler` (403) is registered on the resource server (a
  commented-out line shows an abandoned attempt); 403s for method-security
  denials are instead produced globally by `Global_exception`'s
  `@ExceptionHandler(AuthorizationDeniedException.class)`.
- `.cors(Customizer.withDefaults())` is enabled with no
  `CorsConfigurationSource` bean anywhere — no real CORS policy is configured
  in code.
- CSRF is disabled while session policy is `IF_REQUIRED` rather than
  `STATELESS` — an inconsistent combination for a design that is otherwise
  pure JWT-bearer.
- Refresh-token cookie set during `/login` lacks `httpOnly`; `/logout` clears
  the cookie with a mismatched `path`, which may not actually delete it in the
  browser.
- `PermissionController`'s permission-listing endpoints are gated by
  `@PreAuthorize("hasAuthority('PERMISSION_READ')")` but their underlying
  service methods are unimplemented stubs.
- `logging.level.org.springframework.security=DEBUG` and
  `...security.oauth2=TRACE` are enabled in `application.properties` — verbose
  security logging that can surface tokens/claims in application logs.
- `project.jwt.base64-secret` and the Google OAuth2 client id/secret
  (`spring.security.oauth2.client.registration.google.client-id`/
  `client-secret`) are configured as plaintext values directly in
  `application.properties` rather than externalized to environment variables
  (existence and property keys only are documented here; no values are
  reproduced).
- A malformed/invalid access token that fails resource-server JWT decoding
  (`BadJwtException`) is caught by `Global_exception`'s generic handler and
  surfaces as HTTP 400, not the 401 that `CustomAuthenticationEntryPoint`
  would otherwise produce for a missing/rejected token.
- `CustomAuthenticationEntryPoint` delegates to a `BearerTokenAuthenticationEntryPoint` and then writes its own JSON body to the same response — a
  potential double-write if the delegate already committed the response.

## Unknown / Not Derivable From Code

- Whether Spring's built-in `.oauth2Login()` Google redirect path
  (`/oauth2/**`) is reachable/used by any real frontend, or is entirely dead
  test code — no frontend code is present in this repository to confirm.
- The actual production CORS origins/policy — none are configured in code, so
  either CORS is handled outside this application (reverse proxy/gateway) or
  cross-origin requests are effectively restricted by the browser's default
  same-origin behavior; not determinable from source alone.
- Whether `AuthProvider` (`util/constant/AuthProvider.java`: `LOCAL`, `GOOGLE`)
  is intended to distinguish account origin — it exists but is not referenced
  by any `User` field or service logic.
- Frontend expectations/UI for the `REGISTER_REQUIRED` two-step Google signup
  session (this doc describes only the backend contract).
- Numeric values of `project.jwt.access-token-validity-in-seconds`,
  `project.jwt.refresh-token-validity-in-seconds`, and the OAuth2 client
  credentials — intentionally not reproduced; confirmed present in
  `application.properties` by key name only.
