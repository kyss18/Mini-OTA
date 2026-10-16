package com.Mini_OTA.rebuild.services.Payment;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.service.CaptureTransactionService;
import com.Mini_OTA.rebuild.service.StripePaymentService;
import com.Mini_OTA.rebuild.service.StripeWebhookService;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.stripe.exception.ApiConnectionException;
import com.stripe.model.PaymentIntent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// docs/modules/Payment/Stripe/Webhook.md — điều phối capture, webhook trùng,
// lỗi Stripe khi capture.
@ExtendWith(MockitoExtension.class)
public class StripeWebhookServiceTest {
    private static final String PI = "pi_123";

    @Mock
    private StripePaymentService stripePaymentService;
    @Mock
    private CaptureTransactionService captureTransactionService;
    @Mock
    private BookingRepository bookingRepository;
    @InjectMocks
    private StripeWebhookService stripeWebhookService;

    private PaymentIntent intent(String status) {
        PaymentIntent intent = new PaymentIntent();
        intent.setId(PI);
        intent.setStatus(status);
        intent.setAmount(10000L);
        intent.setCurrency("usd");
        intent.setMetadata(Map.of("bookingId", "1"));
        return intent;
    }

    private Booking booking() {
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setPaymentStatus(PaymentStatus.Pending);
        booking.setStripePaymentId(PI);
        booking.setAmount(new BigDecimal("100.00"));
        when(bookingRepository.findByStripePaymentId(PI)).thenReturn(Optional.of(booking));
        return booking;
    }

    @Test
    void onCapturable_happyPath_claimsCapturesAndFinalizes() throws Exception {
        Booking booking = booking();
        PaymentIntent intent = intent("requires_capture");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);
        when(stripePaymentService.verify(booking, intent)).thenReturn(true);
        when(captureTransactionService.claimCapture(1L, PI)).thenReturn(true);
        when(stripePaymentService.capture(PI, 1L)).thenReturn(intent("succeeded"));

        stripeWebhookService.onCapturable(PI);

        verify(captureTransactionService).finalizePaid(1L, PI);
    }

    @Test
    void onCapturable_duplicateWebhook_doesNotCaptureAgain() throws Exception {
        Booking booking = booking();
        PaymentIntent intent = intent("requires_capture");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);
        when(stripePaymentService.verify(booking, intent)).thenReturn(true);
        when(captureTransactionService.claimCapture(1L, PI)).thenReturn(false);

        stripeWebhookService.onCapturable(PI);

        verify(stripePaymentService, never()).capture(anyString(), anyLong());
        verify(captureTransactionService, never()).finalizePaid(anyLong(), anyString());
    }

    @Test
    void onCapturable_amountMismatch_doesNotClaim() throws Exception {
        Booking booking = booking();
        PaymentIntent intent = intent("requires_capture");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);
        when(stripePaymentService.verify(booking, intent)).thenReturn(false);

        stripeWebhookService.onCapturable(PI);

        verify(captureTransactionService, never()).claimCapture(anyLong(), anyString());
        verify(stripePaymentService, never()).capture(anyString(), anyLong());
    }

    @Test
    void onCapturable_notRequiresCapture_skips() throws Exception {
        booking();
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("succeeded"));

        stripeWebhookService.onCapturable(PI);

        verify(captureTransactionService, never()).claimCapture(anyLong(), anyString());
    }

    @Test
    void captureClaimed_timeoutButStripeSucceeded_finalizes() throws Exception {
        when(stripePaymentService.capture(PI, 1L)).thenThrow(new ApiConnectionException("timeout"));
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("succeeded"));

        stripeWebhookService.captureClaimed(1L, PI);

        verify(captureTransactionService).finalizePaid(1L, PI);
    }

    @Test
    void captureClaimed_timeoutAndStillRequiresCapture_staysInProgress() throws Exception {
        when(stripePaymentService.capture(PI, 1L)).thenThrow(new ApiConnectionException("timeout"));
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("requires_capture"));

        stripeWebhookService.captureClaimed(1L, PI);

        verify(captureTransactionService, never()).finalizePaid(anyLong(), anyString());
        verify(captureTransactionService, never()).markCaptureFailed(anyLong(), anyString());
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    @Test
    void captureClaimed_timeoutAndIntentCanceled_cancels() throws Exception {
        when(stripePaymentService.capture(PI, 1L)).thenThrow(new ApiConnectionException("timeout"));
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("canceled"));

        stripeWebhookService.captureClaimed(1L, PI);

        verify(captureTransactionService).markCaptureFailed(1L, PI);
        verify(captureTransactionService).cancelIfEligible(1L, PI);
    }

    @Test
    void onSucceeded_verified_finalizes() throws Exception {
        Booking booking = booking();
        PaymentIntent intent = intent("succeeded");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);
        when(stripePaymentService.verify(booking, intent)).thenReturn(true);

        stripeWebhookService.onSucceeded(PI);

        verify(captureTransactionService).finalizePaid(1L, PI);
    }

    @Test
    void onSucceeded_intentIdNotSaved_recoversViaMetadata() throws Exception {
        Booking booking = new Booking();
        booking.setId(1L);
        PaymentIntent intent = intent("succeeded");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);
        when(bookingRepository.findByStripePaymentId(PI)).thenReturn(Optional.empty());
        when(captureTransactionService.adoptPaymentIntentId(1L, PI)).thenReturn(true);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(stripePaymentService.verify(booking, intent)).thenReturn(true);

        stripeWebhookService.onSucceeded(PI);

        verify(captureTransactionService).finalizePaid(1L, PI);
    }

    @Test
    void onFailed_neverCancels() throws Exception {
        booking();
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("requires_payment_method"));

        stripeWebhookService.onFailed(PI);

        verify(captureTransactionService).revertToPending(1L, PI);
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    @Test
    void onCanceled_cancelsBooking() throws Exception {
        booking();
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("canceled"));

        stripeWebhookService.onCanceled(PI);

        verify(captureTransactionService).cancelIfEligible(1L, PI);
    }
}
