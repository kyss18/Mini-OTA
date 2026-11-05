package com.Mini_OTA.rebuild.util.constant;

// Kết quả xử lý 1 lần gọi webhook SePay — tách riêng khỏi boolean để log/trả
// response rõ ràng hơn khi debug (SePay có thể gọi lại cùng 1 giao dịch nhiều
// lần, "đã trả từ trước" và "vừa đánh dấu trả" cần phân biệt được).
public enum SePayWebhookResult {
    MARKED_PAID,       // Pending -> Completed thành công ở đúng lần gọi này
    ALREADY_PAID,      // Đã Completed từ trước (webhook gọi lại/trùng) — không làm gì, không phải lỗi
    AMOUNT_MISMATCH,   // Đúng booking, đang Pending, nhưng số tiền chuyển không đủ
    NOT_PENDING,       // Booking tồn tại nhưng không ở trạng thái chờ trả (vd đã Cancelled)
    BOOKING_NOT_FOUND,
    REFUND_PENDING     // Booking đã Cancelled (vd cron huỷ vì hết hạn) mà tiền vẫn về — chuyển sang chờ hoàn tiền
}
