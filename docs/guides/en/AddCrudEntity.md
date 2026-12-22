# Adding a new CRUD entity

Step-by-step guide for adding an entity with full create / update / delete / get-by-id / list,
following the project's `BaseCrudService` framework. Running example: entity **`Tag`**.

Real code to compare against: `View` (simplest), `RoomType` (scoped to a hotel).

> Vietnamese version: [vi/AddCrudEntity.md](../vi/AddCrudEntity.md)

---

## 0. The framework in one minute

```
TagController ──calls──► TagCrud          (interface: the only thing the controller sees)
                            ▲ implements
                        TagService        (class: your logic goes here)
                            │ extends
                        BaseCrudService   (already has create/update/delete/findById/findAll)
```

`BaseCrudService` already implements the flow of each operation. You **do not rewrite**
`create`, `update`, … You only fill in the hooks that flow calls:

```
create  : validateCreate → toEntity → save → afterCreate → toWriteResponse
update  : getEntity → validateUpdate → updateEntity → save → afterUpdate → toWriteResponse
delete  : getEntity → validateDelete → beforeDelete → delete → afterDelete
findById: getEntity → validateRead → toReadResponse
findAll : findAll(pageable) → toReadResponse
```

Already provided, **you don't need to do it yourself**:
- `@Transactional` on the 5 operations above (an exception thrown midway rolls the whole operation back).
- 404 when the id is not found.
- `createdAt / createdBy / updatedAt / updatedBy` (filled in by the parent entity).
- The JSON error format (handled by `Global_exception`).

---

## 1. Entity

`src/main/java/com/Mini_OTA/rebuild/domain/Tag.java`

```java
@Entity
@Table(name = "tags")
@Getter
@Setter
public class Tag extends BaseAuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;
}
```

- `extends BaseAuditEntity` gives both created and updated fields. If the entity only needs the created fields, use `BaseCreatedEntity`.
- **Do not** declare `createdAt` / `updatedAt` yourself, and **do not** write `@PrePersist` / `@PreUpdate`.
- Use `@Getter @Setter`, **not** `@Data`, when the entity has a bidirectional relation (hashCode would recurse forever).
- The table is created automatically (`ddl-auto=update`); no SQL needed.

## 2. Repository

`repository/TagRepository.java`

```java
@Repository
public interface TagRepository extends JpaRepository<Tag, Long> {
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
```

## 3. DTOs

| File | Used for |
|---|---|
| `domain/request/Tag/ReqTagDTO.java` | create and update body (add `@NotBlank`, … for validation) |
| `domain/response/Tag/ResTagDTO.java` | returned data |

If create and update take the same fields, share one DTO. Otherwise split into `ReqCreateTagDTO` / `ReqUpdateTagDTO`.

## 4. The `TagCrud` interface

`service/crud/TagCrud.java` lists what the controller is allowed to call.

```java
public interface TagCrud extends CrudService<Long, ReqTagDTO, ReqTagDTO, ResTagDTO, ResTagDTO> {
    // Only add NON-CRUD methods (search, getAll, bulk...). Signatures only, no bodies.
    List<ResTagDTO> search(String keyword);
}
```

Generic parameters of `CrudService<ID, C, U, W, R>`:

| | Meaning | Example |
|---|---|---|
| `ID` | primary key type | `Long` |
| `C` | create request DTO | `ReqTagDTO` |
| `U` | update request DTO | `ReqTagDTO` |
| `W` | response after create/update | `ResTagDTO` |
| `R` | response when reading | `ResTagDTO` |

## 5. Service: where the logic goes

`service/TagService.java`

