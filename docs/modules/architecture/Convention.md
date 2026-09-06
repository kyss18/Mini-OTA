# Project Conventions

This document reflects the current code only (`controller/`, `service/`,
`repository/`, `domain/`, `config/`, `error/`, `util/`, `component/`,
`interFace/`). It exists to brief future AI coding tasks on the *actual*
style of this codebase, not an idealized one. For database/schema details see
[Database.md](../modules/architecture/Database.md); for the full auth/JWT/RBAC
design see [Security.md](../modules/architecture/Security.md). This document
does not repeat their content.

## Project Structure

Root package: `com.Mini_OTA.rebuild`.

- `controller/<Feature>/XController.java` — REST endpoints. Nesting is
  per-feature but inconsistent: some are one level deep (`controller/Hotels/HotelController.java`, `controller/Booking/BookingController.java`), some
  nest a controller in a same-named subfolder (`controller/DiscountController/DiscountController.java`), and some sit flat at `controller/` root
  (`HelloController.java`, `ProvincesController.java`, `WardController.java`).
- `service/XService.java` — flat, no subfolders. Roughly one service per
  entity/feature (`HotelService`, `BookingService`, `UserService`, ...), plus
  a few cross-cutting ones (`AuthService`, `FileService`).
- `repository/XRepository.java` — flat, Spring Data JPA interfaces only.
- `domain/` — **JPA entities live directly in this package root**
  (`domain/Hotel.java`, `domain/User.java`, `domain/Booking.java`, etc.),
  *not* in a `domain/entity` subfolder. The same root also holds non-entity
  classes: custom exceptions (`ExceptMessage`, `NotFound`, `Forbidden`,
  `Confict`, `ExceptionMessageArrayList`) and a pagination wrapper (`Meta`).
  There is no dedicated `exception/` package — see
  [Exception Handling](#exception-handling).
- `domain/request/<Feature>/` — request DTOs, one subfolder per feature
  (`Hotels`, `Booking`, `Users`, `Review`, `Role`, `Discount/Detail`, ...).
  A few request DTOs sit flat at `domain/request/` root (`LoginDTO.java`,
  `RegisterAuthDTO.java`).
- `domain/response/<Feature>/` — response DTOs, same per-feature layout.
  `RestResponse.java` (the global envelope, see [API Conventions](#api-conventions)) sits flat at `domain/response/` root.
- `config/` — Spring `@Configuration` classes: `SecurityConfig`,
  `CustomJwtAuthenticationConverter`, `CustomAuthenticationEntryPoint`,
  `CustomUserDetailloading`, `RedisConfig`, `TestFilter`,
  `AuthEntryPointJwt` (unused, see Security.md).
- `error/Global_exception.java` — the single `@RestControllerAdvice`.
- `util/` — stateless helpers and cross-cutting beans: `JwtUtils`,
  `AuthorizeUtil`, `FormatResponse` (response-wrapping `ResponseBodyAdvice`).
  `util/annotate/ApiMessage.java` — a custom method annotation.
  `util/constant/` — enums (`RoleEnum`, `PaymentStatus`, `DiscountUnit`,
  `AuthProvider`, `StatusAccount`).
- `component/` — `@Component`/startup beans not fitting elsewhere:
  `StartupRunner` (data seeding), `HotelStorage`/`RoomStorage` (file storage
  helpers).
- `interFace/` — note the mid-word capitalization (not `interface`, a
  reserved word). Holds `AuthenticationProvider` (a strategy interface) and
  `interFace/implement/GoogleLoginProvider.java` (its one implementation).

## Layer Responsibilities

- **HTTP request/response handling** — controllers. They bind
  `@RequestBody`/`@PathVariable`/`@RequestParam`/`Pageable`/`Specification`,
  call one service method, and wrap the result in `ResponseEntity` (usually,
  not always — see [Controller Conventions](#controller-conventions)).
- **Business logic** — services. Ownership checks, cross-entity validation,
  price/discount calculation (`BookingService.create`), password hashing,
  role/permission graph edits all live in `service/`, not in controllers or
  entities.
- **Database access** — repositories only. Services never build native SQL
  or `EntityManager` queries directly; everything goes through a
  `JpaRepository`/`JpaSpecificationExecutor` method.
- **Validation** — two mechanisms coexist: Bean Validation annotations
  (`@NotBlank`, `@NotNull`, `@Valid`) on request DTOs for shape/presence
  checks, caught by `Global_exception`'s `MethodArgumentNotValidException`
  handler; and hand-written `if`/`Optional.isEmpty()` checks inside services
  for business-rule validation (existence, ownership, state transitions),
  which throw the custom domain exceptions.
- **Authentication/authorization** — see [Security Conventions](#security-conventions). In short: authentication is JWT-bearer
  (resource server), coarse authorization is `@PreAuthorize` on controller
  methods, and some services additionally re-check ownership/role manually.
- **Entity-to-response mapping** — manual, field-by-field, written by hand
  inside the service method that produces the response (no MapStruct/
  ModelMapper/mapper classes anywhere). Several endpoints skip this step
  entirely and return the JPA entity directly (see
  [Inconsistencies](#inconsistencies)).

## Controller Conventions

- `@RestController` + class-level `@RequestMapping("/api/v1...")` (trailing
  slash sometimes included, e.g. `HotelController`'s `"/api/v1/"`, sometimes
  not, e.g. `BookingController`'s `"/api/v1"`).
- Constructor injection everywhere in controllers (final fields, no
  `@Autowired`).
- Endpoint naming is REST-ish plural nouns: `/hotels`, `/bookings`, `/users`,
  with nested scoping paths for role-specific views: `/admin/users/**`,
  `/owner/bookings`, `/users/{userId}/roles`, `/users/me/**`,
  `bookings/me` (note: missing leading `/` on this one path literal in
  `BookingController.getAllByUser`).
- HTTP verbs map fairly conventionally to CRUD, with `PATCH` reserved for a
  partial state transition (`PATCH /bookings/{id}/cancel`).
- Request DTOs are bound with `@Valid @RequestBody`. `ResponseEntity<T>` is
  the common return type, `HttpStatus.CREATED` for creates,
  `ResponseEntity.ok()`/`ResponseEntity.ok().build()` otherwise — but this is
  not universal (see [Inconsistencies](#inconsistencies): some endpoints
  return the DTO/List directly without `ResponseEntity`).
- `@ApiMessage("...")` (custom annotation, read by `FormatResponse`) sets the
  `message` field of the global response envelope. Used on most, not all,
  endpoints.
- `@PreAuthorize("hasAuthority('X')")` / `hasAnyAuthority('A','B',...)` with
  raw permission-code strings is the standard per-endpoint authorization
  check (see [Security Conventions](#security-conventions)). It is
  deliberately *absent* on GET endpoints that are meant to be public catalog
  browsing (hotels/rooms/amenities/views/room types/reviews) — those rely on
  `SecurityConfig.PUBLIC_GET_ENDPOINTS` instead. Comments in the controllers
  (in Vietnamese) explicitly explain this split when present.
- Pagination pattern: controller method takes
  `@Filter Specification<Entity> specification` (turkraft `springfilter`,
  query-string driven) plus a plain `Pageable pageable` parameter, and
  forwards both straight to a service method that returns a
  `ResXPaginate`/`ResXPagniate` DTO (see [DTO Conventions](#dto-conventions)).
- Controllers do not `try/catch`. Methods declare
  `throws ExceptMessage/NotFound/Forbidden/Exception`, and
  `Global_exception` converts whatever surfaces.

## Service Conventions

- Class naming: `XService` (`HotelService`, `BookingService`, `UserService`,
  `RoleService`, ...), `@Service`-annotated.
- Constructor injection is dominant, but not exclusive: `UserService` and
  `AuthService` field-inject `PasswordEncoder`/other collaborators via
  `@Autowired` while also constructor-injecting their repositories in the
  same class — a mixed style within one class, not a per-class choice.
- Method naming is **not** consistently camelCase-verb-noun. Underscored,
  snake_case-flavored names are common alongside normal camelCase in the same
  class: `create_user`, `fetch_id`, `update_own`, `save_user`,
  `delete_hotel`, `getUser_by_email`, next to `fetch_all`, `addroles`,
  `create`. Treat this as the existing norm for these classes — do not
  "fix" it in unrelated edits (see [Rules](#rules-for-future-changes)).
- Business validation is manual: `Optional.isEmpty()`/`isPresent()` checks
  followed by throwing `ExceptMessage`, `NotFound`, `Forbidden`, or `Confict`.
  When multiple checks can fail at once, methods accumulate a
  `List<String> error` and throw `NotFound(error)`/`Confict(error)` once at
  the end (e.g. `HotelService.update_hotel`, `BookingService.create`).
- `@Transactional` is applied to some multi-step mutating methods
  (`UserService.create_user`, `RoleService.create`, `RoomService`,
  `RoomImageService`, `FileService`, `AuthService`, `DiscountService`,
  `StartupRunner.run`) but **not** to others doing comparable
  read-check-then-save work across multiple repositories
  (`HotelService.create`/`update_hotel`/`delete_hotel`,
  `ReviewService`, `BookingService`). There is no clear rule for which
  mutating methods get it. The annotation's import is also split:
  `jakarta.transaction.Transactional` in most of these
  (`UserService`, `RoleService`, `RoomService`, `RoomImageService`,
  `FileService`, `DiscountService`), but the Spring-native
  `org.springframework.transaction.annotation.Transactional` in
  `AuthService` and `StartupRunner`.
- Repository interaction: `repository.findById(id)` returning `Optional`,
  checked with `isPresent()`/`isEmpty()` or `.orElseThrow(...)`
  (both styles appear, sometimes in the same class). `getReferenceById(id)`
  is used when only a lazy reference is needed to set a relation without a
  full load (`HotelService.create`, `ReviewService`).
- Authorization inside services, layered on top of controller
  `@PreAuthorize`: `AuthorizeUtil.check_role_all("PERMISSION_CODE")` for
  "own vs. all" branching (`HotelService`, `BookingService.cancel`); direct
  `SecurityContextHolder` authority string comparison in
  `UserService.update`; and legacy `RoleEnum.ADMIN` checks in
  `ReviewService`/`BookingService` independent of the Permission system (see
  Security.md for why two systems coexist).
- Exception throwing is per-method, not per-class: the same service mixes
  checked (`ExceptMessage`, declared `throws`) and unchecked
  (`NotFound`, `Forbidden`, `Confict`, all `RuntimeException`) exceptions
  depending on which one existed when that method was written.
- Entity-to-DTO mapping is hand-written inline (new DTO, `set` each field
  from the entity/getter chain) — no mapper library or shared mapping method,
  so the same field list is often retyped across `create`, `fetch_id`, and
  `fetch_all` in the same service (e.g. `UserService`).

## Repository Conventions

- All repositories are `@Repository`-annotated interfaces extending
  `JpaRepository<Entity, IdType>`. Entities needing filterable pagination
  additionally extend `JpaSpecificationExecutor<Entity>` (paired with the
  controller's `@Filter Specification<Entity>` parameter — turkraft
  `springfilter`, e.g. `HotelRepository`, `PermissionsRepository`,
  `UserRepository`).
- Custom queries use `@Query` with JPQL (no native SQL observed) and named
  parameters (`@Param`). `JOIN FETCH` is used specifically to solve
  lazy-loading/N+1 needs on read paths that traverse relations
  (`HotelRepository.findByMe` fetches `ward`+`province`;
  `BookingRepository.findBookingByUser_Authorize` fetches `room`+`hotel`).
- Method naming mixes Spring Data derived-query methods
  (`countByImageStartingWith`, `findByImageStartingWith`,
  `existsByRoleName`, `findByEmail`) with custom-named `@Query` methods that
  don't follow derivation naming and sometimes don't describe their actual
  query shape (`findBookingByUser_Authorize` is a fetch-join lookup by id,
  not a "by user" query — the name is a holdover, not literal).
- Two repositories exist as **unused duplicates** of another repository for
  the same entity, confirmed by no references anywhere outside their own
  file: `ProvincesRepository` (dead; `ProvinceRepository` is the one
  actually used, by `HotelService`/`HotelController`/`StartupRunner`) and
  `RoomTypeReopository` (dead typo-named duplicate of `RoomTypeRepository`,
  identical content). Do not extend the dead ones; use the live one for the
  entity.

## Entity Conventions

Entity naming/IDs/relationships/cascade/audit-field specifics are documented
in [Database.md](../modules/architecture/Database.md) — not repeated here.
Code-level conventions:

- All entities live flat under `domain/` (see
  [Project Structure](#project-structure)), `@Entity` + `@Table(name = "...")` (snake_case-ish table names, e.g. `"hotels"`, `"users"`).
- Lombok usage is split roughly by entity: some use `@Data` (`Amenities`,
  `Booking`, `Discounts`, `DiscountDetail`, `Review`, `RoomImage`,
  `RoomType`, `View`), others use `@Getter @Setter` explicitly instead
  (`Hotel`, `User`, `Province`, `Role`, `Permission`, `Ward`, `Wishlist`,
  `Room`). Both are in active use; there is no single Lombok style for
  entities.
- Audit fields (`createdBy`/`createdAt`/`updatedBy`/`updatedAt`), where
  present, are populated by the entity's own `@PrePersist`/`@PreUpdate`
  methods calling `JwtUtils.getCurrentUserLogin()` directly from inside the
  entity class (not by a shared `AuditingEntityListener` or base class).
- Enums are stored with `@Enumerated(EnumType.STRING)`, never ordinal.
- `@JsonIgnore` is applied selectively per-field to prevent leaking secrets
  or relation cycles (`User.password`, `User.refreshToken`, `User.hotel`,
  inverse `mappedBy` collections like `Hotel.reviews`, `User.bookings`,
  `User.reviews`). It is not applied uniformly — see Security.md's
  Sensitive Data Protection section for the specific gaps.

## DTO Conventions

- Request DTOs live under `domain/request/<Feature>/`; response DTOs under
  `domain/response/<Feature>/` (see [Project Structure](#project-structure)
  for the flat-root exceptions).
- Naming is **not** consistent project-wide:
  - Request: `Req<Verb><Noun>DTO` is the majority pattern
    (`ReqCreateHotelDTO`, `ReqUpdateRoomDTO`, `ReqCreateUserDTO`), but
    `<Verb><Noun>Request` also appears (`CreateReviewRequest`,
    `UpdateReviewRequest`, `RoleCreateRequest`, `UserRoleRequest`).
  - Response: `Res<Noun>DTo`/`Res<Noun>` is the majority pattern
    (`ResHotelDTo`, `ResUser`, `ResHotelPaginate`, `ResUserPagniate` — note
    the misspelling "Pagniate", used consistently as the actual class name),
    but `<Noun>ResponseDto` also appears (`ProvinceResponseDto`,
    `RegionResponseDto`).
  - Treat both forms as valid existing convention; match whichever pattern
    the sibling DTOs in the same feature folder already use, don't invent a
    third.
- Validation annotations (`@NotBlank`, `@NotNull`, with a `message = "..."`)
  live on request DTO fields, paired with `@Valid` at the controller
  parameter. `lombok.Data` is standard on request DTOs;
  `@Data`/`@AllArgsConstructor @NoArgsConstructor` is standard on response
  DTOs that need an all-args constructor for stream-mapping
  (`ResHotelDTo`).
- **Entities are returned directly in multiple places**, bypassing response
  DTOs entirely: `HotelController.create`/`uploadHotelImg` return `Hotel`;
  `BookingController` returns `Booking` from nearly every endpoint;
  `UserController.addRole` returns `User`; `UserService.update_own` returns
  `User`. This is inconsistent with the `ResX` DTO pattern used by
  `UserService.fetch_id`/`fetch_all`/`create_user`/`update` — see
  [Inconsistencies](#inconsistencies).
- Pagination response DTOs share one shape: a `Meta meta` field
  (`domain/Meta.java`: `current`, `pageSize`, `totalPages`, `total`) plus a
  `List<ResX> result` field, built manually in the service from a Spring
  `Page<Entity>` (`ResHotelPaginate`, `ResUserPagniate`).

## Exception Handling

- No dedicated `exception/` package — custom exceptions live in `domain/`
  alongside entities (see [Project Structure](#project-structure)).
- Custom exception types, all in `domain/`:
  - `ExceptMessage` — checked (`extends Exception`), single message,
    declared with `throws` at call sites.
  - `NotFound`, `Forbidden`, `Confict` (sic — misspelled, this is the actual
    class name, not a typo to fix), `ExceptionMessageArrayList` — all
    unchecked (`extends RuntimeException`). `NotFound` and `Confict` support
    either a single message or a `List<String> errors`; `Forbidden` supports
    only a single message.
- `error/Global_exception.java` is the single `@RestControllerAdvice`,
  mapping each exception type to an HTTP status and a `RestResponse<Object>`
  body: `NotFound`→404, `Confict`→409, `Forbidden`→403,
  `AuthorizationDeniedException`→403, `ExceptionMessageArrayList`→400,
  `DataIntegrityViolationException`→500, `MethodArgumentNotValidException`→400 (flattens Bean Validation field errors into a message list), and a
  catch-all group (`ExceptMessage`, `HttpMessageNotReadableException`,
  `NoResourceFoundException`, `MissingRequestCookieException`,
  `BadJwtException`, `HttpClientErrorException.BadRequest`,
  `RestClientResponseException`, `InvalidDataAccessApiUsageException`)→400.
- Error response shape is the same `RestResponse<Object>` envelope used for
  success (see [API Conventions](#api-conventions)): `statuscode`, `error`
  (a single `String` if one error, a `List<String>` if several — decided at
  throw time by whichever exception constructor was used), `message` (a
  fixed literal like `"Call API failed"`, not the actual error — the real
  detail is in `error`), `data` (unset).
- Pattern for "not found" vs "forbidden" vs "conflict" is by exception type,
  not by HTTP status set manually in the controller — controllers never
  construct `RestResponse` or set status codes for error cases themselves.

## Naming Conventions

- Classes: `PascalCase`, feature-suffixed by role — `XController`,
  `XService`, `XRepository`, `ReqXDTO`/`XRequest`, `ResXDTO`/`XResponseDto`.
  Several files carry acknowledged misspellings that are the real, in-use
  class names, not typos to silently fix: `Confict`, `ResUserPagniate`,
  `RoomTypeReopository`, `interFace` (package).
- Methods: inconsistent — see [Service Conventions](#service-conventions).
  Both `camelCase` (`fetchAll`-style is rare) and underscored
  (`fetch_id`, `create_user`) verb-first names are established; controllers
  lean more camelCase, services lean more underscored, but neither is pure.
- Variables: short, often abbreviated local names (`req`, `dto`, `res`,
  `optionalX`, `user_id`, `id`) — `user_id`/`Long id` style (snake_case
  locals) appears frequently even in otherwise-camelCase methods.
- DTOs, repositories, services, controllers: see the dedicated sections
  above — do not assume a single canonical pattern for any of these; match
  the sibling files in the same feature folder.

## Dependency Injection

Constructor injection is the dominant, intended pattern across controllers,
services, and repositories — final fields, no `@Autowired` on the
constructor itself. Two known exceptions mix in field-level `@Autowired`
alongside constructor injection in the same class: `UserService`
(`PasswordEncoder`) and `AuthService`. Treat constructor injection as the
default for any new class; field injection is not the pattern to copy.

## Transactions

`@Transactional` marks some multi-step mutating service methods, but its use
is not systematic — see [Service Conventions](#service-conventions) for which
methods have it (and which import of the annotation each uses) versus which
comparable methods don't. There is no class-level `@Transactional` anywhere;
it is always applied per-method. When adding a new mutating method that
writes across more than one repository, follow the pattern of the
`@Transactional`-annotated methods already in that class in preference to
the un-annotated ones, and match that class's existing import
(`jakarta.transaction.Transactional` is the majority choice; only
`AuthService`/`StartupRunner` use the Spring-native one).

## Logging

There is no consistent logging convention. No SLF4J/`Logger` usage exists
anywhere in `src/main/java` (confirmed by search). The few places that log
at all use `System.out.println` directly (`JwtUtils`, `SecurityConfig`'s
`JwtDecoder` bean, `TestFilter`, `HotelService`, `RoomImageService`) — e.g.
`System.out.println(">>> JWT error: " + e.getMessage())`. Framework-level
verbosity is instead controlled via `application.properties`
(`logging.level.org.springframework.security=DEBUG`,
`...security.oauth2=TRACE`, `org.hibernate.SQL=DEBUG`,
`org.hibernate.orm.jdbc.bind=TRACE`, `org.springframework.cache=TRACE`).
Do not introduce a new logging framework/pattern for a single feature; if
logging is needed, match the existing ad hoc `System.out.println` style
already present in the touched class, or raise the inconsistency rather than
silently deciding a new standard.

## API Conventions

Full endpoint-by-endpoint documentation lives in `docs/api/` — this is a
style summary only.

- Base path `/api/v1` (some controllers `/api/v1`, some `/api/v1/` — see
  [Controller Conventions](#controller-conventions)).
- Every successful response body is wrapped by `FormatResponse`
  (`util/FormatResponse.java`, a global `ResponseBodyAdvice`) into
  `RestResponse<T>` (`statuscode`, `error`, `message`, `data`) automatically
  — controllers return the raw body/DTO/entity and never construct
  `RestResponse` themselves for success cases. `String` and `Resource`
  bodies, and any response with HTTP status ≥ 400, pass through unwrapped.
- The `message` field on success responses comes from `@ApiMessage("...")`
  on the controller method when present, else falls back to the literal
  `"Call Api success"`.
- Pagination responses are a `Meta` + `List<ResX>` pair inside a dedicated
  `ResXPaginate` DTO (see [DTO Conventions](#dto-conventions)), driven by
  `@Filter Specification<Entity>` (turkraft springfilter query params) +
  Spring `Pageable`.
- Error responses use the same `RestResponse` envelope with `data` unset and
  `error` populated — see [Exception Handling](#exception-handling).

## Security Conventions

Full architecture in [Security.md](../modules/architecture/Security.md).
Coding-level rules that affect implementation:

- Authorization checks belong on the controller method, as
  `@PreAuthorize("hasAuthority('CODE')")` or
  `hasAnyAuthority('CODE_OWN','CODE_ALL',...)`, using raw permission-code
  strings from `Permission.permissionName` — never `hasRole(...)`, never a
  `PermissionEvaluator`. When an endpoint needs "own vs. hotel-scoped vs.
  all" branching, that branching logic (which record the caller may act on)
  goes in the service via `AuthorizeUtil.check_role_all("CODE")`, not in the
  controller.
- GET endpoints intended as public catalog browsing intentionally omit
  `@PreAuthorize` and rely on `SecurityConfig.PUBLIC_GET_ENDPOINTS` — don't
  add `@PreAuthorize` back onto those without also reconciling the
  `SecurityConfig` path list.
- The authenticated caller's id/email inside a service or controller is
  obtained via `JwtUtils.getIdUserLogin()` / `JwtUtils.getCurrentUserLogin()`
  (reads the `Jwt` principal from `SecurityContextHolder`) — not by adding a
  `Principal`/`Authentication` method parameter (existing code never does
  that in controllers).
- Do not add a second, independent ownership/role check that duplicates
  `@PreAuthorize` unless the existing code in that exact service already
  does so (`ReviewService`, `BookingService` do; most others don't) — this
  is a known, not-recommended, existing pattern, not one to spread further.

## Rules for Future Changes

- Keep business logic, validation, and repository orchestration in
  `service/`, out of `controller/` — this is consistently followed even
  where other things (naming, DTO usage) are not.
- Keep HTTP concerns (`@RequestMapping`, `@PreAuthorize`, `ResponseEntity`,
  `@ApiMessage`) in `controller/`.
- Reuse the existing exception types (`ExceptMessage`, `NotFound`,
  `Forbidden`, `Confict`) and let `Global_exception` handle them — do not add
  a new exception hierarchy or a per-feature exception-handling mechanism.
- Reuse the existing response envelope (`RestResponse` via `FormatResponse`
  + `@ApiMessage`) and the existing `Meta`/`ResXPaginate` pagination shape —
  do not introduce a second response-wrapping mechanism.
- Reuse the existing `@PreAuthorize` + `AuthorizeUtil` security pattern for
  new endpoints — do not introduce a new authorization mechanism
  (`PermissionEvaluator`, URL-matcher-based rules, etc.) for a single
  feature.
- New request/response DTOs for a feature should match the naming pattern
  already used by sibling DTOs in that feature's `domain/request/<Feature>/`
  or `domain/response/<Feature>/` folder (`Req...DTO` vs `...Request`,
  `Res...DTo` vs `...ResponseDto`) rather than picking whichever pattern is
  globally more common.
- Use constructor injection for any new class; do not add field-level
  `@Autowired` to a new class even though `UserService`/`AuthService` do it.
- Do not extend or reference `ProvincesRepository` or `RoomTypeReopository`
  — they are dead duplicates; use `ProvinceRepository`/`RoomTypeRepository`.
- Avoid modifying unrelated modules/features when implementing one feature;
  the codebase's per-feature folder isolation (`controller/<Feature>/`,
  `domain/request/<Feature>/`, etc.) is the one structural convention that
  is followed consistently — preserve it.
- Do not "clean up" the naming/style inconsistencies listed below as a side
  effect of an unrelated task; they are pre-existing and out of scope unless
  the user asks specifically to address them.

## Inconsistencies

- **Entities returned directly instead of response DTOs**: `HotelController`
  (`create`, `uploadHotelImg`), `BookingController` (almost every endpoint),
  `UserController.addRole`, `UserService.update_own` return the raw JPA
  entity (`Hotel`/`Booking`/`User`), while `UserService`'s other methods and
  most other controllers convert to a `ResX` DTO first. This also means
  those entity fields' `@JsonIgnore` annotations are the *only* thing
  preventing oversharing on those paths — there is no DTO-level allowlist.
- **DTO naming has two competing patterns** for both requests
  (`Req...DTO` vs `...Request`) and responses (`Res...DTo` vs
  `...ResponseDto`), split roughly by which feature was built first/last
  rather than by any rule — see [DTO Conventions](#dto-conventions).
- **Service method naming mixes camelCase and underscored verbs** within the
  same class (e.g. `UserService.fetch_all` next to `addroles`;
  `BookingService.user_booking` next to `getAllByOwner`).
- **Mixed dependency injection style**: constructor injection is dominant,
  but `UserService` and `AuthService` also field-inject via `@Autowired` in
  the same class.
- **`@Transactional` coverage is inconsistent**: present on some multi-step
  writes, absent on others that look structurally identical (see
  [Transactions](#transactions)). Where it is present, the import itself is
  also split between `jakarta.transaction.Transactional` (most classes) and
  `org.springframework.transaction.annotation.Transactional`
  (`AuthService`, `StartupRunner`).
- **Manual authorization duplicates `@PreAuthorize`** in some services
  (`ReviewService`, `BookingService.fetch_id`/`cancel` via legacy `RoleEnum`,
  `UserService.update` via a raw `SecurityContextHolder` string check) but
  not in others doing similar ownership checks (`HotelService` uses only
  `AuthorizeUtil.check_role_all`, no legacy-role fallback).
- **`@ApiMessage` is applied inconsistently** — present on most endpoints,
  missing on some in the very same controller (e.g. `HotelController.create`/
  `uploadHotelImg`/`getById`/`hotelPaginate` have none, while
  `delete_hotel` does).
- **Some endpoints are unimplemented stubs that return `null`** despite
  being fully wired with `@PreAuthorize`/`@ApiMessage`/DTOs:
  `UserController.resetPassword`, `updateAll`, `getAll`, `getById` (the
  `/admin/users/**` group) all call no service and `return null`.
- **Duplicate/dead repositories**: `ProvincesRepository` vs
  `ProvinceRepository`, `RoomTypeReopository` vs `RoomTypeRepository` — see
  [Repository Conventions](#repository-conventions).
- **Repository method names don't always describe their query**
  (`findBookingByUser_Authorize` is an id-based fetch-join lookup, not a
  "by user" query).
- **Base path trailing slash** differs between controllers (`"/api/v1/"` in
  `HotelController` vs `"/api/v1"` elsewhere) and one path is missing its
  leading slash (`bookings/me` in `BookingController.getAllByUser`).

## Unknown

- Whether the `Req.../Res...` naming split or the `.../Request`/`.../ResponseDto` split is meant to be the long-term standard — no
  documentation or comment states an intended direction; both are live.
- Whether the unimplemented `/admin/users/**` stub endpoints in
  `UserController` are planned work-in-progress or dead scaffolding — not
  determinable from the code alone.
- Whether `System.out.println`-based logging is intentional (e.g. to avoid
  adding a logging dependency) or simply never replaced with SLF4J — no
  logging configuration or dependency evidence indicates an intended target
  framework.
- Whether `@Transactional`'s inconsistent placement reflects deliberate
  triage (only added where a bug was hit) or omission — not stated anywhere
  in code or comments.
