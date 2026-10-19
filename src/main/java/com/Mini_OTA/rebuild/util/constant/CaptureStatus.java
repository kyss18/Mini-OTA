package com.Mini_OTA.rebuild.util.constant;

// Trạng thái capture tiền Stripe (capture_method=manual) — tách riêng khỏi
// PaymentStatus để webhook trùng / cron biết đang có 1 lượt capture chạy dở
// (xem docs/modules/Payment/Stripe/Webhook.md mục 4). null trong DB = NOT_STARTED.
public enum CaptureStatus {
    NOT_STARTED,
    IN_PROGRESS,
    SUCCEEDED,
    FAILED,
    // Cron đang gọi Stripe cancel() cho booking hết hạn — claimCapture() từ
    // chối trong lúc này để huỷ và capture không chạy đè nhau (xem
    // docs/modules/Payment/Stripe/AuthenticationPayment.md mục 7).
    CANCELLING
}
