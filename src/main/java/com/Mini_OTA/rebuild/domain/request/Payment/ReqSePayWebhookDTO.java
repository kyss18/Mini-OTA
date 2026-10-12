package com.Mini_OTA.rebuild.domain.request.Payment;

import lombok.Data;

import java.math.BigDecimal;

// Khớp đúng payload thật SePay gửi tới webhook (JSON, POST) — chỉ khai báo các
// field dùng tới, Jackson tự bỏ qua field lạ. Tham khảo tài liệu SePay mục
// "Cấu hình Webhooks". transferAmount là số tiền thật của giao dịch, content
// là nội dung chuyển khoản (nơi mình nhúng mã "DH<bookingId>").
@Data
public class ReqSePayWebhookDTO {
    private Long id;
    private String gateway;
    private String transactionDate;
    private String accountNumber;
    private String content;
    private String transferType; // "in" | "out" — chỉ xử lý "in"
    private BigDecimal transferAmount;
    private BigDecimal accumulated;
    private String referenceCode;
    private String description;
}
