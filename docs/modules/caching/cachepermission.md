# Task: Cache the permissions API + per-request timing/cache logging (Spring Boot, Gradle)

## Context
- Spring Boot backend (hotel booking app), built with **Gradle**. Check `build.gradle` (or `build.gradle.kts`) for the Spring Boot version first. `CaffeineCacheManager.registerCustomCache` needs Boot 3.2+ / Spring 6.1+. If the project is older, use an equivalent approach.
- Config is in `application.properties` (NOT YAML). Do not create an `application.yml`; add all new settings to the existing `application.properties`.
- Redis is already used, but ONLY for OTP. Do NOT change or break the OTP flow or the Redis config.
- Permissions are seeded by the system. They only change on deploy, never at runtime.
- The permissions API is **read-only**, with two endpoints:
  - `GET /api/v1/permissions`: list
  - `GET /api/v1/permissions/{id}`: fetch by id

## Goals
1. Cache both permission reads in a **local in-memory cache (Caffeine)**, NOT Redis.
2. For every HTTP request, log one line to the console AND to a log file with: method, endpoint (+ query string), HTTP status, cache status, and duration in ms.
3. Allow bypassing the cache per request (dev only), so I can compare DB time with cache time without commenting out code.

## Step 0: Investigate first
- Find the controller, service and repository behind both endpoints. Note whether the list endpoint takes paging/filter/sort params, and whether the endpoints return entities or DTOs.
- Check whether `@EnableCaching` or a `CacheManager` bean already exists, and whether Spring Boot auto-configures a `RedisCacheManager` (Redis is on the classpath).
- Briefly report what you found in your summary.

## Requirements

### A. Dependencies (Gradle)
Add these if missing:
```gradle
implementation 'org.springframework.boot:spring-boot-starter-cache'
implementation 'com.github.ben-manes.caffeine:caffeine'
```

### B. Cache config
- Create `config/CacheConfig.java` with `@EnableCaching` and an explicit `@Primary` `CaffeineCacheManager` bean, so that `@Cacheable` never goes to Redis.
- Register two caches, both with **no expiration** (the data is seeded, and a restart clears the cache):
  - `permissions`: the list
  - `permissionById`: a single permission, keyed by id

### C. Cache the reads
- Put `@Cacheable` on the **service** methods, not on the controller. The caller must be a different bean, because self-invocation bypasses the Spring proxy.
- Cache **DTOs or immutable records**, never JPA entities. Build the DTO inside `@Transactional(readOnly = true)`. If the service currently returns entities, add a DTO and map to it. Keep the JSON response shape identical.
- List: if there are no params, use `key = "'all'"`. If there are paging/filter/sort params, cache the full list once under `'all'` and apply paging/filtering in memory (the data set is small and seeded). Keep the response format the same.
- By id: `@Cacheable(value = "permissionById", key = "#id")`. Do not cache "not found". Let the exception propagate (exceptions are not cached by default).
- Add `condition = "!@cacheBypass.isOn()"` to both `@Cacheable` annotations.
- Inside each cached method body, add a log line such as `log.info(">>> Loading permissions from DB")`. On a cache HIT this line will not appear.
- No `@CacheEvict` is needed, because there are no write endpoints. If you do find any code path that modifies permissions, add `@CacheEvict(cacheNames = {"permissions", "permissionById"}, allEntries = true)` to it and mention it in your summary.

### D. Cache bypass switch
`application.properties`:
```properties
# false = disable caching app-wide
app.cache.enabled=true
# allow per-request X-No-Cache header (dev only; false in prod)
app.cache.allow-bypass=true
```
Create `cache/CacheBypass.java`, a `@Component("cacheBypass")` with:
- `boolean isOn()`: gets the current request from `RequestContextHolder` and delegates to the method below. If there is no request, return `!enabled`.
- `boolean isOn(HttpServletRequest req)`: return `true` if `enabled == false`. Return `false` if `allow-bypass == false`. Otherwise return `true` when the header `X-No-Cache` equals `"true"` (case-insensitive).

### E. HIT/MISS tracking
- `cache/CacheStatus.java`: a static helper that appends a status (for example `permissions:HIT` or `permissionById:MISS`) to the request attribute `"cache.status"` through `RequestContextHolder`. If several caches are touched in one request, join the statuses with commas.
- `cache/TrackingCache.java`: implements `org.springframework.cache.Cache` and delegates EVERY method (`getName`, `getNativeCache`, `get(Object)`, `get(Object, Class)`, `get(Object, Callable)`, `retrieve(Object)`, `retrieve(Object, Supplier)`, `put`, `putIfAbsent`, `evict`, `evictIfPresent`, `clear`, `invalidate`). Mark the status in `get(Object)` (null result = MISS, otherwise HIT) and in `get(Object, Callable)` (loader invoked = MISS, otherwise HIT).
- `cache/TrackingCacheManager.java`: wraps a `CacheManager` and returns `TrackingCache` instances, memoized in a `ConcurrentHashMap`.
- `cache/CacheTrackingPostProcessor.java`: a `@Component @Profile("dev")` `BeanPostProcessor` that wraps every `CacheManager` bean (except one that is already a `TrackingCacheManager`) in a `TrackingCacheManager`.
- It must NOT touch `RedisTemplate`/`StringRedisTemplate` or the OTP logic.

### F. Request logging filter
`filter/TimingFilter.java`: a `@Component` that extends `OncePerRequestFilter` and injects `CacheBypass`.
- Measure time with `System.nanoTime()` around `chain.doFilter(...)`, and log in a `finally` block so errors are logged too.
- Cache column:
  - `BYPASS` if `cacheBypass.isOn(req)`
  - else the `cache.status` request attribute, if it is set
  - else `-` (the endpoint does not use the cache)
