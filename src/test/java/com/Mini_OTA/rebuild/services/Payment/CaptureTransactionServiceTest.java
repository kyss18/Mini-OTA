package com.Mini_OTA.rebuild.services.Payment;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.service.CaptureTransactionService;
import com.Mini_OTA.rebuild.service.RoomCalendarService;
import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// docs/modules/Payment/Stripe/Webhook.md mục 4/6/7/10/12 — chuyển trạng thái
// khi đang giữ lock (findByIdForUpdate).
@ExtendWith(MockitoExtension.class)
public class CaptureTransactionServiceTest {
    private static final String PI = "pi_123";

    @Mock
    private BookingRepository bookingRepository;
    // Room calendar (docs/modules/Booking/RoomCalendar.md mục 4): mặc định mọi
    // đêm vẫn còn -> confirm() = true. Ca thiếu đêm nằm ở RoomCalendarLocalTest.
    @Mock
    private RoomCalendarService roomCalendarService;
    @InjectMocks
    private CaptureTransactionService captureTransactionService;

    @BeforeEach
    void calendarStillHoldsEveryNight() {
        lenient().when(roomCalendarService.confirm(any())).thenReturn(true);
    }

    private Booking booking(PaymentStatus status, CaptureStatus captureStatus) {
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setPaymentStatus(status);
        booking.setCaptureStatus(captureStatus);
        booking.setStripePaymentId(PI);
        booking.setAmount(new BigDecimal("100.00"));
        booking.setExpirationTime(LocalDateTime.now().minusMinutes(1));
        when(bookingRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(booking));
        return booking;
    }

    @Test
    void claimCapture_notStarted_becomesInProgress() {
        Booking booking = booking(PaymentStatus.Pending, CaptureStatus.NOT_STARTED);

        assertTrue(captureTransactionService.claimCapture(1L, PI));
        assertEquals(CaptureStatus.IN_PROGRESS, booking.getCaptureStatus());
        assertNotNull(booking.getCaptureStartedAt());
        verify(bookingRepository).save(booking);
    }

    @Test
    void claimCapture_nullCaptureStatus_treatedAsNotStarted() {
        Booking booking = booking(PaymentStatus.PROCESSING, null);

        assertTrue(captureTransactionService.claimCapture(1L, PI));
        assertEquals(CaptureStatus.IN_PROGRESS, booking.getCaptureStatus());
    }