```java
@Service
public class TagService
        extends BaseCrudService<Tag, Long, ReqTagDTO, ReqTagDTO, ResTagDTO, ResTagDTO>
        implements TagCrud {

    private final TagRepository tagRepository;

    public TagService(TagRepository tagRepository) {
        super(tagRepository);                 // required: hand the repository to the parent
        this.tagRepository = tagRepository;   // keep the typed one for custom queries
    }

    // ===== Required: 4 mapping methods =====

    @Override
    protected Tag toEntity(ReqTagDTO req) {
        Tag tag = new Tag();
        tag.setName(req.getName());
        return tag;
    }

    @Override
    protected void updateEntity(Tag tag, ReqTagDTO req) {
        tag.setName(req.getName());
    }

    @Override
    protected ResTagDTO toWriteResponse(Tag tag) {
        return toDTO(tag);
    }

    @Override
    protected ResTagDTO toReadResponse(Tag tag) {
        return toDTO(tag);
    }

    // ===== Optional: override only the hooks you need =====

    @Override
    protected void validateCreate(ReqTagDTO req) {
        if (tagRepository.existsByNameIgnoreCase(req.getName())) {
            throw new ConflictException("Tag already exists");
        }
    }

    @Override
    protected void validateUpdate(Tag tag, ReqTagDTO req) {
        if (tagRepository.existsByNameIgnoreCaseAndIdNot(req.getName(), tag.getId())) {
            throw new ConflictException("Tag already exists");
        }
    }

    // ===== Non-CRUD methods: add @Transactional yourself =====

    @Override
    @Transactional(readOnly = true)
    public List<ResTagDTO> search(String keyword) {
        return tagRepository.findByNameContainingIgnoreCase(keyword)
                .stream().map(this::toDTO).toList();
    }

    private ResTagDTO toDTO(Tag tag) {
        ResTagDTO dto = new ResTagDTO();
        dto.setId(tag.getId());
        dto.setName(tag.getName());
        return dto;
    }
}
```

### Which hook to override

| You want to | Hook |
|---|---|
| Validate input before creating | `validateCreate(req)` |
| Validate before updating (needs the old entity) | `validateUpdate(entity, req)` |
| Block delete while related data exists | `validateDelete(entity)` |
| Check read access | `validateRead(entity)` |
| Clean up media / detach relations before delete | `beforeDelete(entity)` |
| Do extra work after saving | `afterCreate` / `afterUpdate` / `afterDelete` |
| Change the 404 message, use a fetch query, scope by hotel | `getEntity(id)` |
| Filter the list (by hotel, by user, …) | override `findAll(pageable)` |

### Rules
1. **Report errors by `throw`ing**: don't return `null` or error codes. Use the exceptions in `error/exception/`:

   | Exception | HTTP |
   |---|---|
   | `BadRequestException` | 400 |
   | `UnauthorizedException` | 401 |
   | `ForbiddenException` | 403 |
   | `ResourceNotFoundException` | 404 |
   | `ConflictException` | 409 |

   **Do not** use the legacy classes `NotFound`, `Confict`, `ExceptionMessageArrayList`.
   To report several errors at once, pass a `List<String>` to the constructor.
2. **Do not** set `createdAt/By`, `updatedAt/By` in `toEntity` / `updateEntity`.
3. For data that belongs to a hotel, take the hotel from the logged-in user (`CurrentUserHotel`), **never from the request**.
   Override `getEntity` to query by `id` **and** `hotelId`, so another hotel's record returns 404. See `RoomTypeService.getEntity`.
4. `after*` hooks run **before commit**. Work that must only happen after commit (sending email, calling an external API)
   has to register a `TransactionSynchronization`.

## 6. Controller

`controller/TagController.java`

```java
@RestController
@RequestMapping("/api/v1")
public class TagController {
    private final TagCrud tagService;   // inject the INTERFACE, not TagService

    public TagController(TagCrud tagService) {
        this.tagService = tagService;
    }

    @PostMapping("/tags")
    @PreAuthorize("hasAuthority('TAG_CREATE')")
    @ApiMessage("Create tag")
    public ResponseEntity<ResTagDTO> create(@Valid @RequestBody ReqTagDTO req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tagService.create(req));
    }

    @PutMapping("/tags/{id}")
    @PreAuthorize("hasAuthority('TAG_UPDATE')")
    @ApiMessage("Update tag")
    public ResponseEntity<ResTagDTO> update(@PathVariable Long id, @Valid @RequestBody ReqTagDTO req) {
        return ResponseEntity.ok(tagService.update(id, req));
    }

    @DeleteMapping("/tags/{id}")
    @PreAuthorize("hasAuthority('TAG_DELETE')")
    @ApiMessage("Delete tag")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        tagService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/tags/{id}")
    @ApiMessage("Get tag")
    public ResponseEntity<ResTagDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(tagService.findById(id));
    }

    @GetMapping("/tags")
    @ApiMessage("List tags")
    public ResponseEntity<Page<ResTagDTO>> findAll(Pageable pageable) {
        return ResponseEntity.ok(tagService.findAll(pageable));
    }
}
```

