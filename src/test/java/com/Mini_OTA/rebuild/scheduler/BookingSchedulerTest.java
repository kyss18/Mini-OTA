package com.Mini_OTA.rebuild.scheduler;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.service.BookingExpirationService;
import com.Mini_OTA.rebuild.service.BookingService;
import com.Mini_OTA.rebuild.service.CaptureTransactionService;
import com.Mini_OTA.rebuild.service.RoomCalendarService;
import com.Mini_OTA.rebuild.service.StripePaymentService;
import com.Mini_OTA.rebuild.service.StripeWebhookService;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    // Room calendar (docs/modules/Booking/RoomCalendar.md mục 4): booking hết hạn
    // bị cron huỷ thì các đêm của nó được trả lại (release). Dùng
    // BookingExpirationService + CaptureTransactionService thật, chỉ mock repo,
    // Stripe và RoomCalendarService.
    @Test
    void cancelExpiredBookings_expiredWithoutIntent_releasesRoomCalendar() throws Exception {
        BookingRepository bookingRepository = org.mockito.Mockito.mock(BookingRepository.class);
        RoomCalendarService roomCalendarService = org.mockito.Mockito.mock(RoomCalendarService.class);
        StripePaymentService stripePaymentService = org.mockito.Mockito.mock(StripePaymentService.class);
        CaptureTransactionService capture = new CaptureTransactionService(bookingRepository, roomCalendarService);
        BookingExpirationService expiration = new BookingExpirationService(stripePaymentService, capture,
                org.mockito.Mockito.mock(StripeWebhookService.class), bookingRepository);
        BookingScheduler scheduler = new BookingScheduler(bookingService, expiration);

        Booking expired = booking(1L);
        expired.setPaymentStatus(PaymentStatus.Pending);
        expired.setExpirationTime(LocalDateTime.now().minusMinutes(10));
        when(bookingService.getAllExpiredPending()).thenReturn(List.of(expired));
        when(stripePaymentService.findByBookingId(1L)).thenReturn(Optional.empty());
        when(bookingRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(expired));

        scheduler.cancelExpiredBookings();

        assertEquals(PaymentStatus.Cancelled, expired.getPaymentStatus());
        verify(roomCalendarService).release(expired);
    }
}