    @Test
    void claimCapture_alreadyInProgress_skips() {
        booking(PaymentStatus.PROCESSING, CaptureStatus.IN_PROGRESS);

        assertFalse(captureTransactionService.claimCapture(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void claimCapture_alreadySucceeded_skips() {
        booking(PaymentStatus.Completed, CaptureStatus.SUCCEEDED);

        assertFalse(captureTransactionService.claimCapture(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void claimCapture_cancelledBooking_skips() {
        booking(PaymentStatus.Cancelled, CaptureStatus.NOT_STARTED);

        assertFalse(captureTransactionService.claimCapture(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void claimCapture_intentMismatch_skips() {
        booking(PaymentStatus.Pending, CaptureStatus.NOT_STARTED);

        assertFalse(captureTransactionService.claimCapture(1L, "pi_other"));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void finalizePaid_processing_becomesCompleted() {
        Booking booking = booking(PaymentStatus.PROCESSING, CaptureStatus.IN_PROGRESS);

        assertTrue(captureTransactionService.finalizePaid(1L, PI));
        assertEquals(PaymentStatus.Completed, booking.getPaymentStatus());
        assertEquals(CaptureStatus.SUCCEEDED, booking.getCaptureStatus());
    }

    @Test
    void finalizePaid_alreadyCompleted_isNoOp() {
        booking(PaymentStatus.Completed, CaptureStatus.SUCCEEDED);

        assertFalse(captureTransactionService.finalizePaid(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void finalizePaid_cancelledBooking_becomesRefundPending() {
        Booking booking = booking(PaymentStatus.Cancelled, CaptureStatus.NOT_STARTED);

        captureTransactionService.finalizePaid(1L, PI);

        assertEquals(PaymentStatus.REFUND_PENDING, booking.getPaymentStatus());
        assertEquals(CaptureStatus.SUCCEEDED, booking.getCaptureStatus());
    }

    @Test
    void cancelIfEligible_pending_becomesCancelled() {
        Booking booking = booking(PaymentStatus.Pending, null);

        assertTrue(captureTransactionService.cancelIfEligible(1L, PI));
        assertEquals(PaymentStatus.Cancelled, booking.getPaymentStatus());
    }

    @Test
    void cancelIfEligible_captureInProgress_skips() {
        Booking booking = booking(PaymentStatus.PROCESSING, CaptureStatus.IN_PROGRESS);

        assertFalse(captureTransactionService.cancelIfEligible(1L, PI));
        assertEquals(PaymentStatus.PROCESSING, booking.getPaymentStatus());
    }

    @Test
    void cancelIfEligible_completed_skips() {
        Booking booking = booking(PaymentStatus.Completed, CaptureStatus.SUCCEEDED);

        assertFalse(captureTransactionService.cancelIfEligible(1L, PI));
        assertEquals(PaymentStatus.Completed, booking.getPaymentStatus());
    }

    @Test
    void cancelIfEligible_noIntentOnBooking_cancelsWithNullIntent() {
        Booking booking = booking(PaymentStatus.Pending, null);
        booking.setStripePaymentId(null);

        assertTrue(captureTransactionService.cancelIfEligible(1L, null));
        assertEquals(PaymentStatus.Cancelled, booking.getPaymentStatus());
    }

    @Test
    void cancelIfEligible_intentAdoptedMeanwhile_skips() {
        // Cron query lúc booking chưa có intent, giữa chừng khách đã tạo intent.
        Booking booking = booking(PaymentStatus.Pending, null);

        assertFalse(captureTransactionService.cancelIfEligible(1L, null));
        assertEquals(PaymentStatus.Pending, booking.getPaymentStatus());
    }

    @Test
    void revertToPending_processing_becomesPending() {
        Booking booking = booking(PaymentStatus.PROCESSING, null);

        assertTrue(captureTransactionService.revertToPending(1L, PI));
        assertEquals(PaymentStatus.Pending, booking.getPaymentStatus());
    }

    @Test
    void reclaimStuckCapture_onlyWhenOlderThanCutoff() {
        Booking booking = booking(PaymentStatus.PROCESSING, CaptureStatus.IN_PROGRESS);
        booking.setCaptureStartedAt(LocalDateTime.now().minusMinutes(1));

        assertFalse(captureTransactionService.reclaimStuckCapture(1L, PI, LocalDateTime.now().minusMinutes(5)));

        booking.setCaptureStartedAt(LocalDateTime.now().minusMinutes(10));
        assertTrue(captureTransactionService.reclaimStuckCapture(1L, PI, LocalDateTime.now().minusMinutes(5)));
    }

    @Test
    void reclaimStuckCapture_resetsCaptureStartedAt() {
        Booking booking = booking(PaymentStatus.PROCESSING, CaptureStatus.IN_PROGRESS);
        LocalDateTime stuckAt = LocalDateTime.now().minusMinutes(10);
        booking.setCaptureStartedAt(stuckAt);

        assertTrue(captureTransactionService.reclaimStuckCapture(1L, PI, LocalDateTime.now().minusMinutes(5)));
        assertTrue(booking.getCaptureStartedAt().isAfter(stuckAt));
        assertEquals(CaptureStatus.IN_PROGRESS, booking.getCaptureStatus());
        verify(bookingRepository).save(booking);
    }

    @Test
    void reclaimStuckCapture_notInProgress_skips() {
        Booking booking = booking(PaymentStatus.Completed, CaptureStatus.SUCCEEDED);
        booking.setCaptureStartedAt(LocalDateTime.now().minusMinutes(10));

        assertFalse(captureTransactionService.reclaimStuckCapture(1L, PI, LocalDateTime.now().minusMinutes(5)));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void reclaimStuckCapture_nullCaptureStartedAt_skips() {
        booking(PaymentStatus.PROCESSING, CaptureStatus.IN_PROGRESS);

        assertFalse(captureTransactionService.reclaimStuckCapture(1L, PI, LocalDateTime.now().minusMinutes(5)));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void claimCapture_bookingNotFound_skips() {
        when(bookingRepository.findByIdForUpdate(1L)).thenReturn(Optional.empty());

        assertFalse(captureTransactionService.claimCapture(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void claimCapture_nullIntent_skips() {
        booking(PaymentStatus.Pending, CaptureStatus.NOT_STARTED);

        assertFalse(captureTransactionService.claimCapture(1L, null));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void claimCapture_previousCaptureFailed_skips() {
        booking(PaymentStatus.PROCESSING, CaptureStatus.FAILED);

        assertFalse(captureTransactionService.claimCapture(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void finalizePaid_pending_becomesCompleted() {
        Booking booking = booking(PaymentStatus.Pending, null);

        assertTrue(captureTransactionService.finalizePaid(1L, PI));
        assertEquals(PaymentStatus.Completed, booking.getPaymentStatus());
        assertEquals(CaptureStatus.SUCCEEDED, booking.getCaptureStatus());
        verify(bookingRepository).save(booking);
    }

    @Test
    void finalizePaid_completedButCaptureNotSucceeded_fixesCaptureStatus() {
        Booking booking = booking(PaymentStatus.Completed, CaptureStatus.IN_PROGRESS);

        assertFalse(captureTransactionService.finalizePaid(1L, PI));
        assertEquals(PaymentStatus.Completed, booking.getPaymentStatus());
        assertEquals(CaptureStatus.SUCCEEDED, booking.getCaptureStatus());
        verify(bookingRepository).save(booking);
    }

    @Test
    void finalizePaid_cancelledBooking_returnsTrue() {
        booking(PaymentStatus.Cancelled, CaptureStatus.NOT_STARTED);

        assertTrue(captureTransactionService.finalizePaid(1L, PI));
        verify(bookingRepository).save(any());
    }

    @Test
    void finalizePaid_refundPending_isNoOp() {
        Booking booking = booking(PaymentStatus.REFUND_PENDING, CaptureStatus.SUCCEEDED);

        assertFalse(captureTransactionService.finalizePaid(1L, PI));
        assertEquals(PaymentStatus.REFUND_PENDING, booking.getPaymentStatus());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void finalizePaid_intentMismatch_skips() {
        Booking booking = booking(PaymentStatus.PROCESSING, CaptureStatus.IN_PROGRESS);

        assertFalse(captureTransactionService.finalizePaid(1L, "pi_other"));
        assertEquals(PaymentStatus.PROCESSING, booking.getPaymentStatus());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void markProcessing_pending_becomesProcessing() {
        Booking booking = booking(PaymentStatus.Pending, null);

        assertTrue(captureTransactionService.markProcessing(1L, PI));
        assertEquals(PaymentStatus.PROCESSING, booking.getPaymentStatus());
        verify(bookingRepository).save(booking);
    }

    @Test
    void markProcessing_alreadyProcessing_skips() {
        booking(PaymentStatus.PROCESSING, null);

        assertFalse(captureTransactionService.markProcessing(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void markProcessing_cancelled_skips() {
        Booking booking = booking(PaymentStatus.Cancelled, null);

        assertFalse(captureTransactionService.markProcessing(1L, PI));
        assertEquals(PaymentStatus.Cancelled, booking.getPaymentStatus());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void markProcessing_intentMismatch_skips() {
        Booking booking = booking(PaymentStatus.Pending, null);

        assertFalse(captureTransactionService.markProcessing(1L, "pi_other"));
        assertEquals(PaymentStatus.Pending, booking.getPaymentStatus());
    }

    @Test
    void cancelIfEligible_processingWithFailedCapture_becomesCancelled() {
        Booking booking = booking(PaymentStatus.PROCESSING, CaptureStatus.FAILED);

        assertTrue(captureTransactionService.cancelIfEligible(1L, PI));
        assertEquals(PaymentStatus.Cancelled, booking.getPaymentStatus());
        verify(bookingRepository).save(booking);
    }

    @Test
    void cancelIfEligible_bookingNotFound_skips() {
        when(bookingRepository.findByIdForUpdate(1L)).thenReturn(Optional.empty());

        assertFalse(captureTransactionService.cancelIfEligible(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void cancelIfEligible_intentMismatch_skips() {
        Booking booking = booking(PaymentStatus.Pending, null);

        assertFalse(captureTransactionService.cancelIfEligible(1L, "pi_other"));
        assertEquals(PaymentStatus.Pending, booking.getPaymentStatus());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void cancelIfEligible_alreadyCancelled_skips() {
        booking(PaymentStatus.Cancelled, null);

        assertFalse(captureTransactionService.cancelIfEligible(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void revertToPending_pending_skips() {
        booking(PaymentStatus.Pending, null);

        assertFalse(captureTransactionService.revertToPending(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void revertToPending_captureInProgress_skips() {
        Booking booking = booking(PaymentStatus.PROCESSING, CaptureStatus.IN_PROGRESS);

        assertFalse(captureTransactionService.revertToPending(1L, PI));
        assertEquals(PaymentStatus.PROCESSING, booking.getPaymentStatus());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void revertToPending_captureSucceeded_skips() {
        Booking booking = booking(PaymentStatus.PROCESSING, CaptureStatus.SUCCEEDED);

        assertFalse(captureTransactionService.revertToPending(1L, PI));
        assertEquals(PaymentStatus.PROCESSING, booking.getPaymentStatus());
    }

    @Test
    void revertToPending_captureFailed_becomesPending() {
        Booking booking = booking(PaymentStatus.PROCESSING, CaptureStatus.FAILED);

        assertTrue(captureTransactionService.revertToPending(1L, PI));
        assertEquals(PaymentStatus.Pending, booking.getPaymentStatus());
        verify(bookingRepository).save(booking);
    }

    @Test
    void adoptPaymentIntentId_noIntentYet_adopts() {
        Booking booking = booking(PaymentStatus.Pending, null);
        booking.setStripePaymentId(null);

        assertTrue(captureTransactionService.adoptPaymentIntentId(1L, PI));
        assertEquals(PI, booking.getStripePaymentId());
        verify(bookingRepository).save(booking);
    }

    @Test
    void adoptPaymentIntentId_sameIntent_returnsTrueWithoutSave() {
        booking(PaymentStatus.Pending, null);

        assertTrue(captureTransactionService.adoptPaymentIntentId(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void adoptPaymentIntentId_differentIntent_doesNotOverwrite() {
        Booking booking = booking(PaymentStatus.Pending, null);

        assertFalse(captureTransactionService.adoptPaymentIntentId(1L, "pi_other"));
        assertEquals(PI, booking.getStripePaymentId());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void adoptPaymentIntentId_bookingNotFound_returnsFalse() {
        when(bookingRepository.findByIdForUpdate(1L)).thenReturn(Optional.empty());

        assertFalse(captureTransactionService.adoptPaymentIntentId(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void markCaptureFailed_inProgress_becomesFailed() {
        Booking booking = booking(PaymentStatus.PROCESSING, CaptureStatus.IN_PROGRESS);

        assertTrue(captureTransactionService.markCaptureFailed(1L, PI));
        assertEquals(CaptureStatus.FAILED, booking.getCaptureStatus());
        assertEquals(PaymentStatus.PROCESSING, booking.getPaymentStatus());
        verify(bookingRepository).save(booking);
    }

    @Test
    void markCaptureFailed_succeeded_skips() {
        Booking booking = booking(PaymentStatus.Completed, CaptureStatus.SUCCEEDED);

        assertFalse(captureTransactionService.markCaptureFailed(1L, PI));
        assertEquals(CaptureStatus.SUCCEEDED, booking.getCaptureStatus());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void markCaptureFailed_notStarted_skips() {
        booking(PaymentStatus.Pending, null);

        assertFalse(captureTransactionService.markCaptureFailed(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void markCaptureFailed_intentMismatch_skips() {
        Booking booking = booking(PaymentStatus.PROCESSING, CaptureStatus.IN_PROGRESS);

        assertFalse(captureTransactionService.markCaptureFailed(1L, "pi_other"));
        assertEquals(CaptureStatus.IN_PROGRESS, booking.getCaptureStatus());
    }

    // ---------- Claim huỷ (CANCELLING) ----------

    @Test
    void claimCancel_pendingNotStarted_becomesCancelling() {
        Booking booking = booking(PaymentStatus.Pending, null);

        assertTrue(captureTransactionService.claimCancel(1L, PI));
        assertEquals(CaptureStatus.CANCELLING, booking.getCaptureStatus());
        assertNotNull(booking.getCaptureStartedAt());
    }

    @Test
    void claimCancel_alreadyCancelling_reclaimsForRetry() {
        Booking booking = booking(PaymentStatus.Pending, CaptureStatus.CANCELLING);

        assertTrue(captureTransactionService.claimCancel(1L, PI));
        assertEquals(CaptureStatus.CANCELLING, booking.getCaptureStatus());
    }

    @Test
    void claimCancel_captureInProgress_skips() {
        Booking booking = booking(PaymentStatus.Pending, CaptureStatus.IN_PROGRESS);

        assertFalse(captureTransactionService.claimCancel(1L, PI));
        assertEquals(CaptureStatus.IN_PROGRESS, booking.getCaptureStatus());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void claimCancel_processing_skips() {
        booking(PaymentStatus.PROCESSING, null);

        assertFalse(captureTransactionService.claimCancel(1L, PI));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void claimCancel_completed_skips() {
        booking(PaymentStatus.Completed, CaptureStatus.SUCCEEDED);

        assertFalse(captureTransactionService.claimCancel(1L, PI));
    }

    // #26: đang huỷ -> capture không được claim.
    @Test
    void claimCapture_whileCancelling_skips() {
        Booking booking = booking(PaymentStatus.Pending, CaptureStatus.CANCELLING);

        assertFalse(captureTransactionService.claimCapture(1L, PI));
        assertEquals(CaptureStatus.CANCELLING, booking.getCaptureStatus());
    }

    @Test
    void releaseCancelClaim_noCutoff_releases() {
        Booking booking = booking(PaymentStatus.Pending, CaptureStatus.CANCELLING);
        booking.setCaptureStartedAt(LocalDateTime.now());

        assertTrue(captureTransactionService.releaseCancelClaim(1L, PI, null));
        assertEquals(CaptureStatus.NOT_STARTED, booking.getCaptureStatus());
        assertNull(booking.getCaptureStartedAt());
    }

    @Test
    void releaseCancelClaim_freshClaimWithCutoff_keeps() {
        Booking booking = booking(PaymentStatus.Pending, CaptureStatus.CANCELLING);
        booking.setCaptureStartedAt(LocalDateTime.now());

        assertFalse(captureTransactionService.releaseCancelClaim(1L, PI, LocalDateTime.now().minusMinutes(5)));
        assertEquals(CaptureStatus.CANCELLING, booking.getCaptureStatus());
    }

    @Test
    void releaseCancelClaim_staleClaimWithCutoff_releases() {
        Booking booking = booking(PaymentStatus.Pending, CaptureStatus.CANCELLING);
        booking.setCaptureStartedAt(LocalDateTime.now().minusMinutes(10));

        assertTrue(captureTransactionService.releaseCancelClaim(1L, PI, LocalDateTime.now().minusMinutes(5)));
        assertEquals(CaptureStatus.NOT_STARTED, booking.getCaptureStatus());
    }

    @Test
    void releaseCancelClaim_notCancelling_noOp() {
        Booking booking = booking(PaymentStatus.Pending, CaptureStatus.IN_PROGRESS);

        assertFalse(captureTransactionService.releaseCancelClaim(1L, PI, null));
        assertEquals(CaptureStatus.IN_PROGRESS, booking.getCaptureStatus());
    }

    @Test
    void cancelIfEligible_cancelling_becomesCancelledAndResetsCapture() {
        Booking booking = booking(PaymentStatus.Pending, CaptureStatus.CANCELLING);

        assertTrue(captureTransactionService.cancelIfEligible(1L, PI));
        assertEquals(PaymentStatus.Cancelled, booking.getPaymentStatus());
        assertEquals(CaptureStatus.NOT_STARTED, booking.getCaptureStatus());
    }

    // Completed không bao giờ thành Cancelled.
    @Test
    void cancelIfEligible_completedCancelling_skips() {
        Booking booking = booking(PaymentStatus.Completed, CaptureStatus.SUCCEEDED);

        assertFalse(captureTransactionService.cancelIfEligible(1L, PI));
        assertEquals(PaymentStatus.Completed, booking.getPaymentStatus());
    }
}