- The controller **only** receives the request, calls the service and returns the response. No business logic here.
- `@ApiMessage` sets the message in the returned JSON (responses are wrapped in `RestResponse`).
- `@Valid` runs the DTO's validation.

## 7. Permissions

Add the 4 permissions to `seedPermissions()` in `component/StartupRunner.java`:

```java
Map.entry("TAG_CREATE", "TAG"),
Map.entry("TAG_READ",   "TAG"),
Map.entry("TAG_UPDATE", "TAG"),
Map.entry("TAG_DELETE", "TAG"),
```

- `ROLE_ADMIN` gets every permission **automatically** at startup.
- For other roles (owner, staff, customer), add the permission names to `ownerPermissions` / `staffPermissions` / `customerPermissions` in the same file.
- If the team still seeds from `Hotel.sql`, add them there too.

## 8. Tests

Add `src/test/java/com/Mini_OTA/rebuild/services/Crud/TagCrudTest.java`, modelled on `ViewCrudTest`:

```java
@Tag("mysql")                                   // required: the test needs a DB
class TagCrudTest extends CrudFixture {
    private static final String URL = "/api/v1/tags";

    @Test
    void TAG_01_create_valid_succeeds() throws Exception {
        Resp r = post(URL, admin, Map.of("name", uname("Tag")));
        assertStatus(201, r);
        assertEquals(uname("Tag"), r.data().get("name").asText());
    }

    @Test
    void TAG_02_create_duplicate_returns409() throws Exception {
        post(URL, admin, Map.of("name", uname("Dup")));
        Resp r = post(URL, admin, Map.of("name", uname("Dup")));
        assertError(409, "Tag already exists", r);
    }
}
```

- `CrudFixture` already provides the users `admin`, `managerA`, `managerB`, `customer` and the helpers `get / post / put / delete / assertStatus / assertError / count`.
- Name test data with `uname(...)` (it adds the `CRUDIT_` prefix). Add a `DELETE` for the new table to `purgeAll()` so each run cleans up after itself.
- Cover at least: create succeeds, duplicate create (409), update an unknown id (404), no permission (403), delete succeeds.

Run the tests:

```bash
./gradlew test --tests "*TagCrudTest"   # needs MySQL + .env
./gradlew test -PunitOnly               # tests that need no DB (what CI runs)
```

---

## Checklist before opening a PR

- [ ] Entity `extends BaseAuditEntity` / `BaseCreatedEntity`, no hand-written audit fields
- [ ] Repository `extends JpaRepository<Tag, Long>`
- [ ] Request DTO (with validation) and response DTO
- [ ] `TagCrud extends CrudService<...>`, only non-CRUD methods added
- [ ] `TagService extends BaseCrudService<...> implements TagCrud`, calls `super(repository)`
- [ ] All 4 mapping methods: `toEntity`, `updateEntity`, `toWriteResponse`, `toReadResponse`
- [ ] Errors use the exceptions in `error/exception/`, not the legacy classes
- [ ] Non-CRUD methods have `@Transactional`
- [ ] Controller injects `TagCrud`, has `@PreAuthorize` and `@ApiMessage`
- [ ] Permissions added to `StartupRunner`
- [ ] `TagCrudTest` has `@Tag("mysql")` and passes

## Common mistakes

| Symptom | Cause |
|---|---|
| `No qualifying bean of type TagCrud` | Missing `@Service` or missing `implements TagCrud` |
| `createdBy` is `null` | Entity does not `extend BaseAuditEntity` |
| 500 instead of 400/409 | Threw a plain `RuntimeException` / `Exception` instead of one from `error/exception/` |
| 403 even as admin | Permission not added to `StartupRunner`, or the app was not restarted |
| No rollback on error | Non-CRUD method is missing `@Transactional` |
| `LazyInitializationException` | DTO mapped outside the transaction. Map inside the service, or override `getEntity` with a `join fetch` query |
| `StackOverflowError` when logging / comparing | `@Data` on an entity with a bidirectional relation |
