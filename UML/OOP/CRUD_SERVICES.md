# Nghiệp vụ CRUD của 9 service: chuẩn bị refactor sang `BaseCrudService`

Tài liệu tổng hợp nghiệp vụ CRUD **hiện tại** của 9 service có thể kế thừa
`BaseCrudService<E, ID, C, U, W, R>`, kèm cách map từng bước vào hook. Mọi thông tin
lấy từ code đang chạy (`src/main/java/com/Mini_OTA/rebuild/service/`). Tài liệu này
không đề xuất đổi API.

Diagram đi kèm: [Audit.drawio](Audit.drawio), trang **CRUD Service (Generic)**.

---

## 0. Tổng quan

| # | Service | Generic `<E, ID, C, U, W, R>` | Cover | Độ khó |
|---|---|---|---|---|
| 1 | RoomTypeService | `RoomType, Long, ReqRoomTypeDTO, ReqRoomTypeDTO, ResRoomTypeDTO, ResRoomTypeDTO` | 4/5 | Thấp |
| 2 | RoleService | `Role, Long, RoleCreateRequest, RoleUpdateRequest, Role, Role` | 3/5 | Trung bình (lock) |
| 3 | DiscountService | `Discounts, Long, ReqCreateDiscountDTO, ReqUpdateDiscountDTO, ResDiscountDTO, ResDiscountDTO` | 4/5 | Trung bình |
| 4 | UserService | `User, Long, ReqCreateUserDTO, ReqUpdateUserDTO, ResUser, ResUser` | 4/5 | Cao |
| 5 | HotelService | `Hotel, Long, ReqCreateHotelDTO, ReqUpdateHotelDTO, Hotel, ResHotelDTo` | 3/5 | Cao |
| 6 | RoomService | `Room, Long, ReqRoomDTO, ReqRoomDTO, ResRoomDTO, ResRoomDetailDTO` | 3/5 | Cao |
| 7 | ReviewService | `Review, Long, CreateReviewRequest, UpdateReviewRequest, Review, Review` | 3/5 | Thấp |
| 8 | AmenityService | `Amenities, Long, ReqCreateAmenityDTO, ReqUpdateAmenityDTO, Amenities, Amenities` | 2/5 | Thấp |
| 9 | ViewService | `View, Long, ReqCreateViewDTO, ReqUpdateViewDTO, View, View` | 2/5 | Thấp |

W/R là **entity** ở Role, Hotel (W), Review, Amenity và View để giữ nguyên JSON hiện tại.
Cover = số method trong (create, update, delete, findById, findAll) dùng thẳng được
từ class cha.

### Quy ước hook (từ `BaseCrudService`)

```
create : validateCreate(C) → toEntity(C) → save → afterCreate(E) → toWriteResponse(E)
update : getEntity(id) → validateUpdate(E, U) → updateEntity(E, U) → save → afterUpdate(E) → toWriteResponse(E)
delete : getEntity(id) → validateDelete(E) → repository.delete(E) → afterDelete(E)
read   : getEntity(id) → validateRead(E) → toReadResponse(E)
```

### Điểm chung cần chú ý khi chuyển

1. **`getEntity(id)` cần override ở hầu hết service.** Bản mặc định gọi `findById` và
   ném 404 `"Resource not found"`. Code hiện tại thì:
   - dùng query riêng (`findByIdAndHotelId`, `findDetail`, `findRoleById`…) để lọc theo hotel hoặc fetch quan hệ;
   - có message riêng (`"Room type not found"`, `"This discount is not exist"`…);
   - có chỗ trả **400** thay vì 404 khi không tìm thấy, vì đang ném `ExceptMessage`: Hotel `getById`, Room `fetch_id`, User `fetch_id`/`delete`/`update`, View `update`/`delete`.
     Muốn giữ nguyên status thì `getEntity` phải ném `BadRequestException`.
2. **Chưa có hook `beforeDelete`.** Room, Hotel, RoomType, Amenity và View đều phải dọn
   dữ liệu liên quan **trước** `repository.delete` (gỡ quan hệ, xóa media, xóa phòng).
   Có 2 cách: thêm hook `beforeDelete(E)` vào `BaseCrudService`, hoặc override cả `delete()`.
