package com.Mini_OTA.rebuild.scheduler;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.service.BookingExpirationService;
import com.Mini_OTA.rebuild.service.BookingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Cron job: docs/modules/scheduler/Cronbookingremake.md — quét booking hết
// hạn, 1 booking lỗi không chặn cả lượt.
@ExtendWith(MockitoExtension.class)
public class BookingSchedulerTest {
    @Mock
    private BookingService bookingService;
    @Mock
    private BookingExpirationService bookingExpirationService;
    @InjectMocks
    private BookingScheduler bookingScheduler;

    private Booking booking(long id) {
        Booking booking = new Booking();
        booking.setId(id);
        return booking;
    }

    @Test
    void cancelExpiredBookings_processesEveryExpiredBooking() {
        Booking first = booking(1L);
        Booking second = booking(2L);
        when(bookingService.getAllExpiredPending()).thenReturn(List.of(first, second));

        bookingScheduler.cancelExpiredBookings();

        verify(bookingExpirationService).process(first);
        verify(bookingExpirationService).process(second);
    }

    @Test
    void cancelExpiredBookings_noExpiredBooking_doesNothing() {
        when(bookingService.getAllExpiredPending()).thenReturn(List.of());

        bookingScheduler.cancelExpiredBookings();

        verify(bookingExpirationService, never()).process(any());
    }

    @Test
    void cancelExpiredBookings_oneFailure_doesNotStopOthers() {
        Booking first = booking(1L);
        Booking second = booking(2L);
        when(bookingService.getAllExpiredPending()).thenReturn(List.of(first, second));
        doThrow(new RuntimeException("db down")).when(bookingExpirationService).process(first);

        bookingScheduler.cancelExpiredBookings();

        verify(bookingExpirationService).process(second);
    }

    @Test
    void reconcilePayments_reconcilesEveryCandidate_evenIfOneFails() {
        Booking first = booking(1L);
        Booking second = booking(2L);
        when(bookingExpirationService.getReconcileCandidates()).thenReturn(List.of(first, second));
        doThrow(new RuntimeException("boom")).when(bookingExpirationService).reconcile(first);

        bookingScheduler.reconcilePayments();

        verify(bookingExpirationService).reconcile(second);
    }
}
