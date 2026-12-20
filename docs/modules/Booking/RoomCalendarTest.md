# Room Calendar — Test spec

Feature spec: `docs/modules/Booking/RoomCalendar.md`.

- Unit/local test: theo mẫu `services/Booking/BookingTest.java`,
  `services/Room/RoomFetchIdUnavailableBookingLocalTest.java`.
- Integration (DB thật): `@SpringBootTest @Tag("mysql")`, KHÔNG `@Transactional`,
  tự dọn dữ liệu ở `@AfterEach`, Stripe mock — theo mẫu
  `services/Payment/PaymentConcurrencyIntegrationTest.java`.
- Ngày test luôn tương đối (`LocalDate.now().plusDays(n)`), đủ xa để nằm trong
  khung `minDate = now+36h`.

## A. Tạo booking ghi lịch

| ID | Chuẩn bị | Mong đợi |
|---|---|---|
| CAL-01 | 1 phòng, 3 đêm | 201; 3 dòng, đúng `booking_room_id`, `expires_at = expirationTime` |
| CAL-02 | 2 phòng, 3 đêm | 6 dòng |
| CAL-03 | `roomIds=[a,a,b]` | chỉ dòng của a, b; mỗi phòng đủ đêm |
| CAL-04 | Discount giảm hết tiền (payable ≤ 0) | `Completed`, dòng `expires_at = NULL` |
| CAL-05 | — | không có dòng cho ngày `checkOut` |
| CAL-06 | Lỗi: ngày sai / phòng không tồn tại / khác hotel / MAINTENANCE / guest thiếu field | mã lỗi như cũ; 0 dòng mới |

## B. Trùng lịch

| ID | Chuẩn bị | Mong đợi |
|---|---|---|
| OVL-01 | A giữ phòng đêm 1–3, B đặt 2–4 | 409 "Room X is not available for the selected dates" |
| OVL-02 | A 1→3, B 3→5 | 201 |
| OVL-03 | A 3→5, B 1→3 | 201 |
| OVL-04 | B 2 phòng, 1 phòng trùng | 409, B 0 dòng, không có booking B |
| OVL-05 | A PROCESSING | 409 |
| OVL-06 | A Completed | 409 |
| OVL-07 | A Cancelled | 201 |

## C. Thu hồi dòng hết hạn

| ID | Chuẩn bị | Mong đợi |
|---|---|---|
| RCL-01 | A Pending hết hạn, không intent; B đặt trùng | 201; dòng A (đêm trùng) bị xoá, dòng B có; A vẫn Pending |
| RCL-02 | Như trên, A có `stripePaymentId` | 409; dòng A còn |
| RCL-03 | A còn hạn | 409 |
| RCL-04 | A hết hạn ở phòng a và c; B chỉ đặt a | chỉ xoá dòng phòng a của A |
| RCL-05 | A hết hạn đêm 1–5; B đặt 2–3 | chỉ xoá đêm 2–3 của A |

## D. Vòng đời

| ID | Chuyển | Mong đợi calendar |
|---|---|---|
| LIFE-01 | markProcessing | `expires_at = NULL` |
| LIFE-02 | revertToPending | `expires_at = expirationTime` |
| LIFE-03 | finalizePaid (Pending→Completed) | `NULL`, đủ dòng |
| LIFE-04 | SePay đúng tiền | `NULL`, `MARKED_PAID` |
| LIFE-05 | SePay sai tiền | không đổi, `AMOUNT_MISMATCH` |
| LIFE-06 | Hủy, không intent | xoá hết |
| LIFE-07 | Hủy, có intent (Stripe cancel ok) | xoá hết |
| LIFE-08 | Stripe từ chối hủy | không đổi |
| LIFE-09 | Scheduler cancelExpired | xoá hết |
| LIFE-10 | cancelIfEligible từ webhook canceled | xoá hết |
| LIFE-11 | Cancelled + tiền về → REFUND_PENDING | không lỗi, vẫn trống |
| LIFE-12 | finalizePaid gọi lại khi đã Completed | không đổi |

## E. Thanh toán muộn

| ID | Chuẩn bị | Mong đợi |
|---|---|---|
| LATE-01 | A (SePay) hết hạn, B thu hồi, tiền A về đúng | A `REFUND_PENDING`, webhook trả `REFUND_PENDING`; dòng B còn |
| LATE-02 | A 2 phòng, B lấy 1 phòng, tiền A về | A `REFUND_PENDING`; dòng còn lại của A bị xoá |
| LATE-03 | A hết hạn, chưa ai lấy, tiền A về | A `Completed`, `expires_at = NULL` |
| LATE-04 | Như LATE-01 nhưng qua `finalizePaid` (Stripe) | `REFUND_PENDING`, `captureStatus = SUCCEEDED` |

## F. API đọc

| ID | Chuẩn bị | Mong đợi |
|---|---|---|
| READ-01 | `GET /rooms/{id}`, booking 8→10 | `[{8,10}]` |
| READ-02 | 8→10 và 10→12 | `[{8,12}]` |
| READ-03 | Booking bắt đầu trước minDate | `startDate = minDate` |
| READ-04 | Booking qua maxDate | `endDate = maxDate` |
| READ-05 | Pending hết hạn (dòng còn, `expires_at` đã qua) | không xuất hiện |
| READ-06 | POST `[a,b]`, b trống | b → `[]` |
| READ-07 | POST phòng không tồn tại | 404 |
| READ-08 | GET vs POST cùng phòng | ranges giống nhau |
| READ-09 | `findAvailable` / `countAvailableByRoomTypeIds` với Pending hết hạn | phòng tính là trống |
| READ-10 | Khoảng tìm bắt đầu đúng ngày checkout của booking khác | phòng trống |
| READ-11 | Xoá phòng còn dòng calendar tương lai còn hiệu lực | 409 |

## G. Đồng thời (`@Tag("mysql")`)

| ID | Chuẩn bị | Mong đợi |
|---|---|---|
| CON-01 | 10 luồng cùng phòng, cùng đêm | đúng 1×201, 9×409; đúng 1 bộ dòng |
| CON-02 | 2 luồng cùng phòng, khác đêm | cả 2 ×201 |
| CON-03 | A [a,b], B [b,a] cùng đêm | không 500; 1×201, 1×409 |
| CON-04 | 5 luồng cùng Idempotency-Key | 1×201 + 4×200; 1 booking; 1 bộ dòng |
| CON-05 | B đặt (reclaim) song song với tiền A về (SePay) | đúng 1 trong 2: (A Completed, B 409) hoặc (B 201, A REFUND_PENDING); không bao giờ cả hai giữ phòng |

## H. Backfill

| ID | Mong đợi |
|---|---|
| MIG-01 | Completed/PROCESSING → dòng `expires_at = NULL` |
| MIG-02 | Pending còn hạn → `expires_at = expirationTime` |
| MIG-03 | Cancelled / REFUND_* / Pending hết hạn → không có dòng |
| MIG-04 | Chạy 2 lần → không lỗi, không nhân đôi |
| MIG-05 | Dữ liệu cũ trùng (room, night) → không lỗi, giữ 1 dòng |

## I. Test cũ phải sửa

`BookingTest`, `BookingIdempotencyIntegrationTest` (replay không thêm dòng),
`BookingSchedulerTest` (hết hạn → xoá dòng),
`RoomFetchIdUnavailableBooking{Integration,Local}Test` (seed qua calendar, gộp khoảng),
`PaymentSyncServiceTest` (confirm/release), và mọi test khác compile lỗi do
query bị xoá / chữ ký đổi.