3. **Hook không giữ được trạng thái "trước khi sửa"** (ví dụ `passwordChanged`,
   `priceChanged`). Có 2 cách: hoặc `afterUpdate` luôn chạy phần đó (evict cache,
   tính lại giá), hoặc override cả `update()`.
4. **Không có `throws` trong hook.** `ExceptMessage` (checked) và `IOException` phải đổi
   sang exception unchecked (`BadRequestException`, `UncheckedIOException`…).
5. **`findAll(Pageable)` của class cha không service nào dùng thẳng được.** Để dùng được
   thì cần `ResPaginate<R>` + `Specification` + hook `restrictSpec`. Nếu không, mỗi
   service giữ method list riêng.

---

## 1. RoomTypeService ⭐ (nên làm đầu tiên)

**Phạm vi:** loại phòng thuộc 1 hotel. Manager CRUD loại phòng của **hotel mình**:
`hotelId` lấy từ user đang đăng nhập (`CurrentUserHotel`), không bao giờ lấy từ request.
Loại phòng của hotel khác thì trả **404**, để không lộ dữ liệu.

| Endpoint | Method hiện tại | Sau refactor |
|---|---|---|
| `POST /api/manager/room-types` | `create(ReqRoomTypeDTO)` | `create` (kế thừa) |
| `PUT /api/manager/room-types/{id}` | `update(id, ReqRoomTypeDTO)` | `update` (kế thừa) |
| `DELETE /api/manager/room-types/{id}` | `delete(id)` | `delete` (kế thừa) |
| `GET /api/manager/room-types/{id}` | `getMineById(id)` | `findById` (kế thừa) |
| `GET /api/manager/room-types` | `getMine()` | Giữ riêng (List theo hotel) |
| `GET /api/v1/hotels/{id}/room-types` | `getByHotel(hotelId, checkIn, checkOut)` | Giữ riêng (công khai) |
| `GET /api/v1/room-types/{id}` | `getDetail(id, checkIn, checkOut)` | Giữ riêng (công khai) |

**Nghiệp vụ**
- **Create**
  - Tên loại phòng phải duy nhất trong hotel, không phân biệt hoa thường; trùng thì **409**.
  - `amenityIds` chỉ nhận tiện nghi có scope `ROOM`; id lạ hoặc sai scope thì **400** và liệt kê id.
  - Boolean null được coi là `false`.
  - Hotel được gán bằng `getReferenceById(hotelId)`.
- **Update:** PUT thay toàn bộ (cả tập amenities). Tên trùng với loại phòng khác thì **409**.
  Giá nằm ở Room nên update không đụng `averagePrice`.
- **Delete**
  - Còn phòng hoặc còn booking thì **409**, gom **danh sách lỗi** (`Confict(List)`). Không cascade.
  - Xóa được thì dọn media thumbnail (`MediaOwnerType.ROOM_TYPE`).
- **Read:** map qua `roomService.toRoomTypeDTOs(...)`.

**Map hook**

| Hook | Nội dung |
|---|---|
| `getEntity(id)` (override) | `findByIdAndHotelId(id, currentHotelId)`, không thấy thì 404 `"Room type not found"` |
| `validateCreate` | Kiểm tra tên trùng (`existsByHotelIdAndNameIgnoreCase`) |
| `toEntity` | Set hotel ref + `applyFields` + `resolveRoomAmenities` |
| `validateUpdate` | Kiểm tra tên trùng (`...AndIdNot`) |
| `updateEntity` | `applyFields` + `resolveRoomAmenities` |
| `validateDelete` | Đếm phòng và booking, gom lỗi thành 409 dạng list |
| `beforeDelete` / `afterDelete` | `mediaService.deleteAllOfOwner(ROOM_TYPE, id)` |
| `toWriteResponse` / `toReadResponse` | `toDTO(roomType)` |

---

## 2. RoleService

**Phạm vi:** quản lý role theo **level**: số nhỏ hơn thì quyền cao hơn. Người gọi chỉ
thao tác được role có level **lớn hơn** level của chính mình.

