# Test cases — Discount API

## Chuẩn bị dữ liệu

Chạy trên môi trường test. Cần tài khoản có quyền quản lý ưu đãi của **Hotel A**. Nếu Hotel A chưa có phòng, bắt đầu từ `E2E-01`.

- `D` là một ngày trong tương lai. Khi gọi API, thay `D` và `D+n` bằng ngày thật theo định dạng `YYYY-MM-DD`.
- **A1** là phòng giá **1.000.000₫/đêm** của Hotel A. Tạo phòng ở `E2E-02`.
- **A2** là phòng giá **500.000₫/đêm** của Hotel A. Tạo thêm khi test nhiều phòng.
- **Hotel B / B1** dùng cho ca phân quyền và kiểm tra phạm vi khách sạn. Chỉ cần chuẩn bị khi chạy các ca đó.
- Dùng phòng trống và khoảng ngày riêng cho mỗi booking, hoặc dọn dữ liệu sau mỗi ca. Các ca ngoài phần E2E có thể chạy độc lập.

## 1. Luồng chính khi khách sạn chưa có phòng

| ID | Cách chạy | Kết quả mong đợi |
|---|---|---|
| E2E-01 | Khi Hotel A chưa có phòng, gọi `POST /api/v1/discounts`. Gửi tên `Ưu đãi test 20%`, `discountUnit: "PERCENT"`, `discountValue: 20`, `roomIds: []`, `active: true`, `startDate = endDate = D+1`. Nếu dùng admin, gửi thêm `hotelId` của A. | `201`. Lưu `id` ưu đãi. Response trả đúng Hotel A và `roomIds: []`. |
| E2E-02 | Tạo phòng A1 **sau khi** đã tạo ưu đãi. Gọi `GET /rooms/{id}` và `GET /hotels/{id}`. | A1 có tag ưu đãi vừa tạo. Giá gốc vẫn là 1.000.000₫/đêm. |
| E2E-03 | Gọi `POST /api/v1/bookings` để đặt A1, check-in `D`, check-out `D+2`. Dùng body đặt phòng hiện tại. | `nights = 2`, `subtotalAmount = 2000000`, `discountAmount = 200000`, `payableAmount = 1800000`. Trong `rooms[].discounts[]`, ưu đãi áp 1 đêm, giảm 200.000₫. |
| E2E-04 | Tạo phiên thanh toán cho booking vừa đặt bằng Stripe và SePay test. Nếu mỗi booking chỉ cho chọn một cổng, tạo hai booking tương đương. | Stripe `PaymentIntent.amount`, SePay response `amount` và số tiền trong QR đều là **1.800.000₫**. |
| E2E-05 | Dùng `PUT /api/v1/discounts/{id}` gửi lại đầy đủ các trường với `active: false`. Đọc lại phòng và tra booking vừa tạo. | Tag biến mất. Booking cũ vẫn phải trả **1.800.000₫** và giữ chi tiết ưu đãi. |

**Điều kiện chạy:** Nếu chưa tạo được phòng, vẫn chạy được `E2E-01` và đọc lại ưu đãi. `E2E-02` trở đi cần phòng test. Ca thanh toán cần môi trường test của cổng tương ứng.

## 2. CRUD, danh sách và phân quyền

Các đường dẫn `/discounts` trong bảng thuộc `/api/v1`.

