# Thêm một entity CRUD mới

Hướng dẫn từng bước để thêm một entity có đủ create / update / delete / xem chi tiết / danh sách,
đúng theo khung `BaseCrudService` của dự án. Ví dụ xuyên suốt: entity **`Tag`**.

Mẫu thật để đối chiếu: `View` (đơn giản nhất), `RoomType` (có phạm vi theo hotel).

> English version: [en/AddCrudEntity.md](../en/AddCrudEntity.md)

---

## 0. Hiểu khung trong 1 phút

```
TagController ──gọi──► TagCrud            (interface: controller chỉ thấy cái này)
                           ▲ implements
                       TagService         (class: viết logic ở đây)
                           │ extends
                       BaseCrudService    (đã có sẵn create/update/delete/findById/findAll)
```

`BaseCrudService` đã viết sẵn luồng chạy của từng thao tác. Bạn **không viết lại** `create`, `update`…
mà chỉ điền vào các "lỗ" (hook) mà luồng đó gọi:

```
create  : validateCreate → toEntity → save → afterCreate → toWriteResponse
update  : getEntity → validateUpdate → updateEntity → save → afterUpdate → toWriteResponse
delete  : getEntity → validateDelete → beforeDelete → delete → afterDelete
findById: getEntity → validateRead → toReadResponse
findAll : findAll(pageable) → toReadResponse
```

Có sẵn, **không cần tự làm**:
- `@Transactional` cho 5 thao tác trên (lỗi ném ra giữa chừng thì cả thao tác bị rollback).
- Lỗi 404 khi không tìm thấy id.
- `createdAt / createdBy / updatedAt / updatedBy` (do entity cha tự điền).
- Format JSON lỗi (do `Global_exception` xử lý).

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

- `extends BaseAuditEntity`: có cả ngày tạo và ngày sửa. Nếu entity chỉ cần ngày tạo thì dùng `BaseCreatedEntity`.
- **Không** tự khai báo `createdAt`, `updatedAt`, và **không** viết `@PrePersist` / `@PreUpdate`.
- Dùng `@Getter @Setter`, **không** dùng `@Data` nếu entity có quan hệ hai chiều (hashCode sẽ lặp vô hạn).
- Bảng được tạo tự động (`ddl-auto=update`), không cần viết SQL tạo bảng.

## 2. Repository

`repository/TagRepository.java`

```java
@Repository
public interface TagRepository extends JpaRepository<Tag, Long> {
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
```

## 3. DTO

| File | Dùng cho |
|---|---|
| `domain/request/Tag/ReqTagDTO.java` | body của create và update (thêm `@NotBlank`… để validate) |
| `domain/response/Tag/ResTagDTO.java` | dữ liệu trả về |

Create và update giống nhau thì dùng chung một DTO. Khác nhau thì tách `ReqCreateTagDTO` / `ReqUpdateTagDTO`.

## 4. Interface `TagCrud`

`service/crud/TagCrud.java`: liệt kê những gì controller được gọi.

```java
public interface TagCrud extends CrudService<Long, ReqTagDTO, ReqTagDTO, ResTagDTO, ResTagDTO> {
    // Chỉ thêm hàm NGOÀI CRUD (search, getAll, bulk...). Chỉ chữ ký, không có thân hàm.
    List<ResTagDTO> search(String keyword);
}
```

Thứ tự tham số generic của `CrudService<ID, C, U, W, R>`:

| | Nghĩa | Ví dụ |
|---|---|---|
| `ID` | kiểu khóa chính | `Long` |
| `C` | DTO tạo mới | `ReqTagDTO` |
| `U` | DTO cập nhật | `ReqTagDTO` |
| `W` | response sau create/update | `ResTagDTO` |
| `R` | response khi đọc | `ResTagDTO` |

## 5. Service: nơi viết logic

`service/TagService.java`

