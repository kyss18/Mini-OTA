# Prompt: Viết test cho 9 CRUD service của MiniOTA

## Vai trò và mục tiêu

Bạn là senior Java engineer làm việc trong project MiniOTA (Spring Boot, Spring Data JPA, MySQL, Spring Security + JWT).
Hãy viết test tự động cho 9 service: RoomType, Role, Discount, User, Hotel, Room, Review, Amenity, View.

Test này là lưới an toàn cho việc refactor sang `BaseCrudService`. Test phải chốt **hành vi hiện tại**, để sau refactor chạy lại là biết có vỡ gì không.

## Quy tắc bắt buộc

1. Đọc code thật trước khi viết: service, controller, DTO, repository, exception handler, security config, test có sẵn. Không đoán tên class, method, field hay endpoint.
2. **Không sửa code production.** Nếu thấy bug thì ghi vào báo cáo.
3. Dùng lại thư viện, base class và cấu hình test có sẵn. Cần thêm dependency thì hỏi trước.
4. Nếu code khác với bảng dưới đây thì **không tự chỉnh expected cho xanh**. Ghi vào báo cáo: ID, tài liệu nói gì, code làm gì.
5. Tên test bắt đầu bằng ID, ví dụ `RT_03_create_duplicateName_returns409`.
6. Mỗi test độc lập, tự tạo dữ liệu, không phụ thuộc thứ tự chạy. Xóa `SecurityContextHolder` sau mỗi test.
7. Test lỗi phải kiểm tra cả status, message (nếu bảng có ghi) và việc database không bị thay đổi.
8. Ngày tháng tính tương đối theo hôm nay, không ghi cứng.
9. Không dùng database thật hay dữ liệu production.

## Loại test

- **Test qua API (MockMvc) + database test**: mặc định cho mọi case, vì test ở mức API không phải sửa khi đổi tên method lúc refactor.
- **Database cùng loại với production (MySQL)**: bắt buộc cho case về lock, deadlock, unique constraint, foreign key.
- **Unit test (Mockito)**: chỉ dùng cho `BaseCrudService` và kiểm tra thứ tự gọi.
- Elasticsearch, storage và media bên ngoài: mock, rồi verify lời gọi.

## Thứ tự làm việc

1. Đọc code, liệt kê ngắn gọn: cách cấu hình test, file sẽ tạo, điểm khác giữa code và tài liệu. **Dừng lại chờ xác nhận.**
2. Viết test cho RoomType trước, chạy, báo kết quả.
3. Làm tiếp: Amenity, View, Review, Discount, Role, User, Room, Hotel.
4. Phần `BASE-*` và `GUARD-*` chỉ viết khi `BaseCrudService` đã tồn tại.
5. Chạy toàn bộ trên code hiện tại (trước refactor) và báo cáo.

Ký hiệu:
- `[!]`: dễ vỡ khi refactor, ưu tiên viết trước.
- `[BUG]`: sẽ fail trên code cũ vì bug có sẵn. Gắn `@Disabled("BUG: ...")` cho tới khi sửa.

---

## 1. RoomTypeService

Endpoint: `/api/manager/room-types`

| ID | Case | Kỳ vọng |
|---|---|---|
| RT-01 | Tạo hợp lệ | Thành công, hotel là hotel của manager |
| RT-02 | Body cố gửi `hotelId` khác | Bị bỏ qua |
| RT-03 | Trùng tên cùng hotel | 409 |
| RT-04 | Trùng tên khác hoa thường | 409 |
| RT-05 | Trùng tên nhưng khác hotel | Thành công |
| RT-06 | `amenityIds` có id lạ | 400, liệt kê id |
| RT-07 | `amenityIds` có tiện nghi scope `HOTEL` | 400, liệt kê id |
| RT-08 | Boolean null | Lưu `false` |
| RT-09 | Sửa, đổi amenities | Thay toàn bộ tập amenities |
| RT-10 | Sửa, giữ nguyên tên của chính nó | Thành công |
| RT-11 | Sửa thành tên của loại phòng khác | 409 |
| RT-12 | Sửa | `averagePrice` không đổi |
| RT-13 [!] | Đọc/sửa/xóa loại phòng của hotel khác | 404 `"Room type not found"` |
| RT-14 | Đọc/sửa/xóa id không tồn tại | 404 `"Room type not found"` |
| RT-15 | Xóa khi còn phòng | 409, không xóa |
| RT-16 | Xóa khi còn booking | 409, không xóa |
| RT-17 [!] | Xóa khi còn cả phòng và booking | 409, danh sách có đủ 2 lỗi |
| RT-18 | Xóa hợp lệ | Xóa được, thumbnail được dọn |
| RT-19 | List của manager | Chỉ có loại phòng của hotel mình |

