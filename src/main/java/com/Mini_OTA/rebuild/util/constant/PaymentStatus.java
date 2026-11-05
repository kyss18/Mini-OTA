package com.Mini_OTA.rebuild.util.constant;

public enum PaymentStatus {
    Pending, Completed, Cancelled,
    // Stripe đang xử lý tiền (PaymentIntent processing) hoặc đã authorize
    // nhưng chưa capture (requires_capture) — booking hết hạn cũng KHÔNG được
    // huỷ, vẫn giữ phòng (xem docs/modules/scheduler/Cronbookingremake.md).
    PROCESSING,
    // Khách trả tiền SAU khi booking đã bị huỷ (cron hết hạn thắng webhook) —
    // tiền đã vào nhưng không còn booking, chờ hoàn tiền thủ công.
    REFUND_PENDING,
    REFUNDED
}