```java
@Service
public class TagService
        extends BaseCrudService<Tag, Long, ReqTagDTO, ReqTagDTO, ResTagDTO, ResTagDTO>
        implements TagCrud {

    private final TagRepository tagRepository;

    public TagService(TagRepository tagRepository) {
        super(tagRepository);                 // bắt buộc: đưa repository cho lớp cha
        this.tagRepository = tagRepository;   // giữ bản có kiểu cụ thể để gọi query riêng
    }

    // ===== Bắt buộc: 4 hàm mapping =====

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

    // ===== Tùy chọn: chỉ override hook nào cần =====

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

    // ===== Hàm ngoài CRUD: tự thêm @Transactional =====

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

### Muốn làm gì thì override hook nào

| Muốn làm | Hook |
|---|---|
| Kiểm tra dữ liệu trước khi tạo | `validateCreate(req)` |
| Kiểm tra trước khi sửa (cần entity cũ) | `validateUpdate(entity, req)` |
| Chặn xóa khi còn dữ liệu liên quan | `validateDelete(entity)` |
| Kiểm tra quyền xem | `validateRead(entity)` |
| Dọn media / gỡ quan hệ trước khi xóa | `beforeDelete(entity)` |
| Làm thêm việc sau khi lưu | `afterCreate` / `afterUpdate` / `afterDelete` |
| Đổi câu 404, query có fetch, giới hạn theo hotel | `getEntity(id)` |
| Lọc danh sách (theo hotel, theo user…) | override `findAll(pageable)` |

### Quy tắc
1. **Báo lỗi bằng cách `throw`**, không trả `null` và không trả mã lỗi. Dùng exception trong `error/exception/`:

   | Exception | HTTP |
   |---|---|
   | `BadRequestException` | 400 |
   | `UnauthorizedException` | 401 |
   | `ForbiddenException` | 403 |
   | `ResourceNotFoundException` | 404 |
   | `ConflictException` | 409 |

   **Không** dùng các class cũ `NotFound`, `Confict`, `ExceptionMessageArrayList`.
   Muốn báo nhiều lỗi cùng lúc thì truyền `List<String>` vào constructor.
2. **Không** set `createdAt/By`, `updatedAt/By` trong `toEntity` / `updateEntity`.
3. Dữ liệu thuộc về một hotel: lấy hotel từ người đang đăng nhập (`CurrentUserHotel`), **không bao giờ lấy từ request**.
   Override `getEntity` để query theo `id` **và** `hotelId`, nên hotel khác sẽ nhận 404. Xem `RoomTypeService.getEntity`.
4. `after*` chạy **trước khi commit**. Việc chỉ được làm sau khi commit (gửi email, gọi API ngoài)
   phải đăng ký `TransactionSynchronization`.

## 6. Controller

`controller/TagController.java`

```java
@RestController
@RequestMapping("/api/v1")
public class TagController {
    private final TagCrud tagService;   // inject INTERFACE, không inject TagService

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

- Controller **chỉ** nhận request, gọi service, trả response. Không viết logic nghiệp vụ ở đây.
- `@ApiMessage` là message trong JSON trả về (response được bọc thành `RestResponse`).
- `@Valid` để chạy validate trên DTO.

## 7. Permission

Thêm 4 quyền vào `seedPermissions()` trong `component/StartupRunner.java`:

```java
Map.entry("TAG_CREATE", "TAG"),
Map.entry("TAG_READ",   "TAG"),
Map.entry("TAG_UPDATE", "TAG"),
Map.entry("TAG_DELETE", "TAG"),
```

- `ROLE_ADMIN` **tự động** nhận mọi quyền khi app khởi động.
- Role khác (owner, staff, customer) muốn có quyền thì thêm tên quyền vào `ownerPermissions` / `staffPermissions` / `customerPermissions` trong cùng file.
- Nếu team còn dùng `Hotel.sql` làm seed thì thêm vào đó nữa.

## 8. Test

Thêm `src/test/java/com/Mini_OTA/rebuild/services/Crud/TagCrudTest.java`, mẫu là `ViewCrudTest`:

```java
@Tag("mysql")                                   // bắt buộc: test cần DB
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

- `CrudFixture` đã có sẵn user `admin`, `managerA`, `managerB`, `customer` và các helper `get / post / put / delete / assertStatus / assertError / count`.
- Đặt tên dữ liệu test bằng `uname(...)` (có tiền tố `CRUDIT_`). Thêm câu `DELETE` cho bảng mới vào `purgeAll()` để dọn dữ liệu sau mỗi lần chạy.
- Nên có ít nhất: tạo thành công, tạo trùng (409), sửa id không tồn tại (404), không có quyền (403), xóa thành công.

Chạy test:

```bash
./gradlew test --tests "*TagCrudTest"   # cần MySQL + .env
./gradlew test -PunitOnly               # test không cần DB (CI chạy cái này)
```

---

## Checklist trước khi tạo PR

- [ ] Entity `extends BaseAuditEntity` / `BaseCreatedEntity`, không tự khai báo trường audit
- [ ] Repository `extends JpaRepository<Tag, Long>`
- [ ] DTO request (có validate) và response
- [ ] `TagCrud extends CrudService<...>`, chỉ thêm hàm ngoài CRUD
- [ ] `TagService extends BaseCrudService<...> implements TagCrud`, gọi `super(repository)`
- [ ] Đủ 4 hàm mapping: `toEntity`, `updateEntity`, `toWriteResponse`, `toReadResponse`
- [ ] Lỗi dùng exception trong `error/exception/`, không dùng class cũ
- [ ] Hàm ngoài CRUD có `@Transactional`
- [ ] Controller inject `TagCrud`, có `@PreAuthorize` và `@ApiMessage`
- [ ] Permission đã thêm vào `StartupRunner`
- [ ] Test `TagCrudTest` có `@Tag("mysql")` và chạy pass

## Lỗi hay gặp

| Triệu chứng | Nguyên nhân |
|---|---|
| Lỗi `No qualifying bean of type TagCrud` | Quên `@Service` hoặc quên `implements TagCrud` |
| `createdBy` bị `null` | Entity chưa `extends BaseAuditEntity` |
| Lỗi 500 thay vì 400/409 | Ném `RuntimeException` / `Exception` thường thay vì exception trong `error/exception/` |
| Lỗi 403 dù là admin | Quên thêm permission vào `StartupRunner`, hoặc chưa khởi động lại app |
| Dữ liệu không rollback khi lỗi | Hàm ngoài CRUD thiếu `@Transactional` |
| Lỗi `LazyInitializationException` | Map DTO ngoài transaction. Map trong service, hoặc override `getEntity` dùng query `join fetch` |
| `StackOverflowError` khi log / so sánh | Dùng `@Data` trên entity có quan hệ hai chiều |