## 2. RoleService

Endpoint: `/api/v1/roles`. Level nhỏ hơn thì quyền cao hơn. Giả sử người gọi có level 2.

| ID | Case | Kỳ vọng |
|---|---|---|
| RO-01 | Tạo role level 3 | Thành công |
| RO-02 | Tạo role level 2 | 403 |
| RO-03 | Tạo role level 1 | 403 |
| RO-04 [!] | Trùng tên | 400, không phải 409 |
| RO-05 | `permissionIds` rỗng | 400 |
| RO-06 | Có permission không tồn tại | 404 `"Permission not found"` |
| RO-07 | Sửa role level 3, chỉ gửi `description` | `level`, `active` giữ nguyên |
| RO-08 | Sửa role level 2 hoặc 1 | 403 |
| RO-09 | Sửa role level 3 thành level 2 hoặc 1 | 403 |
| RO-10 | Sửa role level 3 thành level 4 | Thành công |
| RO-11 | Đọc role hợp lệ | Có kèm permissions |
| RO-12 | Đọc/sửa id không tồn tại | 404 `"Role not found"` |
| RO-13 | Xóa role level bằng hoặc quyền cao hơn | 403 |
| RO-14 | Xóa role mặc định | 409 |
| RO-15 | Xóa khi chưa cấu hình role mặc định | 409 |
| RO-16 | Role mặc định có quyền cao hơn role bị xóa | 409 |
| RO-17 | Role mặc định có permission mà role bị xóa không có | 409 |
| RO-18 | Xóa hợp lệ, role có user | User chuyển sang role mặc định, `tokenVersion+1`, evict cache user và role |
| RO-19 | Xóa hợp lệ, role không có user | Thành công |
| RO-20 [!] | Thứ tự lock khi xóa | Lock role mặc định trước, role cần xóa sau |
| RO-21 [!] | Xóa role và `set_default_role` chạy đồng thời | Không deadlock, dữ liệu nhất quán |
| RO-22 | List | Lọc đúng theo level người gọi |

## 3. DiscountService

Endpoint: `/api/v1/discounts`. Admin là người có `hotelId == 0`.

| ID | Case | Kỳ vọng |
|---|---|---|
| DC-01 | Admin tạo với `hotelId` hợp lệ | Thành công |
| DC-02 | Admin không gửi `hotelId`, hoặc gửi 0 | Lỗi, không tạo (lấy status từ code) |
| DC-03 | Admin gửi hotel không tồn tại | Lỗi, không tạo (lấy status từ code) |
| DC-04 | Owner gửi `hotelId` của hotel khác | Vẫn tạo cho hotel của mình |
| DC-05 | Tên trống | 400 |
| DC-06 | Tên 50 / 51 ký tự | Thành công / 400 |
| DC-07 | Thiếu `discountUnit` | 400 |
| DC-08 | `PERCENT` = 0, 100, -1 | 400 |
| DC-09 | `PERCENT` = 1, 99 | Thành công |
| DC-10 | `FIXED_AMOUNT` = 0, -1 | 400 |
| DC-11 | `FIXED_AMOUNT` = 150 | Thành công |
| DC-12 | Thiếu `startDate` hoặc `endDate` | 400 |
| DC-13 | `start > end` | 400 |
| DC-14 | `start = end` | Thành công |
| DC-15 | Tạo với `endDate` hôm qua / hôm nay | 400 / thành công |
| DC-16 | `roomIds` null | 400 |
| DC-17 | `roomIds = []` | Thành công, áp dụng mọi phòng |
| DC-18 | Có phòng của hotel khác | 400 |
| DC-19 [!] | Sai nhiều field cùng lúc | 400, mảng chứa đủ lỗi |
| DC-20 [!] | Chỉ sai 1 field | 400, vẫn trả dạng mảng |
| DC-21 | Tạo với `active` null | Lưu `true` |
| DC-22 | Sửa với `active` null | 400 |
| DC-23 | Sửa với `endDate` quá khứ | Thành công |
| DC-24 | Sửa, gửi `hotelId` khác | Hotel không đổi |
| DC-25 | Sửa discount cũ không có hotel | Bị từ chối (lấy status từ code) |
| DC-26 | Xóa discount cũ không có hotel (người có quyền) | Thành công |
| DC-27 [!] | Owner sửa/xóa discount của hotel khác | 403 |
| DC-28 [!] | Owner đọc discount của hotel khác | 404 |
| DC-29 | Admin đọc/sửa/xóa discount hotel bất kỳ | Thành công |
| DC-30 | Id không tồn tại | 404 `"This discount is not exist"` |
| DC-31 [!] | Sửa, chỉ đổi danh sách phòng | `updatedAt`, `updatedBy` vẫn được cập nhật |
| DC-32 | Xóa discount đã dùng trong booking | FK được gỡ, snapshot booking cũ còn nguyên |
| DC-33 [!] | Owner xem list, gửi `hotelIdFilter` khác | Chỉ thấy hotel mình |
| DC-34 | Admin xem list | Lọc đúng `hotelIdFilter`, sort `startDate desc, id desc` |

