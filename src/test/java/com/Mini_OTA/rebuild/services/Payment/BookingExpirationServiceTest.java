package com.Mini_OTA.rebuild.services.Payment;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.service.BookingExpirationService;
import com.Mini_OTA.rebuild.service.CaptureTransactionService;
import com.Mini_OTA.rebuild.service.StripePaymentService;
import com.Mini_OTA.rebuild.service.StripeWebhookService;
import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.stripe.exception.ApiConnectionException;
import com.stripe.exception.InvalidRequestException;
import com.stripe.model.PaymentIntent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// docs/modules/scheduler/Cronbookingremake.md — từng nhánh trạng thái
// PaymentIntent của booking hết hạn.
@ExtendWith(MockitoExtension.class)
public class BookingExpirationServiceTest {
    private static final String PI = "pi_123";

    @Mock
    private StripePaymentService stripePaymentService;
    @Mock
    private CaptureTransactionService captureTransactionService;
    @Mock
    private StripeWebhookService stripeWebhookService;
    @Mock
    private BookingRepository bookingRepository;
    @InjectMocks
    private BookingExpirationService bookingExpirationService;

    private Booking booking(String paymentIntentId) {
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setPaymentStatus(PaymentStatus.Pending);
        booking.setStripePaymentId(paymentIntentId);
        booking.setAmount(new BigDecimal("100.00"));
        booking.setExpirationTime(LocalDateTime.now().minusMinutes(1));
        return booking;
    }

    private PaymentIntent intent(String status) {
        PaymentIntent intent = new PaymentIntent();
        intent.setId(PI);
        intent.setStatus(status);
        intent.setAmount(10000L);
        intent.setCurrency("usd");
        intent.setMetadata(Map.of("bookingId", "1"));
        return intent;
    }

    private InvalidRequestException statusChanged() {
        return new InvalidRequestException("intent status changed", null, null, "payment_intent_unexpected_state", 400, null);
    }

    @Test
    void process_noIntentAnywhere_cancels() throws Exception {
        when(stripePaymentService.findByBookingId(1L)).thenReturn(Optional.empty());

        bookingExpirationService.process(booking(null));

        verify(captureTransactionService).cancelIfEligible(1L, null);
    }

    @Test
    void process_unsavedIntentRecovered_evaluatesIt() throws Exception {
        when(stripePaymentService.findByBookingId(1L)).thenReturn(Optional.of(intent("processing")));
        when(captureTransactionService.adoptPaymentIntentId(1L, PI)).thenReturn(true);

        bookingExpirationService.process(booking(null));

        verify(captureTransactionService).markProcessing(1L, PI);
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"requires_payment_method", "requires_action", "requires_confirmation"})
    void process_cancelableIntent_cancelsOnStripeThenBooking(String status) throws Exception {
        when(stripePaymentService.retrieve(PI)).thenReturn(intent(status));
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking(PI)));
        when(stripePaymentService.cancel(PI, 1L)).thenReturn(intent("canceled"));

        bookingExpirationService.process(booking(PI));

        verify(stripePaymentService).cancel(PI, 1L);
        verify(captureTransactionService).cancelIfEligible(1L, PI);
    }

    @ParameterizedTest
    @ValueSource(strings = {"processing", "requires_capture"})
    void process_processingOrAuthorized_markProcessingWithoutCancel(String status) throws Exception {
        when(stripePaymentService.retrieve(PI)).thenReturn(intent(status));

        bookingExpirationService.process(booking(PI));

        verify(captureTransactionService).markProcessing(1L, PI);
        verify(stripePaymentService, never()).cancel(anyString(), anyLong());
        verify(stripePaymentService, never()).capture(anyString(), anyLong());
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    @Test
    void process_succeeded_verifiedThenCompleted() throws Exception {
        Booking booking = booking(PI);
        PaymentIntent intent = intent("succeeded");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);
        when(stripePaymentService.verify(booking, intent)).thenReturn(true);

        bookingExpirationService.process(booking);

        verify(captureTransactionService).finalizePaid(1L, PI);
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    @Test
    void process_succeededButMismatch_noChange() throws Exception {
        Booking booking = booking(PI);
        PaymentIntent intent = intent("succeeded");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);
        when(stripePaymentService.verify(booking, intent)).thenReturn(false);

        bookingExpirationService.process(booking);

        verify(captureTransactionService, never()).finalizePaid(anyLong(), anyString());
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    @Test
    void process_alreadyCanceled_cancelsBooking() throws Exception {
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("canceled"));

        bookingExpirationService.process(booking(PI));

        verify(captureTransactionService).cancelIfEligible(1L, PI);
        verify(stripePaymentService, never()).cancel(anyString(), anyLong());
    }

    @Test
    void process_cancelRejectedBecausePaid_completesInsteadOfCancel() throws Exception {
        Booking booking = booking(PI);
        PaymentIntent succeeded = intent("succeeded");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("requires_action"), succeeded);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking(PI)));
        when(stripePaymentService.cancel(PI, 1L)).thenThrow(statusChanged());
        when(stripePaymentService.verify(booking, succeeded)).thenReturn(true);

        bookingExpirationService.process(booking);

        verify(captureTransactionService).finalizePaid(1L, PI);
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    @Test
    void process_stripeError_noChange() throws Exception {
        when(stripePaymentService.retrieve(PI)).thenThrow(new ApiConnectionException("timeout"));

        bookingExpirationService.process(booking(PI));

        verifyNoInteractions(captureTransactionService);
    }

    @Test
    void process_unknownStatus_noChange() throws Exception {
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("some_new_status"));

        bookingExpirationService.process(booking(PI));

        verifyNoInteractions(captureTransactionService);
    }

    @Test
    void process_activeCaptureClaim_doesNotCancelIntent() throws Exception {
        Booking claimed = booking(PI);
        claimed.setCaptureStatus(CaptureStatus.IN_PROGRESS);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("requires_confirmation"));
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(claimed));

        bookingExpirationService.process(booking(PI));

        verify(stripePaymentService, never()).cancel(anyString(), anyLong());
        verifyNoInteractions(captureTransactionService);
    }

    @Test
    void reconcile_stuckCapture_retriesWithClaim() throws Exception {
        Booking booking = booking(PI);
        booking.setPaymentStatus(PaymentStatus.PROCESSING);
        booking.setCaptureStatus(CaptureStatus.IN_PROGRESS);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("requires_capture"));
        when(captureTransactionService.reclaimStuckCapture(any(), any(), any())).thenReturn(true);

        bookingExpirationService.reconcile(booking);

        verify(stripeWebhookService).captureClaimed(1L, PI);
    }

    @Test
    void reconcile_missedCapturableWebhook_runsCaptureFlow() throws Exception {
        Booking booking = booking(PI);
        booking.setPaymentStatus(PaymentStatus.PROCESSING);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("requires_capture"));

        bookingExpirationService.reconcile(booking);

        verify(stripeWebhookService).onCapturable(PI);
    }
}
