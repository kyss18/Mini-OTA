# Room Calendar — nguồn duy nhất cho "đêm nào của phòng đang bị giữ"

## Context

Hiện tại việc chặn đặt trùng phòng = khoá `rooms` (`FOR UPDATE`) + query ngược
`booking_rooms ⨝ bookings` lọc `paymentStatus` / `expirationTime`. Quy tắc này
lặp ở 5 query và đã lệch nhau:

- `RoomRepository.findAvailable` / `countAvailableByRoomTypeIds` /
  `countUpcomingBookings` coi `Pending` **đã hết hạn** vẫn giữ phòng (chỉ loại
  `Cancelled`, `REFUND_PENDING`, `REFUNDED`), trong khi tạo booking thì không.
- `GET /api/v1/rooms/{id}` cắt theo khung `[minDate, maxDate]`, còn
  `POST /api/v1/rooms/unavailable-ranges` bắt đầu từ `today` và không cắt `maxDate`.

Mục tiêu: thêm bảng `room_calendar` làm **nguồn duy nhất**. **Phương án lai**:
VẪN GIỮ khoá phòng `RoomRepository.findAllByIdForUpdate` (order by id) — không
phải xử lý duplicate-key / deadlock. Khoá chính của bảng là lớp bảo vệ cuối.

## 1. Bảng

```
room_calendar
  room_id          BIGINT  ┐ PRIMARY KEY (room_id, night_date)
  night_date       DATE    ┘
  booking_room_id  BIGINT  NOT NULL, FK -> booking_rooms(id), có index
  expires_at       DATETIME NULL   -- NULL = giữ chắc; có giá trị = giữ tạm tới lúc đó
```

- Entity `domain/RoomCalendar.java` + `@EmbeddedId domain/RoomCalendarId.java`
  (`roomId`, `nightDate`, `equals/hashCode`). `@ManyToOne(LAZY) @MapsId("roomId") room`,
  `@ManyToOne(LAZY) bookingRoom`. `ddl-auto=update` tự tạo bảng.
- 1 dòng = 1 đêm của 1 phòng đang bị giữ. Không có dòng = trống.
- **Còn hiệu lực** = `expires_at IS NULL OR expires_at > :now`.
- `expires_at`: `Pending` → `booking.expirationTime`; `PROCESSING` / `Completed` → `NULL`.
- Đêm của booking `[checkIn, checkOut)`: KHÔNG có dòng cho ngày `checkOut`.
- Không dọn dòng của đêm đã qua. `BookingRoomNight` giữ nguyên (lịch sử giá).
- Bảo trì vẫn đọc `Room.status == MAINTENANCE` (không đưa vào calendar).

## 2. `RoomCalendarService` (mới) + `RoomCalendarRepository` (mới)

| Hàm | Làm gì |
|---|---|
| `hold(Booking)` | Mỗi `BookingRoom` × mỗi đêm → 1 dòng, sắp theo `(room_id, night_date)`. `expires_at = paymentStatus == Pending ? expirationTime : null`. `saveAll` + flush. |
| `release(Booking)` | Xoá mọi dòng có `booking_room_id` thuộc booking (bulk `@Modifying` delete). |
| `confirm(Booking) → boolean` | `UPDATE expires_at = NULL` các dòng của booking; trả `true` nếu số dòng còn lại = Σ(số đêm) × số phòng, `false` nếu thiếu. |
| `reopen(Booking)` | `UPDATE expires_at = booking.expirationTime` các dòng của booking. |
| `reclaimExpired(roomIds, checkIn, checkOut, now)` | Xoá dòng trong `[checkIn, checkOut)` của các phòng đó có `expires_at <= now` **và** booking của dòng chưa có `stripePaymentId` (đang trả Stripe dở thì để `BookingExpirationService` quyết định). |
| `findActive(roomIds, from, to, now)` | Các dòng còn hiệu lực với `night_date ∈ [from, to)`, order `room_id, night_date`. |

Mọi hàm ghi chạy trong transaction của caller (`@Transactional` match import
của class, như convention).

## 3. Tạo booking — `BookingService.createLocked`

Giữ nguyên mọi bước hiện có (idempotency, replay, khoá phòng, re-check key sau
khoá, cùng hotel, MAINTENANCE, guest fields, tính giá/discount/nights). Đổi:

1. **Sau khi khoá phòng + check MAINTENANCE**: `reclaimExpired(roomIds, checkIn, checkOut, now)`.
2. **Thay** `bookingRoomRepository.findOverlappingActiveByRoomIds(...)` bằng
   `roomCalendarService.findActive(roomIds, checkIn, checkOut, now)`. Có dòng →
   `Confict` với message giữ nguyên `"Room {id} is not available for the selected dates"`
   (mỗi phòng 1 lần, không lặp theo đêm).
3. **Sau `saveAndFlush(booking)`**: `roomCalendarService.hold(saved)`.
   `payable <= 0` (booking `Completed` ngay) → `expires_at = NULL`.
