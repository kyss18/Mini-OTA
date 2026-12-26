---
name: implement-feature
description: >
  Implement a backend feature in the Mini-OTA Spring Boot codebase from a
  written spec file. Trigger this whenever the user points at a feature spec
  markdown under docs/modules/<Module>/<Feature>.md (or pastes its content) and
  says something like "do the requirement", "implement this", "do the require",
  or "làm theo file này". The spec file is the source of truth for WHAT to
  build; this skill defines HOW to build it so it matches project architecture,
  conventions, security, and database rules.
metadata:
  type: project
---

# Skill: implement-feature

## When to use

Use this skill when the user references a **feature spec markdown file** (the
"Feature Implementation Guide" / "requirement" files that live in
`docs/modules/<Module>/`) and asks you to implement it. Typical trigger
phrases: "do the requirement", "do the require", "implement this file",
"làm feature này".

If no spec file is named but the user describes a feature, ask them to write it
into `docs/modules/<Module>/<Feature>.md` first (that is the workflow), or
proceed only if the description is already complete.

## Inputs

1. **The spec file** — `docs/modules/<Module>/<Feature>.md`. Read it in full.
   It may contain: Context / Module / Goal, Logic Steps, API Requirements
   (endpoint, request DTO, response shape), Authorization rules, and a Tests
   section. Sections are inconsistent between files — extract intent, don't
   expect a fixed template.
2. **The architecture docs** (always read these before writing code):
   - `docs/modules/architecture/Convention.md` — project structure, layer
     responsibilities, naming, DI, transactions, DTO patterns, known
     inconsistencies.
   - `docs/modules/architecture/Security.md` — JWT resource server, the
     `User ↔ Role ↔ Permission` RBAC model, `@PreAuthorize` patterns,
     `AuthorizeUtil`, `JwtUtils`.
   - `docs/modules/architecture/Database.md` — entities, relationships, join
     tables, nullability, money/date types, cascade rules.
   - `docs/api/<Entity>Controller.md` — existing endpoint documentation for the
     touched controller, if present.

   > Note: some spec files cite these as `docs/architecture/*.md`; the real
   > path is `docs/modules/architecture/*.md`.

## Procedure

### 1. Understand before touching anything

- Read the spec file and the four architecture docs above.
- Read the existing code for the feature's module. For module `X` that is
  usually:
  - `controller/<X>/XController.java` (nesting is inconsistent — it may be
    flat at `controller/`, one level deep, or in a same-named subfolder)
  - `service/XService.java`
  - `repository/XRepository.java`
  - `domain/X.java` (entities live flat in `domain/`)
  - related `domain/request/<X>/` and `domain/response/<X>/` DTOs
  - relevant security classes (`util/JwtUtils`, `util/AuthorizeUtil`,
    `config/CustomJwtAuthenticationConverter`)
- If the spec says the controller method "already exists" / "I already have",
  find it and implement against it. **Do not create a duplicate endpoint.**

### 2. Plan the change

Identify the minimum set of files to add or edit across the layers:

| Layer | Package | Notes |
|---|---|---|
| Controller | `controller/<X>/` | HTTP only: `@RequestMapping`, verb mapping, `@PreAuthorize`, `@Valid @RequestBody`, `@ApiMessage`, return `ResponseEntity`. No business logic, no try/catch. |
| Service | `service/XService.java` | All business logic, validation, ownership/level checks, cross-entity work, entity↔DTO mapping (manual, field-by-field). |
| Repository | `repository/XRepository.java` | Spring Data JPA only. Reuse an existing method first; else add the minimum `@Query` JPQL (named params, `JOIN FETCH` to avoid N+1). Never native SQL unless unavoidable. Never touch the dead `ProvincesRepository` / `RoomTypeReopository`. |
| Request DTO | `domain/request/<X>/` | Match sibling naming: `Req<Verb><Noun>DTO` **or** `<Verb><Noun>Request` — whichever the folder already uses. Bean Validation annotations with `message = "..."`. |
| Response DTO | `domain/response/<X>/` | Match sibling naming: `Res<Noun>DTo` / `Res<Noun>` **or** `<Noun>ResponseDto`. Reuse an existing response DTO if one fits. |

### 3. Implement, following the real conventions

- **Do not construct `RestResponse` for success cases** — `FormatResponse`
  wraps it globally. Set the message via `@ApiMessage("...")`.
- **Errors**: throw the existing domain exceptions from `domain/` —
  `NotFound` (404), `Confict` (409, spelling is intentional), `Forbidden`
  (403), `ExceptMessage` (checked, 400). `Global_exception` maps them. Do not
  add a new exception type or a per-feature handler.
- **Auth**: coarse check is `@PreAuthorize("hasAuthority('CODE')")` /
  `hasAnyAuthority('CODE_OWN','CODE_ALL')` with raw permission-code strings on
  the controller method. "own vs hotel vs all" branching goes in the service
  via `AuthorizeUtil.check_role_all("CODE")`. Get the caller via
  `JwtUtils.getIdUserLogin()` / `JwtUtils.getCurrentUserLogin()` — never add a
  `Principal`/`Authentication` controller parameter.
- If the spec says "skip the authorize check in the controller because the
  filter already does it", still keep any `@PreAuthorize` that is already on
  the existing method; do the record-level check in the service.
- **Role hierarchy** (when the spec mentions levels): smaller `Role.level`
  number = higher privilege. Use the `Role`/`Permission` graph to compute
  hierarchy.
- **DI**: constructor injection with `final` fields. No field `@Autowired` on
  new classes.
- **Transactions**: if the new service method writes across more than one
  repository, add `@Transactional` and match that class's existing import
  (`jakarta.transaction.Transactional` in most classes).
- **Mapping**: hand-written, field-by-field, inside the service method. No
  mapper library.
- **Money** = `BigDecimal`. **Dates** — follow Database.md per field.
- Match the surrounding file's style, including its existing method-naming
  quirks (`fetch_id`, `create_user`, `update_own`). Do not "fix" unrelated
  naming, `System.out.println` logging, or other listed inconsistencies.
- **No comments.** Never write comments in this project: no `//`, `/* */`,
  Javadoc, or comments in SQL, config or test files. Use clear names instead.
  Explanations go in `docs/` or the final report.
- Never leak `password` / `refreshToken` — prefer a response DTO allowlist
  over returning the raw `User` entity.

### 4. Constraints (from every spec's "Constraints" section)

Do **not**: modify unrelated modules, refactor unrelated code, create a new
authorization system, replace the RBAC system, use legacy/deprecated
mechanisms where a newer one exists, change existing API paths unless
required, add unnecessary dependencies, or duplicate existing logic.

### 5. Tests

If the spec has a Tests section (unit or integration), write them to match the
project's existing test style and make them runnable with the current setup.
Cover at least the cases the spec lists.

### 6. Report back

Summarize: files added/changed (as `path:line` links), the endpoint(s), the
permission code(s) used, and how to exercise it. Call out anything in the spec
that was ambiguous or that you had to decide.

## Definition of done

- [ ] Spec file + 4 architecture docs read
- [ ] Existing module code read; no duplicate endpoint created
- [ ] Change stays within the feature's module folders
- [ ] Uses existing envelope (`FormatResponse` + `@ApiMessage`), exceptions,
      `@PreAuthorize` + `AuthorizeUtil`, `JwtUtils`
- [ ] DTO names match sibling files in the feature folder
- [ ] No comments written in code, SQL, config or test files
- [ ] No `password` / `refreshToken` exposure
- [ ] Tests from the spec written and runnable
- [ ] Report delivered with file links and how to test
