package com.Mini_OTA.rebuild.util.constant;

public enum PaymentStatus {
    Pending, Completed, Cancelled,
    // Khách trả tiền SAU khi booking đã bị huỷ (cron hết hạn thắng webhook) —
    // tiền đã vào nhưng không còn booking, chờ hoàn tiền thủ công.
    REFUND_PENDING,
    REFUNDED
}