## 4. UserService

Endpoint: `/api/v1/users`, `/api/v1/admin/users`

| ID | Case | Kỳ vọng |
|---|---|---|
| US-01 | Đăng ký hợp lệ | Password được hash, role mặc định, response không lộ password |
| US-02 [!] | Email đã tồn tại | 400 |
| US-03 | Body cố gửi role khác | Vẫn là role mặc định |
| US-04 | Chưa có role mặc định | Lỗi, không ghi gì |
| US-05 | Có `hotelId`, có quyền `USER_CREATE` | Thành công |
| US-06 | Có `hotelId`, không có quyền | 403 |
| US-07 | `hotelId = 0` (có quyền) | 400 |
| US-08 | `hotelId` không tồn tại (có quyền) | 400 |
| US-09 | Response khi tạo | Có `hotelId`, `roleId`, `roleName` |
| US-10 | Chính chủ sửa | Thành công |
| US-11 | Sửa user khác, không có `USER_UPDATE_ALL` | 403 |
| US-12 | Sửa user khác, có `USER_UPDATE_ALL` | Thành công |
| US-13 [!] | Sửa, password trống | Hash và `tokenVersion` giữ nguyên, không evict cache |
| US-14 | Sửa, password giống cũ | `tokenVersion` giữ nguyên |
| US-15 | Sửa, password mới | Hash mới, `tokenVersion+1`, evict cache, token cũ hết dùng được |
| US-16 [!] | Response khi sửa | Không có `hotelId`, `roleId`, `roleName` (kiểm tra JSON thật là thiếu key hay null) |
| US-17 | Đọc hợp lệ | `ResUser` đầy đủ |
| US-18 [!] | Đọc/sửa/xóa id không tồn tại | 400, không phải 404 |
| US-19 | Xóa hợp lệ | Xóa được, evict cache |

## 5. HotelService

Endpoint: `/api/v1/hotels`

| ID | Case | Kỳ vọng |
|---|---|---|
| HT-01 | Admin tạo hợp lệ | Thành công, `address` đã ghép ward và province |
| HT-02 | Tạo, không có `HOTEL_CREATE` | 403 |
| HT-03 | Tạo, ward không tồn tại | 400 |
| HT-04 | Tạo hợp lệ | Không user nào bị gán vào hotel |
| HT-05 | Tạo/sửa thành công | Elasticsearch được index sau commit |
| HT-06 [!] | Transaction rollback | Không gọi index Elasticsearch |
| HT-07 | Người thuộc hotel sửa | Thành công |
| HT-08 | Người ngoài sửa, không có `HOTEL_UPDATE_ALL` | 403 |
| HT-09 | Có `HOTEL_UPDATE_ALL`, sửa hotel bất kỳ | Thành công |
| HT-10 | Sửa, `image` null / có giá trị | Giữ ảnh cũ / đổi ảnh |
| HT-11 | Sửa, hotel không tồn tại | 404 |
| HT-12 | Sửa, ward không tồn tại | 404 |
| HT-13 [!] | Sửa, cả hotel và ward không tồn tại | 404, có đủ 2 lỗi |
| HT-14 | Xóa, không có quyền | 403 |
| HT-15 | Xóa, còn booking | 409, không xóa gì |
| HT-16 [!] | Xóa, id không tồn tại | 404 |
| HT-17 | Xóa hợp lệ | Dọn hết media, xóa phòng trước loại phòng, không lỗi FK |
| HT-18 | Xóa hợp lệ | Publish `HotelDeletedEvent` |
| HT-19 | Đọc hợp lệ | Có rooms, amenities đã sort, `averagePrice` |
| HT-20 [!] | Đọc id không tồn tại | 400, không phải 404 |
| HT-21 [!] | List | Không bao giờ có hotel id 0 |
| HT-22 | Owner/staff xem list | Chỉ thấy hotel của mình |

