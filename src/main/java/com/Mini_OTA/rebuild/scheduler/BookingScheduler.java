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

    @Scheduled(fixedDelay = 30000)
    public void cancelExpiredBookings() {
        List<Booking> bookingList = this.bookingService.getAllExpiredPending();
        for (Booking booking : bookingList) {
            try {
                this.bookingExpirationService.process(booking);
            } catch (Exception e) {
                System.out.println("Cancel expired booking " + booking.getId() + " failed: " + e.getMessage());
            }
        }
    }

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