| Endpoint | Method hiện tại | Sau refactor |
|---|---|---|
| `POST /api/v1/roles` | `create(RoleCreateRequest)` | `create` |
| `PATCH /api/v1/roles/{roleId}` | `update_role(req, id)` | `update` |
| `GET /api/v1/roles/{roleId}` | `fetch_role(id)` | `findById` |
| `DELETE /api/v1/roles/{roleId}` | `delete_role(id)` | **Override cả `delete()`** (thứ tự lock) |
| `GET /api/v1/roles` | `get_all_role()` | Giữ riêng (List, lọc theo level) |
| `PUT /api/v1/roles/default` | `set_default_role(roleId)` | Giữ riêng |
| `PUT /api/v1/roles/{roleId}/permissions` | `replace_role_permission(req, id)` | Giữ riêng |

**Nghiệp vụ**
- **Create**
  - Tên role trùng thì **400** (đang dùng `ExceptMessage`, không phải 409).
  - Level của người gọi `>=` level của request thì **403**.
  - `permissionIds` rỗng thì **400**; có id không tồn tại thì **404** `"Permission not found"`.
- **Update** (PATCH, cập nhật một phần)
  - Level người gọi `>=` level hiện tại của role thì **403**.
  - Level mới `<=` level người gọi thì **403**.
  - Chỉ set những field khác null: `level`, `description`, `active`.
- **Delete** (`@Transactional`, có lock `FOR UPDATE`)
  1. Lock role mặc định **trước**, sau đó mới lock role cần xóa. Thứ tự này phải khớp `set_default_role` và `UserService.create_user`.
  2. Level người gọi `>=` level role thì **403**.
  3. Role đang là mặc định thì **409**. Chưa cấu hình role mặc định thì **409**.
  4. Role mặc định có quyền cao hơn role bị xóa, hoặc có permission mà role bị xóa không có, thì **409**.
  5. Chuyển toàn bộ user của role sang role mặc định, `tokenVersion+1` (thu hồi token của họ), xóa role, rồi evict cache auth của các user đó và của role.
- **Read:** `findRoleById` (fetch kèm permissions); không thấy thì 404.

**Map hook**

| Hook | Nội dung |
|---|---|
| `getEntity(id)` (override) | `findRoleById(id)`, không thấy thì 404 `"Role not found"` |
| `validateCreate` | Tên trùng, so level, permissions rỗng hoặc không tồn tại |
| `toEntity` | Set tên, permissions, description, level |
| `validateUpdate` | So level hiện tại và level mới |
| `updateEntity` | Set các field khác null |
| `delete()` (override) | Giữ nguyên logic, vì `getEntity` của class cha lock sai thứ tự |

**⚠️ Lưu ý:** `update_role` hiện **không có** `@Transactional`; chuyển sang class cha thì sẽ có.

---

## 3. DiscountService

**Phạm vi:** discount thuộc 1 hotel. **Admin** là người có `hotelId == 0` (hotel hệ thống).
**Owner/staff** chỉ thấy và sửa discount của hotel mình.

| Endpoint | Method hiện tại | Sau refactor |
|---|---|---|
| `POST /api/v1/discounts` | `create(req)` | `create` |
| `PUT /api/v1/discounts/{id}` | `update(id, req)` | `update` |
| `DELETE /api/v1/discounts/{id}` | `delete(id)` | `delete` |
| `GET /api/v1/discounts/{id}` | `fetch_id(id)` | `findById` |
| `GET /api/v1/discounts` | `fetch_all(spec, pageable, hotelIdFilter)` | Giữ riêng, hoặc `findAll` + `restrictSpec` |

**Nghiệp vụ**
- **Create**
  - Admin phải gửi `hotelId` khác 0 và hotel đó phải tồn tại.
  - Owner/staff: `hotelId` trong body bị **bỏ qua**, luôn tạo cho hotel của mình.
  - Validate gom lỗi (`ExceptionMessageArrayList(errors, alwaysArray=true)`, **400**):
    - tên bắt buộc, tối đa 50 ký tự;
    - `discountUnit` bắt buộc; `discountValue` phải nằm trong (0, 100) nếu là `PERCENT`, `> 0` nếu là `FIXED_AMOUNT`;
    - `startDate` và `endDate` bắt buộc, `start <= end`; khi tạo thì `endDate` không được ở quá khứ;
    - `roomIds` bắt buộc (`[]` = áp dụng mọi phòng); mỗi phòng phải thuộc hotel.
  - `active` null thì mặc định `true`.