| ID | Cách chạy | Kết quả mong đợi |
|---|---|---|
| CRUD-01 | Tạo ưu đãi chỉ áp cho `[A1]`, sau đó `GET /discounts/{id}`. | Tạo trả `201`, đọc trả `200`. Đúng hotel, tên, giá trị, đơn vị, ngày, trạng thái, danh sách phòng và thông tin audit. |
| CRUD-02 | Tạo hai ưu đãi cùng phòng, cùng khoảng ngày. | Cả hai tạo thành công. |
| CRUD-03 | `PUT` đủ trường, đổi tên, mức giảm, ngày, `roomIds` và trạng thái. | `200`. Đọc lại thấy đúng dữ liệu mới. |
| CRUD-04 | Admin `PUT` ưu đãi của A nhưng gửi `hotelId` của B, các trường khác hợp lệ. | `200`. Ưu đãi vẫn thuộc A. |
| CRUD-05 | Xoá ưu đãi, sau đó đọc theo ID và kiểm tra danh sách. | Xoá trả `200`, `data: null`. Đọc theo ID trả `404`. Danh sách không còn ưu đãi. |
| CRUD-06 | Kiểm tra response quản trị thành công và lỗi. | Có envelope `statuscode`, `error`, `message`, `data`. Đối tượng ưu đãi dùng `discountUnit`. |
| CRUD-07 | Gọi route cũ `POST /room/{id}/discounts` và `DELETE /discounts`. | Hai route cũ không còn thực hiện thao tác gán hoặc gỡ ưu đãi. |
| LIST-01 | Admin đọc danh sách khi bỏ `hotelId`, sau đó lọc theo A. | Lần đầu có dữ liệu của A và B. Lần sau chỉ có dữ liệu của A. |
| LIST-02 | Owner/staff A đọc danh sách khi bỏ `hotelId`, sau đó gửi `hotelId` của B. | Cả hai lần chỉ thấy dữ liệu của A. |
| LIST-03 | Tìm với `filter=name~'*abc*'`. Lặp lại với chuỗi không khớp tên nào. | Trả đúng ưu đãi khớp tên. Khi không có kết quả, `result: []`. |
| LIST-04 | Chuẩn bị đúng 3 ưu đãi trong tập đang lọc, với `startDate` khác nhau. Gọi `page=1&size=2` và `page=2&size=2`. | Trang 1 có 2 ưu đãi mới hơn. Trang 2 có 1 ưu đãi còn lại. `total = 3`, `totalPages = 2`, `current` và `pageSize` khớp yêu cầu. |
| AUTH-01 | Gọi từng endpoint quản trị khi thiếu JWT hoặc dùng JWT sai. | Yêu cầu bị từ chối theo hợp đồng xác thực của hệ thống. |
| AUTH-02 | Lần lượt dùng tài khoản thiếu `DISCOUNT_READ`, `DISCOUNT_CREATE`, `DISCOUNT_UPDATE`, `DISCOUNT_DELETE`. | Endpoint tương ứng từ chối. Với `READ`, kiểm tra cả danh sách và chi tiết. |
| AUTH-03 | Owner/staff A đọc ưu đãi B theo ID. | `404`. |
| AUTH-04 | Owner/staff A sửa hoặc xoá ưu đãi B. | `403`. Dữ liệu của B giữ nguyên. |
| AUTH-05 | Owner/staff A gửi `hotelId` của B khi tạo. | Ưu đãi không được tạo cho B. Spec cho phép trả `403` hoặc tạo cho A. |
| AUTH-06 | Admin có đủ quyền đọc, sửa và xoá ưu đãi của A và B. | Thao tác thành công ở cả hai khách sạn. |

## 3. Validation

Áp dụng cho `POST` và `PUT` khi phù hợp. Với ca lỗi `400`, kiểm tra `error` là mảng chuỗi. Nếu `PUT` thất bại, đọc lại ưu đãi để xác nhận dữ liệu giữ nguyên.

| ID | Dữ liệu | Kết quả mong đợi |
|---|---|---|
| VAL-01 | Tên rỗng, chỉ khoảng trắng, dài 50 ký tự, dài 51 ký tự. | Tên 50 ký tự hợp lệ. Các trường hợp còn lại trả `400`. |
| VAL-02 | `PERCENT` với `-1`, `0`, `1`, `99`, `100`, `101`. | `1` và `99` hợp lệ. Còn lại trả `400` theo khoảng `(0, 100)` trong spec. |
| VAL-03 | `FIXED_AMOUNT` với `-1`, `0`, `1`. | Chỉ `1` hợp lệ. |
| VAL-04 | `startDate > endDate`, sau đó thử `startDate = endDate`. | Ngày đảo ngược trả `400`. Cùng ngày hợp lệ nếu đáp ứng các điều kiện còn lại. |
| VAL-05 | Tạo với `endDate` là hôm qua, sau đó thử hôm nay. | Hôm qua trả `400`. Hôm nay hợp lệ nếu đáp ứng các điều kiện còn lại. |
| VAL-06 | Tạo hoặc sửa ưu đãi của A với `roomIds: [A1, B1]`, sau đó thử ID phòng không tồn tại. | Cả hai trả `400`. |
| VAL-07 | Admin tạo ưu đãi nhưng bỏ `hotelId`, gửi `0`, hoặc gửi ID không tồn tại. | Cả ba trả `400`. |
| VAL-08 | Gửi enum lạ, dùng `unit` thay `discountUnit`, gửi sai kiểu, sai định dạng ngày hoặc `PUT` thiếu trường. | Request bị từ chối. Xác nhận mã và nội dung lỗi theo hợp đồng validation của backend. |

## 4. Tag ưu đãi trên phòng

Chạy các ca trên chi tiết khách sạn, chi tiết phòng và danh sách wishlist. Với wishlist, thêm phòng vào danh sách trước.