## 6. RoomService

Endpoint: `/api/manager/rooms`, `/api/v1/rooms/{id}`

| ID | Case | Kỳ vọng |
|---|---|---|
| RM-01 | Tạo hợp lệ | `room.hotel = roomType.hotel` |
| RM-02 | `roomTypeId` của hotel khác | 404 |
| RM-03 | `viewIds` có id lạ | 400 |
| RM-04 | Trùng số phòng cùng hotel | 409 |
| RM-05 | Trùng số phòng khác hotel | Thành công |
| RM-06 | Tạo với `status` null | `AVAILABLE` |
| RM-07 | Tạo kèm ảnh | Tạo đủ `RoomImage` |
| RM-08 | Tạo xong | `averagePrice` tính lại đúng |
| RM-09 | Sửa phòng của hotel khác | 404 |
| RM-10 [!] | Sửa id không tồn tại | 404 |
| RM-11 | Sửa sang loại phòng của hotel khác | 404 |
| RM-12 | Sửa, trùng số phòng với phòng khác | 409 |
| RM-13 | Sửa, giữ nguyên số phòng của chính nó | Thành công |
| RM-14 | Sửa với `status` null | Giữ status cũ |
| RM-15 | Sửa views và ảnh | Thay toàn bộ, ảnh cũ bị xóa |
| RM-16 | Sửa giá | `averagePrice` tính lại |
| RM-17 [!] | Sửa giá 100 thành 100.00 | Không gọi tính lại `averagePrice` |
| RM-18 | Xóa, còn đêm đã giữ từ hôm nay | 409 |
| RM-19 | Xóa, chỉ còn lịch sử booking | 409, gợi ý `MAINTENANCE` |
| RM-20 | `cascade=false`, có hotspot ngoài trỏ tới | 409, kèm danh sách |
| RM-21 | `cascade=true`, có hotspot ngoài trỏ tới | Xóa được |
| RM-22 | Xóa hợp lệ | Dọn media, tính lại `averagePrice` |
| RM-23 | Xóa phòng cuối cùng của hotel | Không lỗi khi AVG không có dữ liệu |
| RM-24 | Đọc công khai, không token | Thành công, không có trạng thái wishlist |
| RM-25 | Đọc có token, phòng đã/chưa wishlist | `wishlisted` đúng |
| RM-26 | Đọc phòng có discount và booking | Có discount tags và khoảng ngày không trống |
| RM-27 [!] | Đọc công khai id không tồn tại | 400 |
| RM-28 | Đọc `/api/manager/rooms/{id}` của hotel khác | 404 |

## 7. ReviewService

Endpoint: `/api/v1/reviews/{id}`, `/api/v1/hotels/{id}/reviews`, `/api/v1/rooms/{id}/reviews`

| ID | Case | Kỳ vọng |
|---|---|---|
| RV-01 | Tạo review hotel/phòng hợp lệ | User là người đang login |
| RV-02 | Hotel/phòng không tồn tại | 404 |
| RV-03 | Chủ review sửa, user id <= 127 | Thành công |
| RV-04 [BUG] | Chủ review sửa, user id > 127 | Thành công (code cũ trả 403 vì so tham chiếu `Long`) |
| RV-05 | Người khác sửa | 403 |
| RV-06 | Admin sửa review của người khác | 403 |
| RV-07 | Chỉ gửi `comment` | `rating` giữ nguyên |
| RV-08 | Chỉ gửi `rating` | `comment` giữ nguyên |
| RV-09 | Chủ review xóa | Thành công |
| RV-10 | Admin xóa review người khác | Thành công |
| RV-11 | Người khác xóa | 403 |
| RV-12 | Đọc/sửa/xóa id không tồn tại | 404, message `"Review not found"` (đối chiếu code) |

## 8. AmenityService

Endpoint: `/api/v1/amenity`, `/api/v1/amenity_list`

| ID | Case | Kỳ vọng |
|---|---|---|
| AM-01 | Tạo tên có khoảng trắng đầu/cuối | Lưu tên đã trim |
| AM-02 | `scope` null | Lưu `ROOM` |
| AM-03 | Trùng tên cùng scope, khác hoa thường | 409 |
| AM-04 | Trùng tên khác scope | Thành công |
| AM-05 | Không phải ADMIN | 403 |
| AM-06 | Sửa với `scope` null | Giữ scope cũ |
| AM-07 | Đổi scope, chưa được gán | Thành công |
| AM-08 | Đổi scope, đang được gán | 409 |
| AM-09 | Đổi tên/icon, đang được gán | Thành công |
| AM-10 | Sửa thành tên của tiện nghi khác cùng scope | 409 |
| AM-11 | Sửa id không tồn tại | 404 `"Amenity not exist"` |
| AM-12 [!] | Xóa khi đang được gán | Gỡ hết, trả `{roomTypeIds, hotelIds}` |
| AM-13 | Xóa khi chưa được gán | Thành công, 2 danh sách rỗng |
| AM-14 | Bulk có phần tử rỗng, trùng, đã tồn tại | Bỏ qua, không lỗi, phần còn lại được tạo |
| AM-15 | List theo scope | Chỉ trả đúng scope |