- **Update**
  - Không tìm thấy thì **404**. Discount của hotel khác (mà người gọi không phải admin) thì **403**.
  - Validate như create, nhưng không chặn `endDate` quá khứ, và `active` là **bắt buộc**.
  - Không đổi được hotel. Discount cũ không có hotel thì chỉ được xóa, không sửa được.
  - Hiện đang set tay `updatedAt` và `updatedBy`, vì `@PreUpdate` không chạy khi chỉ đổi danh sách phòng.
- **Delete**
  - 404 hoặc 403 giống update.
  - Gỡ FK khỏi `booking_rooms` và `booking_room_discounts` (booking cũ đã lưu snapshot), rồi xóa.
- **Read:** discount của hotel khác (người gọi không phải admin) thì **404** (không phải 403).

**Map hook**

| Hook | Nội dung |
|---|---|
| `getEntity(id)` (override) | `findById`, không thấy thì 404 `"This discount is not exist"` |
| `validateRead` | Khác hotel và không phải admin thì **404** |
| `validateCreate` | Xác định hotel, `validateFields`, `resolveRooms`, gom lỗi thành 400 |
| `toEntity` | Set các field; `active` mặc định `true` |
| `validateUpdate` | Khác hotel thì **403**; `validateFields`; `active` bắt buộc |
| `updateEntity` | Set các field và thay danh sách phòng |
| `validateDelete` | Khác hotel thì **403** |
| `beforeDelete` | `detachFromBookingRooms`, `detachFromBookingRoomDiscounts` |
| `restrictSpec` (nếu dùng `findAll` chung) | Owner/staff bị ép lọc theo hotel mình; admin lọc theo `hotelIdFilter`; sort `startDate desc, id desc` |

**⚠️ Lưu ý**
- `validateCreate` cần `hotel` và `rooms` đã resolve, `toEntity` cũng cần chúng. Để không query 2 lần, có thể override cả `create()`.
- Đoạn set tay `updatedBy` đang dùng `orElse("")`, còn `BaseAuditEntity` dùng `"SYSTEM"`.

---

## 4. UserService

**Phạm vi:** CRUD user; tạo user cũng là đăng ký công khai (`POST /users`). Phần auth
(token, logout, tìm theo email) không phải CRUD, nên giữ nguyên.

| Endpoint | Method hiện tại | Sau refactor |
|---|---|---|
| `POST /api/v1/users` | `create_user(ReqCreateUserDTO)` | `create` |
| `PUT /api/v1/users/me/oauth`, `/users/me/password` | `update(ReqUpdateUserDTO)` (id nằm trong body) | `update(req.getId(), req)` |
| `GET /api/v1/admin/users/{userId}` | `fetch_id(id)` | `findById` |
| `DELETE /api/v1/admin/users/{id}` | `delete(id)` | `delete` |
| `GET /api/v1/users` | `fetch_all(spec, pageable)` | Giữ riêng, hoặc `findAll` chung |
| `GET /api/v1/admin/users` | `searchUsers(req, pageable)` | Giữ riêng |
| `PUT /api/v1/users/me/local` | `update_own(ReqUpdateMeLocal)` | Giữ riêng |
| `PUT /api/v1/admin/users/{userId}` | `update_All(userId, ReqUpdateAllLocalDTO)` | Giữ riêng |
| `POST /api/v1/users/password-change-requirement` | `require_password_change(req)` | Giữ riêng |