4. Nếu `hold` đụng PK (chỉ xảy ra khi có bug): trả 409, không 500. Nhánh catch
   `DataIntegrityViolationException` trong `create()` phải phân biệt: key đã tồn
   tại → replay; ngược lại → `Confict("Room is not available for the selected dates")`.

Replay **không** thêm dòng calendar.

## 4. Vòng đời trạng thái

| Chuyển | Chỗ | Gọi |
|---|---|---|
| Pending → PROCESSING | `CaptureTransactionService.markProcessing` | `confirm()` (bỏ qua kết quả) |
| PROCESSING → Pending | `CaptureTransactionService.revertToPending` | `reopen()` |
| Pending/PROCESSING → Completed | `CaptureTransactionService.finalizePaid` | `confirm()`; `false` ⇒ `REFUND_PENDING` (+`captureStatus` SUCCEEDED như nhánh Cancelled) + `release()` + `log.error` |
| Pending → Completed (SePay) | `BookingService.markPaidIfAmountMatches` | `confirm()`; `false` ⇒ `REFUND_PENDING` + `release()`, trả `SePayWebhookResult.REFUND_PENDING` |
| Pending/PROCESSING → Cancelled | `CaptureTransactionService.cancelIfEligible`, `BookingService.cancelExpired` | `release()` |
| Cancelled → REFUND_PENDING (tiền về muộn) | `finalizePaid`, `markPaidIfAmountMatches` | không làm gì |

Thanh toán muộn (quá `expirationTime`) mà dòng calendar còn đủ → vẫn `Completed`.

## 5. API đọc

### `GET /api/v1/rooms/{id}` và `POST /api/v1/rooms/unavailable-ranges`
- Cả hai dùng chung khung: `minDate = LocalDateTime.now().plusHours(36).toLocalDate()`,
  `maxDate = LocalDate.now().plusMonths(2)` (tách thành helper dùng chung).
- `findActive(roomIds, minDate, maxDate, now)` → gộp đêm liên tiếp của từng phòng
  thành `ResUnavailableRange{startDate = đêm đầu, endDate = đêm cuối + 1}`.
  Hai booking liền nhau (8→10, 10→12) ⇒ `[{08,12}]`.
- Response shape không đổi. POST vẫn trả mỗi roomId (bỏ trùng) 1 phần tử,
  phòng trống `[]`, phòng không tồn tại 404.

### `RoomRepository`
- `findAvailable`, `countAvailableByRoomTypeIds`: thay `not exists (BookingRoom ⨝ Booking …)`
  bằng `not exists (select 1 from RoomCalendar rc where rc.room = r and rc.id.nightDate >= :checkIn
  and rc.id.nightDate < :checkOut and (rc.expiresAt is null or rc.expiresAt > :now))`.
  Thêm tham số `now`, cập nhật caller.
- `countUpcomingBookings(roomId, today)` → đếm dòng calendar còn hiệu lực có
  `night_date >= today` (thêm `now`). Giữ tên hàm.
- `countAllBookings`, `countBookingsByHotelId` giữ nguyên.

## 6. Xoá

- `BookingRoomRepository.findOverlappingActiveByRoomIds`
- `BookingRoomRepository.findActiveByRoomIdsFromDate`
- `BookingRepository.findOverlappingByRoom`

## 7. Backfill dữ liệu cũ

`component/RoomCalendarBackfill.java`, gọi từ `StartupRunner.run` (giống
`DiscountSchemaCleanup`), idempotent, `JdbcTemplate` MySQL:

```sql
INSERT IGNORE INTO room_calendar (room_id, night_date, booking_room_id, expires_at)
SELECT br.room_id, n.night_date, br.id,
       CASE WHEN b.payment_status = 'Pending' THEN b.expiration_time ELSE NULL END
FROM booking_room_nights n
JOIN booking_rooms br ON br.id = n.booking_room_id
JOIN bookings b ON b.id = br.booking_id
WHERE b.payment_status IN ('PROCESSING','Completed')
   OR (b.payment_status = 'Pending' AND b.expiration_time > NOW())
```
- Booking còn giữ phòng nhưng không có `booking_room_nights` (dữ liệu cũ): sinh
  đêm từ `check_in..check_out-1` (làm trong Java).
- Log `warn` các cặp (room, night) bị bỏ qua vì đã có dòng của booking khác (ca
  đặt trùng sẵn có).
- Chỉ chạy khi bảng `room_calendar` đang rỗng **hoặc** dùng `INSERT IGNORE` để
  chạy lại an toàn.

## 8. Docs

Cập nhật `docs/api/RoomController.md`, `docs/api/BookingController.md` (gộp
khoảng, khung ngày chung, Pending hết hạn không chặn ngày).

## Constraints

- Không đổi path/response shape của API.
- Không bỏ `findAllByIdForUpdate`.
- Không refactor ngoài phạm vi trên.

## Tests

Xem `docs/modules/Booking/RoomCalendarTest.md`.
