# Development notes

This page covers seeding, tests and the Docker image. For first-time setup, see the [README](../README.md).

## What happens on startup

`component/StartupRunner.java` runs on every startup. It only adds rows that are missing:

- Every permission used by `@PreAuthorize` across the controllers.
- The roles `ROLE_ADMIN` (all permissions) and `ROLE_OWNER`, a default role for new users, and the "system" hotel (id 0) that admins belong to.
- **Seed accounts, only if configured in `.env`:**
  - `SEED_ADMIN_EMAIL` / `SEED_ADMIN_PASSWORD` creates an admin with `ROLE_ADMIN`.
  - `SEED_OWNER_EMAIL` / `SEED_OWNER_PASSWORD` creates a hotel owner with `ROLE_OWNER`.
  - If a pair is empty, that account is skipped and a warning is logged. No default credentials exist in code.
- Reference data (provinces, wards, hotels, rooms) from `src/main/resources/seed/`.

`APP_SEED_RESET=true` **deletes all** hotels, rooms, room types, amenities, views, wards and provinces and re-seeds them from `seed/hotels-rooms.json`. Turn it on for one start, then set it back to `false`.

### Dev-only endpoints

Controllers in `controller/dev/` exist only with the `dev` profile and are public under `/api/v1/dev/**`. Examples:

| Endpoint | Purpose |
|---|---|
| `POST /api/v1/dev/seed-provinces-wards` | Inserts any missing Vietnam and US provinces/wards |
| `POST /api/v1/dev/hotels/seed` | Seeds sample hotels |
| `POST /api/v1/dev/hotels/index/rebuild` | Rebuilds the Elasticsearch hotel index |
| `POST /api/v1/dev/users/owner` | Creates an owner account |

See Swagger for the full list. **Never** enable the `dev` profile in production: these endpoints, Swagger and the `X-No-Cache` header are open there.

## Tests and CI

```bash
./gradlew test -PunitOnly   # unit tests only; no DB/Redis/.env needed (what CI runs)
./gradlew test              # everything, including @Tag("mysql") tests that boot the app
                            # (need local MySQL, Redis, Elasticsearch and a filled .env)
```

GitHub Actions (`.github/workflows/ci.yml`) builds and runs the unit tests on pushes to `khoa` and on pull requests. A new test that starts the Spring context (`@SpringBootTest`) or a container (Testcontainers) must carry `@Tag("mysql")` or extend a fixture that does. Otherwise CI tries to run it without a database.

## Docker image

```bash
docker build -t mini-ota .
docker run --rm -p 127.0.0.1:8080:8080 --env-file .env mini-ota
```

The multi-stage `Dockerfile` builds the boot jar with JDK 17 and runs it on a JRE 17 Alpine image as a non-root user. Inside a container, `localhost` points to the container itself. Point `DB_URL`, `REDIS_HOST` and `ELASTICSEARCH_URIS` at hosts the container can reach (for example `host.docker.internal` on Docker Desktop).

## Useful properties

| Property | Default | Notes |
|---|---|---|
| `spring.profiles.active` | `dev` | Enables Swagger, dev endpoints and the cache-bypass header |
| `spring.jpa.hibernate.ddl-auto` | `update` | The schema is created and updated automatically |
| `spring.data.web.pageable.one-indexed-parameters` | `true` | `page` starts at **1** |
| `app.cache.enabled` | `true` | Turns caching on or off for the whole app |
| `logging.file.name` | `logs/app.log` | Holds only the per-request timing line |
