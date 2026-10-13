package com.Mini_OTA.rebuild.scheduler;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class BookingScheduler {
    private final BookingService bookingService;

    // 30s/lần, fixedDelay để 2 lượt quét không bao giờ chạy chồng nhau.
    // Dùng cancelExpired (không check quyền) thay vì cancel(id) — thread của
    // scheduler không có JWT.
    @Scheduled(fixedDelay = 30000)
    public void cancelExpiredBookings() {
        List<Booking> bookingList = this.bookingService.getAllExpiredPending();
        for (Booking booking : bookingList) {
            try {
                this.bookingService.cancelExpired(booking);
            } catch (Exception e) {
                // 1 booking lỗi không được chặn cả lượt — lượt sau quét lại.
                System.out.println("Cancel expired booking " + booking.getId() + " failed: " + e.getMessage());
            }
        }
    }
}