**Nghiệp vụ**
- **Create**
  - Email đã tồn tại thì **400** (`ExceptMessage`).
  - Role luôn là role **mặc định** do server chọn, có lock `FOR UPDATE`. Chưa có role mặc định thì lỗi trước khi ghi bất cứ gì.
  - Password được hash bằng `passwordEncoder`.
  - Có `hotelId` thì phải có quyền `USER_CREATE` (nếu không thì **403**); `hotelId == 0` thì **400**; hotel không tồn tại thì **400**.
  - Response `ResUser` đầy đủ: id, email, tên, sđt, username, audit, `hotelId`, `roleId`, `roleName`.
- **Update** (`update`)
  - Chỉ chính chủ (id lấy từ JWT) hoặc người có `USER_UPDATE_ALL`; còn lại thì **403**.
  - Password trống thì giữ nguyên. Password khác cũ thì hash lại, `tokenVersion+1`, và evict cache auth.
  - Set email, fullName, phone, username.
  - Response **không có** `hotelId`, `roleId`, `roleName`.
- **Delete:** không tìm thấy thì **400** `"Id isn't exist"`. Xóa xong thì evict cache auth.
- **Read:** map ra `ResUser` đầy đủ; không tìm thấy thì **400**.

**Map hook**

| Hook | Nội dung |
|---|---|
| `getEntity(id)` (override) | Không thấy thì `BadRequestException("Id isn't exist")`, giữ status 400 |
| `validateCreate` | Email trùng, quyền gán hotel, `hotelId == 0` |
| `toEntity` | Hash password, role mặc định (lock), hotel |
| `validateUpdate` | Chính chủ hoặc có `USER_UPDATE_ALL` |
| `updateEntity` | Set field; đổi password thì `incrementTokenVersion()` |
| `afterUpdate` | `authCacheService.evictUser(id)` (luôn evict, hoặc override `update()` để chỉ evict khi đổi password) |
| `afterDelete` | `authCacheService.evictUser(id)` |
| `toWriteResponse` / `toReadResponse` | `toResUser(user)`, gộp 3 đoạn map đang lặp |

**⚠️ Lưu ý**
- Dùng chung `toResUser` thì response của update sẽ **có thêm** `hotelId`, `roleId`, `roleName`.
- Nếu muốn giữ đúng hành vi "chỉ evict khi đổi password" thì phải override cả `update()`.

---

## 5. HotelService

**Phạm vi:** tạo hotel chỉ dành cho admin (`HOTEL_CREATE`). Sửa hoặc xóa thì cần
`HOTEL_*_ALL`, hoặc người gọi phải thuộc chính hotel đó. Mọi thay đổi được đồng bộ sang
Elasticsearch **sau khi commit** (qua event).

| Endpoint | Method hiện tại | Sau refactor |
|---|---|---|
| `POST /api/v1/hotels` | `create(ReqCreateHotelDTO)` | `create` |
| `PUT /api/v1/hotels` | `update_hotel(ReqUpdateHotelDTO)` (id nằm trong body) | `update(req.getId(), req)` |
| `GET /api/v1/hotels/{id}` | `getById(id)` | `findById` |
| `DELETE /api/v1/hotels/{id}` | `delete_hotel(id)` | `delete`, hoặc override (cần dọn trước) |
| `GET /api/v1/hotels` | `getAll(spec, pageable)` | Giữ riêng, hoặc `findAll` + `restrictSpec` |
| `GET /api/v1/hotels/nearby` | `getNearby(...)` | Giữ riêng |

**Nghiệp vụ**
- **Create**
  - Ward không tồn tại thì **400**.
  - `address` = `address + ", " + ward + ", " + province`.
  - Không gán user nào vào hotel.
  - Publish `HotelsDocuments` để index ES sau commit.
- **Update**
  - Hotel và ward không tồn tại thì **404**, gom **cả 2 lỗi** trong 1 response.
  - Không có `HOTEL_UPDATE_ALL` và không thuộc hotel thì **403**.
  - `image` null thì giữ ảnh cũ.
  - Publish event re-index.
- **Delete**
  - Không thấy thì 404. Không có quyền thì 403. Hotel còn booking thì **409**.
  - Dọn theo thứ tự: media của từng phòng, media của từng loại phòng, media của hotel, **xóa phòng trước loại phòng** (`roomService.deleteRoomsOfHotel`), rồi mới xóa hotel.
  - Publish `HotelDeletedEvent`.