- Format: `{METHOD} {URI?query} | {status} | cache={cache} | {ms} ms`
- Skip `/swagger-ui/**`, `/v3/api-docs/**` and `/favicon.ico` in `shouldNotFilter`.

### G. Log to file
`application.properties`:
```properties
logging.file.name=logs/app.log
logging.logback.rollingpolicy.max-file-size=10MB
logging.logback.rollingpolicy.max-history=7
```
Add `logs/` and `*.log` to `.gitignore`.

### H. Swagger / OpenAPI (springdoc)
Set up Swagger UI if it is not already in the project (check `build.gradle` for `springdoc` first).

1. **Dependency**: pick the springdoc line that matches the Spring Boot version. A mismatch causes startup failure or a 404 on the Swagger UI.
   - Spring Boot 4.x → `org.springdoc:springdoc-openapi-starter-webmvc-ui:3.x` (latest 3.x)
   - Spring Boot 3.x → `org.springdoc:springdoc-openapi-starter-webmvc-ui:2.x` (latest 2.x)
   - Do NOT use the old `springdoc-openapi-ui` (1.x) artifact or SpringFox.
   ```gradle
   implementation 'org.springdoc:springdoc-openapi-starter-webmvc-ui:<matching version>'
   ```

2. **`config/OpenApiConfig.java`**:
   - An `OpenAPI` bean with the API title, a description and a version.
   - A JWT bearer security scheme named `bearerAuth` (`@SecurityScheme(type = HTTP, scheme = "bearer", bearerFormat = "JWT")`), applied globally so the **Authorize 🔒** button works. Check how the app's auth actually works (header name, `Bearer ` prefix) and match it.
   - An `OperationCustomizer` bean that adds an optional boolean **header** parameter `X-No-Cache` to every operation, with the description "true = bypass cache, read from DB (dev only)".

3. **Spring Security** (if present): permit unauthenticated access to `/swagger-ui.html`, `/swagger-ui/**` and `/v3/api-docs/**`. Also make sure `PasswordChangeRequiredFilter` and the JWT filter do not block these paths. Change nothing else in the security rules.

4. **`application.properties`**:
   ```properties
   springdoc.swagger-ui.display-request-duration=true
   springdoc.swagger-ui.path=/swagger-ui.html
   springdoc.api-docs.path=/v3/api-docs
   ```
   In production (or any non-dev profile), Swagger must be disabled:
   ```properties
   springdoc.swagger-ui.enabled=false
   springdoc.api-docs.enabled=false
   ```
   Put the enabled/disabled values in the right profile file (for example, enabled in `application-dev.properties` and disabled by default), and explain the setup in your summary.

5. Add `@Tag` / `@Operation(summary = ...)` to the permissions controller only (both endpoints). Do not annotate other controllers.

6. Verify:
   - `http://localhost:8080/swagger-ui.html` loads and lists `GET /api/v1/permissions` and `GET /api/v1/permissions/{id}`.
   - `http://localhost:8080/v3/api-docs` returns valid OpenAPI JSON.
   - The `X-No-Cache` header field and the Authorize button appear.
   - Swagger requests are NOT logged by `TimingFilter`.

## Postman testing support
I will test with Postman, so make sure that:
- `http://localhost:8080/v3/api-docs` can be imported into Postman (Import → paste URL) to generate a collection.
- The `X-No-Cache` header is in the spec, so the imported requests already include it as an optional header.
- Your summary includes a short "How to test in Postman" section:
  1. Import `/v3/api-docs` into Postman.
  2. Get a JWT (state which login endpoint to call and the body shape), then set it as a Bearer token on the collection.
  3. Call `GET /api/v1/permissions` twice: first a MISS, then a HIT.
  4. Call it again with header `X-No-Cache: true`: BYPASS.
  5. Repeat with `GET /api/v1/permissions/{id}`.
  6. Check the results in `logs/app.log` and compare them with Postman's response time.
### I. Profile
Make sure the `dev` profile can be activated (for example `spring.profiles.active=dev` in `application.properties`, or a separate `application-dev.properties` holding the dev-only settings such as `app.cache.allow-bypass=true`). In production, `app.cache.allow-bypass` must be `false`.

## Acceptance criteria
Run the app with the `dev` profile and call the endpoints. `logs/app.log` must show:
```
GET /api/v1/permissions      | 200 | cache=permissions:MISS    | 120 ms   (+ ">>> Loading permissions from DB")
GET /api/v1/permissions      | 200 | cache=permissions:HIT     | 2 ms     (no DB log line)
GET /api/v1/permissions      | 200 | cache=BYPASS              | 95 ms    (header X-No-Cache: true; DB log line appears)
GET /api/v1/permissions/3    | 200 | cache=permissionById:MISS | 40 ms
GET /api/v1/permissions/3    | 200 | cache=permissionById:HIT  | 1 ms
GET /api/v1/permissions/999  | 404 | cache=permissionById:MISS | 15 ms    (a second call is still a MISS: not-found is not cached)
GET /api/v1/hotels           | 200 | cache=-                   | 60 ms
```
Also check that:
- `./gradlew build` passes, and the existing tests still pass.
- The OTP send/verify flow still works (Redis is untouched).
- The JSON responses of both endpoints are unchanged.

## Deliverables
- A list of the files you created or changed.
- A short summary: what you found in Step 0, the cache key choices, and anything unexpected (for example, other code paths that modify permissions).
- No unrelated refactors.