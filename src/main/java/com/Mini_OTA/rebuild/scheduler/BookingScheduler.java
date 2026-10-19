package com.Mini_OTA.rebuild.scheduler;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.service.BookingExpirationService;
import com.Mini_OTA.rebuild.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class BookingScheduler {
    private final BookingService bookingService;
    private final BookingExpirationService bookingExpirationService;

    // 30s/lần, fixedDelay để 2 lượt quét không bao giờ chạy chồng nhau.
    // Thread của scheduler không có JWT — BookingExpirationService không check
    // quyền. Hỏi Stripe trạng thái PaymentIntent trước khi huỷ (xem
    // docs/modules/scheduler/Cronbookingremake.md).
    @Scheduled(fixedDelay = 30000)
    public void cancelExpiredBookings() {
        List<Booking> bookingList = this.bookingService.getAllExpiredPending();
        for (Booking booking : bookingList) {
            try {
                this.bookingExpirationService.process(booking);
            } catch (Exception e) {
                // 1 booking lỗi không được chặn cả lượt — lượt sau quét lại.
                System.out.println("Cancel expired booking " + booking.getId() + " failed: " + e.getMessage());
            }
        }
    }

    // Đối soát (không phải cron huỷ thứ 2): booking PROCESSING không còn nằm
    // trong query hết hạn ở trên + capture kẹt IN_PROGRESS (webhook bị miss,
    // server chết giữa lúc capture) — xem Webhook.md mục 11.
    @Scheduled(fixedDelay = 300000)
    public void reconcilePayments() {
        System.out.println("Reconcile payments");
        List<Booking> bookingList = this.bookingExpirationService.getReconcileCandidates();
        for (Booking booking : bookingList) {
            try {
                this.bookingExpirationService.reconcile(booking);
            } catch (Exception e) {
                System.out.println("Reconcile booking " + booking.getId() + " failed: " + e.getMessage());
            }
        }
        // Booking đã huỷ nhưng Stripe vẫn authorize/succeeded -> REFUND_PENDING
        // hoặc nhả tiền giữ, không bao giờ mở lại booking.
        for (Booking booking : this.bookingExpirationService.getCancelledCandidates()) {
            try {
                this.bookingExpirationService.checkCancelled(booking);
            } catch (Exception e) {
                System.out.println("Check cancelled booking " + booking.getId() + " failed: " + e.getMessage());
            }
        }
        System.out.println("Reconcile payments done");
    }
}
