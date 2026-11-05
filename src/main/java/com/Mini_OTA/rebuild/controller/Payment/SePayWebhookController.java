package com.Mini_OTA.rebuild.controller.Payment;

import com.Mini_OTA.rebuild.domain.request.Payment.ReqSePayWebhookDTO;
import com.Mini_OTA.rebuild.service.BookingService;
import com.Mini_OTA.rebuild.util.SePayBookingRef;
import com.Mini_OTA.rebuild.util.constant.SePayWebhookResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

// Webhook SePay — KHÔNG ký số như Stripe (không có Webhook.constructEvent nào
// cả). SePay xác thực bằng 1 header Authorization cố định mình tự cấu hình
// trên dashboard SePay ("Apikey <chuỗi bí mật>"), SePay gửi lại y hệt header
// đó ở mọi lần gọi — so khớp chuỗi là đủ, không cần verify chữ ký.
//
// Path này đã lọt qua PUBLIC_ENDPOINTS nhờ "/api/v1/payment/**" có sẵn trong
// SecurityConfig (dùng chung với create-payment-intent/stripe webhook) — biết
// là wildcard đó đang public rộng hơn cần thiết, nhưng không đụng tới trong
// lần này (xem trao đổi lúc thiết kế SePay, để riêng 1 lần sửa bảo mật sau).
@RestController
@RequestMapping("/api/v1/payment/sepay")
public class SePayWebhookController {
    private final BookingService bookingService;
    // Tự tạo riêng, KHÔNG autowire — dự án này chạy Jackson 3 (Spring Boot 4),
    // bean Spring quản lý là tools.jackson.databind.ObjectMapper chứ không
    // phải com.fasterxml.jackson.databind.ObjectMapper (classic, chỉ còn dùng
    // standalone, xem RedisConfig.java làm y hệt). Map<String,Object> ở đây
    // chỉ có String/Boolean/Long nên 1 ObjectMapper mặc định là đủ.
    private final ObjectMapper objectMapper = new ObjectMapper();
    @Value("${sepay.webhook-api-key:}")
    private String webhookApiKey;

    public SePayWebhookController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> webhook(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody ReqSePayWebhookDTO payload
    ) {
        // SePay coi "success" là ĐÃ NHẬN webhook thành công, KHÔNG phải "giao
        // dịch này khớp 1 booking đang chờ trả" — thiếu field này hoặc sai định
        // dạng thì SePay coi là gửi THẤT BẠI và tự động gọi lại tới 7 lần trong
        // ~33 phút (xem tài liệu SePay mục Webhooks). Vì vậy mọi nhánh BÊN DƯỚI
        // (kể cả "bỏ qua") đều phải trả đúng {"success": true}, chỉ riêng sai
        // API key mới coi là lỗi thật (401, không có "success").
        //
        // QUAN TRỌNG: trả về String (không phải Map/DTO) — FormatResponse
        // (@ControllerAdvice bọc response chung toàn backend, xem
        // util/FormatResponse.java) bọc MỌI response thành {data, message,
        // statuscode}, trừ khi body sẵn là String/Resource. SePay chỉ đọc đúng
        // tầng ngoài cùng của JSON nên phải né vòng bọc đó — StripeController
        // .webhook() cũng né bằng đúng cách này (trả "OK" dạng String).
        if (!isAuthorized(authorization)) {
            return json(HttpStatus.UNAUTHORIZED, result(false, "invalid api key", null));
        }

        // Chỉ xử lý tiền VÀO; "out" (tiền ra khỏi tài khoản, vd hoàn tiền thủ
        // công) không liên quan tới xác nhận đã trả.
        if (!"in".equalsIgnoreCase(payload.getTransferType())) {
            return json(HttpStatus.OK, result(true, "ignored: not an incoming transfer", null));
        }

        Long bookingId = SePayBookingRef.extract(payload.getContent());
        if (bookingId == null) {
            // Giao dịch thật nhưng không khớp mẫu nội dung nào — có thể khách tự
            // chuyển ngoài luồng đặt phòng. Vẫn success=true (đã nhận đúng webhook
            // rồi), chỉ là không có booking nào để xử lý.
            return json(HttpStatus.OK, result(true, "ignored: no booking reference found in content", null));
        }

        SePayWebhookResult outcome = bookingService.markPaidIfAmountMatches(bookingId, payload.getTransferAmount());
        return json(HttpStatus.OK, result(true, outcome.name(), bookingId));
    }

    private boolean isAuthorized(String authorization) {
        // .env chưa điền webhookApiKey (rỗng) thì KHÔNG coi là "khớp mọi request"
        // — chặn hẳn thay vì mở toang, tới khi nào điền key thật mới nhận webhook.
        return !webhookApiKey.isBlank() && authorization != null
                && authorization.equals("Apikey " + webhookApiKey);
    }

    // "success" là field DUY NHẤT SePay thật sự đọc để biết lần gửi này có
    // tính là thành công không — các field còn lại (outcome/bookingId) chỉ để
    // tiện xem trong "Delivery logs" trên dashboard SePay lúc debug.
    private Map<String, Object> result(boolean success, String outcome, Long bookingId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", success);
        body.put("outcome", outcome);
        if (bookingId != null) {
            body.put("bookingId", bookingId);
        }
        return body;
    }

    private ResponseEntity<String> json(HttpStatus status, Map<String, Object> body) {
        try {
            return ResponseEntity.status(status)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(objectMapper.writeValueAsString(body));
        } catch (Exception e) {
            // Không thể xảy ra với 1 Map<String,Object> chỉ chứa String/Boolean/
            // Long — giữ fallback cho chắc, tránh 500 không rõ lý do.
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("{\"success\":false}");
        }
    }
}