- **Read:** map `ResHotelDTo`, gồm rooms (public), amenities đã sort, `averagePrice`. Không thấy thì **400**.
- **List:** luôn loại hotel hệ thống (id 0). Owner/staff chỉ thấy hotel của mình.

**Map hook**

| Hook | Nội dung |
|---|---|
| `getEntity(id)` (override) | Không thấy thì giữ status hiện tại (400 khi đọc, 404 khi sửa/xóa) |
| `validateCreate` | Ward tồn tại |
| `toEntity` | Build address, set ward, tọa độ, ảnh |
| `afterCreate` / `afterUpdate` | `eventPublisher.publishEvent(HotelsDocuments.from(hotel))` (listener chạy sau commit) |
| `validateUpdate` | Ward tồn tại + quyền |
| `updateEntity` | Set field, giữ ảnh nếu null |
| `validateDelete` | Quyền + còn booking thì 409 |
| `beforeDelete` | Dọn media, xóa phòng |
| `afterDelete` | Publish `HotelDeletedEvent` |
| `toReadResponse` | Map `ResHotelDTo` |

**⚠️ Lưu ý**
- Method hiện tại có `throws IOException`, nhưng thân hàm không còn gọi IO (code upload file đã comment). Có thể bỏ.
- Update hiện báo gộp "hotel + ward không tồn tại". Sau refactor, `getEntity` báo hotel trước, nên lỗi tách làm 2 lần.

---

## 6. RoomService

**Phạm vi:** phòng vật lý của hotel. Manager CRUD phòng của hotel mình; phòng của hotel
khác thì **404**. Ràng buộc luôn đúng: `room.hotel = roomType.hotel`.
`Hotel.averagePrice = AVG(Room.price)`, được tính lại khi tạo, đổi giá hoặc xóa phòng.

| Endpoint | Method hiện tại | Sau refactor |
|---|---|---|
| `POST /api/manager/rooms` | `create(ReqRoomDTO)` | `create` |
| `PUT /api/manager/rooms/{id}` | `update(id, ReqRoomDTO)` | `update` |
| `GET /api/v1/rooms/{id}` | `fetch_id(id)` | `findById` (R = `ResRoomDetailDTO`) |
| `GET /api/manager/rooms/{id}` | `getMineById(id)` | Giữ riêng (ResRoomDTO, lọc hotel) |
| `DELETE /api/manager/rooms/{id}` | `delete(id, cascade)` | Giữ riêng (thêm tham số `cascade`) |
| `POST /api/manager/rooms/bulk` | `createBulk(req)` | Giữ riêng |
| `PATCH /api/manager/rooms/{id}/status` | `updateStatus(id, req)` | Giữ riêng |
| `GET /api/manager/rooms`, `/v1/rooms/me`, `/v1/hotel/{id}/rooms` | `getMine`, `show_available_room`, `get_rooms_from_hotel` | Giữ riêng |

**Nghiệp vụ**
- **Create**
  - `roomTypeId` phải thuộc hotel của manager; không thì **404**.
  - `viewIds` có id lạ thì **400**.
  - Số phòng trùng trong hotel thì **409**.
  - `status` null thì mặc định `AVAILABLE`. Hotel lấy từ `roomType.hotel`.
  - Danh sách ảnh tạo các `RoomImage`.
  - Lưu xong thì tính lại `averagePrice`.
- **Update** (PUT thay toàn bộ)
  - Phòng phải thuộc hotel; không thì 404. Loại phòng mới phải cùng hotel; không thì 404.
  - Số phòng trùng thì 409. `status` null thì giữ nguyên. Hotel của phòng không bao giờ đổi.
  - Thay toàn bộ views và ảnh (orphanRemoval xóa ảnh cũ).
  - Chỉ tính lại `averagePrice` khi **giá đổi** (so bằng `compareTo`).
- **Delete**
  - Còn đêm đã giữ từ hôm nay trở đi thì **409**.
  - Còn lịch sử booking thì **409** (gợi ý chuyển sang `MAINTENANCE` thay vì xóa).
  - `cascade=false` và panorama đang bị hotspot ngoài trỏ tới thì **409**, kèm danh sách.
  - Xóa media, xóa phòng, `flush`, rồi tính lại `averagePrice`.