## 9. ViewService

Endpoint: `/api/v1/view`, `/api/v1/viewlist`

| ID | Case | Kỳ vọng |
|---|---|---|
| VW-01 | Tạo hợp lệ | Thành công |
| VW-02 [BUG] | Trùng cả name và icon | 409 (code cũ ném `Exception` chung) |
| VW-03 | Trùng name, khác icon | Thành công |
| VW-04 | Sửa hợp lệ | Thành công |
| VW-05 [!] | Sửa/xóa id không tồn tại | 400 |
| VW-06 [!] | Xóa khi đang gán cho phòng | Gỡ hết, trả danh sách id phòng |
| VW-07 | Xóa khi chưa gán | Thành công, danh sách rỗng |
| VW-08 | `create_list` có bản trùng | Chốt hành vi hiện tại là vẫn tạo trùng, ghi vào báo cáo là bug |

## 10. Test chung

| ID | Case | Kỳ vọng |
|---|---|---|
| CM-01 [!] | Cấu trúc JSON response của từng endpoint | Chốt đủ tên field và kiểu dữ liệu |
| CM-02 [!] | Format JSON lỗi (400, 403, 404, 409) | Chốt đúng format hiện tại |
| CM-03 | Gọi API cần đăng nhập mà không có token | 401 |
| CM-04 | Tạo entity | Đủ các field audit mà entity đang có |
| CM-05 | Sửa entity | `createdAt`, `createdBy` không đổi |
| CM-06 | 2 request tạo trùng tên cùng lúc | Chỉ 1 thành công. Nếu DB chưa có unique constraint thì gắn `@Disabled` và báo cáo |

---

## 11. Chỉ viết sau khi có `BaseCrudService`

| ID | Case | Kỳ vọng |
|---|---|---|
| BASE-01 | `create` hợp lệ | validateCreate → toEntity → save → afterCreate → toWriteResponse |
| BASE-02 | `validateCreate` ném lỗi | Không gọi `toEntity`, `save`, `afterCreate` |
| BASE-03 | `update` hợp lệ | getEntity → validateUpdate → updateEntity → save → afterUpdate → toWriteResponse |
| BASE-04 | `validateUpdate` ném lỗi | Không gọi `updateEntity`, `save` |
| BASE-05 | `delete` hợp lệ | getEntity → validateDelete → beforeDelete (nếu có) → delete → afterDelete |
| BASE-06 | `validateDelete` ném lỗi | Không xóa |
| BASE-07 | `afterCreate`/`afterUpdate`/`afterDelete` ném lỗi | Rollback toàn bộ (integration test) |
| BASE-08 | `findById` | Gọi `validateRead`, trả về R |
| BASE-09 | Service không override hook tùy chọn | Vẫn chạy bình thường |
| BASE-10 | Spring context khởi động | Mỗi controller nhận đúng service |

Các hàm kế thừa không dùng phải bị chặn, vì gọi thẳng sẽ bỏ qua nghiệp vụ:

| ID | Hàm | Kỳ vọng |
|---|---|---|
| GUARD-01 | `RoomService.delete(id)` | Bị chặn, hoặc vẫn check booking và hotspot |
| GUARD-02 | `AmenityService.delete(id)`, `ViewService.delete(id)` | Bị chặn, hoặc vẫn gỡ quan hệ |
| GUARD-03 | `ReviewService.create(req)` | Bị chặn, vì thiếu hotel/phòng |
| GUARD-04 | `findAll(pageable)` ở service cần lọc theo hotel hoặc level | Bị chặn, hoặc đã lọc đúng |

## 12. Báo cáo cuối

1. Tổng số test: pass, fail, disabled.
2. Bảng case fail: ID, kỳ vọng, thực tế, nguyên nhân (test sai, tài liệu sai, hay bug production).
3. Case chưa viết được và lý do.
4. Lệnh để chạy lại toàn bộ test.

Không báo "xong" nếu chưa thật sự chạy test.