| ID | Thiết lập | Kết quả mong đợi |
|---|---|---|
| TAG-01 | Ưu đãi chỉ áp cho A1. | Chỉ A1 có tag. |
| TAG-02 | Ưu đãi có `roomIds: []`. Tạo thêm phòng mới ở A. | Tất cả phòng A có tag, gồm phòng tạo sau. B1 không có tag. |
| TAG-03 | Ưu đãi đang bật, bắt đầu trong tương lai. | Tag vẫn xuất hiện. |
| TAG-04 | So sánh ưu đãi kết thúc hôm qua và ưu đãi kết thúc hôm nay. | Ưu đãi hôm qua bị ẩn. Ưu đãi hôm nay hiện nếu đang bật. Chuẩn bị ca hết hạn bằng dữ liệu test hoặc đồng hồ test vì `POST` từ chối ngày kết thúc trong quá khứ. |
| TAG-05 | Tắt, bật lại, rồi xoá ưu đãi. | Tag lần lượt biến mất, xuất hiện lại, rồi biến mất. |
| TAG-06 | Phòng có hai ưu đãi đủ điều kiện hiển thị. | Response có cả hai tag. |
| TAG-07 | Phòng không có ưu đãi đủ điều kiện. | `discounts: []`. |
| TAG-08 | Kiểm tra cấu trúc tag. | Có `id`, `name`, `discountValue`, `discountUnit`, `startDate`, `endDate`. Giá gốc của phòng giữ nguyên. |

## 5. Tính giá booking

Trong nhóm này, **P** là ưu đãi 20% áp cho A1 từ `D+1` đến `D+2`, gồm cả hai ngày. **F** là ưu đãi cố định 150.000₫ mỗi đêm, với phạm vi ghi theo từng ca. Cột cuối ghi **tổng gốc / tổng giảm / phải trả** bằng đồng. Với mỗi ca có giảm, kiểm tra thêm ID, tên, đơn vị, số đêm và số tiền trong `rooms[].discounts[]`.

| ID | Dữ liệu | Kết quả mong đợi |
|---|---|---|
| BOOK-01 | A1 ở `D → D+3`, không có ưu đãi. | `3.000.000 / 0 / 3.000.000`. `discounts: []`. |
| BOOK-02 | A1 ở `D → D+3`, có P. | `3.000.000 / 400.000 / 2.600.000`. P áp 2 đêm. |
| BOOK-03 | A1 ở `D → D+1`, có P. | `1.000.000 / 0 / 1.000.000`. Ngày check-out không tính là đêm ở. |
| BOOK-04 | A1 ở `D+1 → D+2`, có P. | `1.000.000 / 200.000 / 800.000`. Ngày bắt đầu được tính. |
| BOOK-05 | A1 ở `D+2 → D+3`, có P. | `1.000.000 / 200.000 / 800.000`. Ngày kết thúc được tính. |
| BOOK-06 | A1 ở `D+3 → D+4`, có P. | `1.000.000 / 0 / 1.000.000`. |
| BOOK-07 | A1 ở `D+1 → D+3`, P đã tắt. | `2.000.000 / 0 / 2.000.000`. |
| BOOK-08 | A2 ở `D+1 → D+3`, P chỉ áp A1. | `1.000.000 / 0 / 1.000.000`. |
| BOOK-09 | B1 ở `D+1 → D+3`, P áp toàn Hotel A. | `2.000.000 / 0 / 2.000.000`. |
| BOOK-10 | A1 ở 1 đêm, F áp đêm đó. | `1.000.000 / 150.000 / 850.000`. |
| BOOK-11 | A2 ở 1 đêm. Thử giảm cố định 500.000₫ và 600.000₫. | Cả hai cho `500.000 / 500.000 / 0`. |
| BOOK-12 | Phòng 1.005₫/đêm, giảm 10% trong cả 2 đêm ở. | `2.010 / 202 / 1.808`. Mỗi đêm giảm `100,5` làm tròn thành `101`. |
| BOOK-13 | Cả P và F cùng áp cho A1 và A2 trong 1 đêm. Đặt cả hai phòng. | A1 chọn P và giảm 200.000₫. A2 chọn F và giảm 150.000₫. Tổng `1.500.000 / 350.000 / 1.150.000`. |
| BOOK-14 | Hai ưu đãi cùng giảm 200.000₫ trên A1, ngày bắt đầu khác nhau. Cho ưu đãi bắt đầu sớm hơn có ID lớn hơn. | Chọn ưu đãi bắt đầu sớm hơn. |
| BOOK-15 | Hai ưu đãi cùng giảm 200.000₫ trên A1, cùng ngày bắt đầu. | Chọn ưu đãi có ID nhỏ hơn. |
| BOOK-16 | A1 ở `D → D+4`, F áp cả 4 đêm, P áp 2 đêm giữa. | `4.000.000 / 700.000 / 3.300.000`. Một dòng F ghi 2 đêm và 300.000₫. Một dòng P ghi 2 đêm và 400.000₫. |
| BOOK-17 | Đặt A1 và A2 ở `D → D+3`, P chỉ áp A1. | A1 giảm 400.000₫, A2 giảm 0₫. Tổng `4.500.000 / 400.000 / 4.100.000`. |
| BOOK-18 | Đặt A1 từ 30/10 đến 02/11. Ưu đãi 20% bắt đầu 01/11. Dùng năm tương lai phù hợp. | `3.000.000 / 200.000 / 2.800.000`. Chỉ đêm 01/11 được giảm. |
| BOOK-19 | Dùng body booking hiện tại, không gửi mã ưu đãi. | Backend tự áp ưu đãi. Ba trường tổng tiền khớp kết quả tính giá. `totalAmount` = số tiền khách thực trả (đã trừ giảm giá) = `payableAmount`. |