- **Read (công khai):** chi tiết phòng, cờ `wishlisted` (chỉ khi có token), discount tags,
  các khoảng ngày không trống. Không thấy thì **400**.

**Map hook**

| Hook | Nội dung |
|---|---|
| `validateCreate` | Loại phòng thuộc hotel, views hợp lệ, số phòng trùng |
| `toEntity` | Set field, status mặc định, ảnh |
| `afterCreate` | `recalculateAveragePrice(hotelId)` |
| `validateUpdate` | Phòng thuộc hotel (hoặc override `getEntity`), loại phòng, số phòng trùng |
| `updateEntity` | Set field, thay views và ảnh |
| `afterUpdate` | `recalculateAveragePrice`, **luôn chạy** vì hook không biết giá có đổi hay không |
| `getEntity(id)` (cho read) | `findDetail(id)`, không thấy thì 400 |
| `toWriteResponse` | `toRoomDTO(room)` |
| `toReadResponse` | `toRoomDetailDTO` + wishlist + discount + lịch |

**⚠️ Lưu ý:** `getEntity` dùng chung cho cả update (cần lọc theo hotel, 404) và read
(công khai, `findDetail`, 400). Vì vậy kiểm tra quyền phải nằm ở `validateUpdate`
thay vì trong `getEntity`.

---

## 7. ReviewService

**Phạm vi:** review cho hotel hoặc phòng. User lấy từ JWT.

| Endpoint | Method hiện tại | Sau refactor |
|---|---|---|
| `PATCH /api/v1/reviews/{id}` | `update(id, req)` | `update` |
| `DELETE /api/v1/reviews/{id}` | `delete_review(id)` | `delete` |
| `GET /api/v1/reviews/{id}` | `fetch_review(id)` | `findById` |
| `POST /api/v1/hotels/{hotel_id}/reviews` | `create_hotel_review(req, hotelId)` | Giữ riêng (cần thêm id) |
| `POST /api/v1/rooms/{room_id}/reviews` | `create_room_review(req, roomId)` | Giữ riêng |
| `GET /api/v1/hotels/{hotelId}/reviews`, `/rooms/{roomId}/reviews` | `getHotelReview`, `getRoomReview` | Giữ riêng |

**Nghiệp vụ**
- **Create:** hotel hoặc phòng không tồn tại thì **404**. Set comment, rating, user = người đang login.
- **Update** (PATCH)
  - Chỉ chủ review được sửa; người khác thì **403**.
  - Chỉ set những field khác null (`comment`, `rating`).
- **Delete:** chủ review hoặc admin được xóa; còn lại thì **403**.
- **Read:** không thấy thì 404.

**Map hook**

| Hook | Nội dung |
|---|---|
| `getEntity(id)` (override) | Message `"Review not found"` |
| `validateUpdate` | Chủ review |
| `updateEntity` | Set comment và rating khác null |
| `validateDelete` | Chủ review hoặc admin |

**⚠️ Bug có sẵn**
- `update` so sánh `review.getUser().getId() != user_id`, tức là so **tham chiếu** `Long`. Với id > 127 thì chủ review cũng bị 403. Phải dùng `Objects.equals`.
- Không method nào có `@Transactional`. Chuyển sang class cha thì tự có.

---

## 8. AmenityService

**Phạm vi:** tiện nghi có scope `HOTEL` hoặc `ROOM`. Chỉ ADMIN được CRUD. Tên được trim
và **duy nhất trong cùng scope**, không phân biệt hoa thường.

| Endpoint | Method hiện tại | Sau refactor |
|---|---|---|
| `POST /api/v1/amenity` | `create(ReqCreateAmenityDTO)` | `create` |
| `PUT /api/v1/amenity` | `update(ReqUpdateAmenityDTO)` (id nằm trong body) | `update(req.getId(), req)` |
| `DELETE /api/v1/amenity/{id}` | `delete(id)` trả `Map` | Giữ riêng (`deleteAndDetach`) |
| `GET /api/v1/amenity` | `get_all(scope)` | Giữ riêng (List, lọc theo scope) |
| `POST /api/v1/amenity_list` | `create(List)` | Giữ riêng |
| `PUT /api/manager/hotel/amenities` | `setHotelAmenities(req)` | Giữ riêng |

**Nghiệp vụ**
- **Create:** trim tên và icon; `scope` null thì mặc định `ROOM`; tên trùng trong scope thì **409**.
- **Update**
  - Fetch kèm quan hệ (`findDetail`). Không thấy thì 404.
  - `scope` null thì giữ scope cũ. Đổi scope khi tiện nghi **đang được gán** thì **409**.
  - Tên trùng với tiện nghi khác thì **409**.
- **Delete:** gỡ khỏi mọi loại phòng và hotel, rồi xóa. Trả về `{roomTypeIds, hotelIds}`.
- **Bulk create:** bỏ qua phần tử rỗng, trùng trong danh sách, hoặc đã tồn tại. Không báo lỗi.

**Map hook**

| Hook | Nội dung |
|---|---|
| `getEntity(id)` (override) | `findDetail(id)`, 404 `"Amenity not exist"` |
| `validateCreate` | Trùng tên trong scope |
| `toEntity` | Trim, scope mặc định |
| `validateUpdate` | Đổi scope khi đang dùng, trùng tên |
| `updateEntity` | Set name, icon, scope |

---

## 9. ViewService

**Phạm vi:** hướng nhìn của phòng (biển, núi…).

| Endpoint | Method hiện tại | Sau refactor |
|---|---|---|
| `POST /api/v1/view` | `create(ReqCreateViewDTO)` | `create` |
| `PUT /api/v1/view` | `update(ReqUpdateViewDTO)` (id nằm trong body) | `update(req.getId(), req)` |
| `DELETE /api/v1/view/{id}` | `delete(id)` trả `List<Long>` | Giữ riêng (`deleteAndDetach`) |
| `GET /api/v1/view` | `getAll()` | Giữ riêng (List) |
| `POST /api/v1/viewlist` | `create_list(list)` | Giữ riêng |

**Nghiệp vụ**
- **Create:** trùng cặp (name, icon) thì ném `Exception` chung chung.
- **Update:** không thấy thì **400** (`ExceptMessage`). Không kiểm tra trùng tên.
- **Delete:** gỡ view khỏi mọi phòng, rồi xóa. Trả về danh sách id phòng bị gỡ.

**Map hook**

| Hook | Nội dung |
|---|---|
| `getEntity(id)` (override) | Không thấy thì `BadRequestException("This view isn't exist")` |
| `validateCreate` | Trùng (name, icon) thì `ConflictException` |
| `toEntity` / `updateEntity` | Set name, icon |

**⚠️ Bug có sẵn**
- `create` ném `new Exception(...)`, nên status trả về phụ thuộc handler chung. Nên đổi thành `ConflictException` (409).
- `create_list` tính `check_exist` nhưng **không dùng**, nên vẫn tạo bản trùng.
- `update` không kiểm tra trùng.

---

## 10. Tóm tắt thay đổi hành vi cần báo FE

| Service | Thay đổi nếu dùng mặc định của class cha | Cách giữ hành vi cũ |
|---|---|---|
| Nhiều service | 404 `"Resource not found"` thay cho message hoặc status riêng | Override `getEntity` |
| User | Response update có thêm `hotelId`, `roleId`, `roleName` | Dùng 2 hàm map riêng |
| User | Evict cache cả khi không đổi password | Override `update()` |
| Room | `averagePrice` tính lại mỗi lần update | Override `update()` |
| Hotel | Lỗi "hotel + ward không tồn tại" tách làm 2 lần | Kiểm tra ward trong `getEntity` override |
| Role | Lock sai thứ tự khi xóa | Override `delete()` (bắt buộc) |
| View | Tạo trùng trả 409 thay vì lỗi chung | Đây là sửa bug, nên giữ |
| Review | Chủ review id > 127 không còn bị 403 | Đây là sửa bug, nên giữ |