## 6. Snapshot, thanh toán và tương thích

| ID | Cách chạy | Kết quả mong đợi |
|---|---|---|
| SNAP-01 | Tạo booking có ưu đãi. Gọi `GET /api/v1/bookings/lookup` và `GET /api/v1/bookings/me`. | Cả hai trả đúng `subtotalAmount`, `discountAmount`, `payableAmount`. `lookup` trả đúng chi tiết giảm theo phòng. |
| SNAP-02 | Sau khi đặt, sửa tên, mức giảm, ngày và phạm vi phòng của ưu đãi. | Booking cũ giữ đúng số tiền và chi tiết đã lưu. Booking mới tính theo cấu hình mới. |
| SNAP-03 | Tắt ưu đãi sau khi đặt. | Booking cũ giữ nguyên giá. Booking mới không áp ưu đãi đã tắt. |
| SNAP-04 | Xoá ưu đãi sau khi đặt, rồi tra lại booking đã dùng ưu đãi đó. Lặp lại với booking dùng nhiều ưu đãi. | Xoá thành công. Booking vẫn tra cứu được và giữ tên, giá trị, đơn vị, số đêm và số tiền đã lưu của từng ưu đãi. |
| PAY-01 | Tạo Stripe PaymentIntent cho booking có `payableAmount = 2600000`. | `PaymentIntent.amount = 2600000`, tiền tệ VND, không nhân 100. |
| PAY-02 | Tạo phiên SePay cho booking tương đương. | Response có `provider: "SEPAY"` và `amount = 2600000`. QR cũng ghi 2.600.000₫. |
| PAY-03 | Gửi webhook SePay hợp lệ, đúng mã booking và 2.600.000₫. | Booking chuyển sang đã thanh toán. |
| PAY-04 | Trên booking còn chờ thanh toán, gửi webhook hợp lệ nhưng lần lượt dùng 2.599.999₫, 2.600.001₫ và tổng gốc 3.000.000₫. | Booking vẫn chờ thanh toán sau mỗi lần thử. |
| PAY-05 | Sửa, tắt hoặc xoá ưu đãi rồi tạo phiên Stripe và SePay cho booking cũ. | Cả hai dùng `payableAmount` đã lưu. |
| PAY-06 | Tạo phiên thanh toán cho booking không được giảm. | Số tiền bằng tổng giá gốc cả kỳ ở. |
| LEGACY-01 | Tra cứu và thanh toán booking được tạo trước migration. | Đối chiếu với giá đã ghi nhận của booking cũ. Chốt cách xử lý nếu bản ghi thiếu `payableAmount`. |
| FE-01 | So sánh giá xem trước với booking backend trong `BOOK-02`, `BOOK-12` và `BOOK-16`. | Cùng dữ liệu thì kết quả khớp, gồm làm tròn theo đêm và chọn ưu đãi khi chồng nhau. |
| FE-02 | Đổi ưu đãi sau khi mở checkout nhưng trước khi tạo booking. | Sau khi tạo booking, giao diện hiển thị và thanh toán theo `payableAmount` backend trả về. |

## Các kết quả cần chốt với BE

- **Booking 0₫** — `BOOK-11` xác nhận giá về 0. Cần chốt booking chuyển sang trạng thái nào và có tạo phiên thanh toán hay không.
- **Ngày “hôm nay”** — Chốt múi giờ để test biên hết hạn và validation.
- **Owner/staff gửi `hotelId` khác khi tạo** — Chốt giữa trả `403` và tự gán về khách sạn của tài khoản.
- **Booking cũ và mã lỗi** — Chốt cách xử lý booking thiếu `payableAmount`, cùng mã lỗi của `PUT`/`DELETE` với ID không tồn tại và các input sai định dạng chưa được mô tả.