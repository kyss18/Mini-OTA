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
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// docs/modules/Payment/Stripe/AuthenticationPayment.md mục 3 (cron 30s),
// mục 4 (cron 5 phút), mục 12 (phục hồi). Luồng capture/finalize dùng chung
// nằm ở StripeWebhookService (mock ở đây) — test đó ở StripeWebhookServiceTest.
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
        booking.setExpirationTime(LocalDateTime.now().minusMinutes(5));
        return booking;
    }

    private PaymentIntent intent(String status) {
        PaymentIntent intent = new PaymentIntent();
        intent.setId(PI);
        intent.setStatus(status);
        intent.setAmount(10000L);
        intent.setCurrency("vnd");
        intent.setMetadata(Map.of("bookingId", "1"));
        return intent;
    }

    // ---------- Cron 30s ----------

    // #1-3: chưa trả xong -> claim huỷ, huỷ intent, Stripe xác nhận -> huỷ booking.
    @ParameterizedTest(name = "status = {0}")
    @ValueSource(strings = {"requires_payment_method", "requires_confirmation", "requires_action"})
    void process_unpaid_claimsCancelThenCancels(String status) throws Exception {
        Booking booking = booking(PI);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent(status));
        when(captureTransactionService.claimCancel(1L, PI)).thenReturn(true);
        when(stripePaymentService.cancel(PI, 1L)).thenReturn(intent("canceled"));

        bookingExpirationService.process(booking);

        verify(captureTransactionService).cancelIfEligible(1L, PI);
        verify(stripeWebhookService, never()).captureIfAuthorized(any(), any());
    }

    // Capture đang chạy (claimCancel từ chối) -> không gọi Stripe cancel.
    @Test
    void process_unpaidButCaptureActive_doesNotCancelIntent() throws Exception {
        Booking booking = booking(PI);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("requires_action"));
        when(captureTransactionService.claimCancel(1L, PI)).thenReturn(false);

        bookingExpirationService.process(booking);

        verify(stripePaymentService, never()).cancel(anyString(), anyLong());
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    // #4: processing -> PROCESSING, không capture, không huỷ.
    @Test
    void process_processing_marksProcessingOnly() throws Exception {
        Booking booking = booking(PI);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("processing"));

        bookingExpirationService.process(booking);

        verify(captureTransactionService).markProcessing(1L, PI);
        verify(stripePaymentService, never()).cancel(anyString(), anyLong());
        verify(stripeWebhookService, never()).captureIfAuthorized(any(), any());
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    // #5 / #10: đã authorize (kể cả ngay trước khi hết hạn) -> capture qua luồng chung.
    @Test
    void process_requiresCapture_capturesViaSharedFlow() throws Exception {
        Booking booking = booking(PI);
        PaymentIntent intent = intent("requires_capture");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);

        bookingExpirationService.process(booking);

        verify(stripeWebhookService).captureIfAuthorized(booking, intent);
        verify(stripePaymentService, never()).cancel(anyString(), anyLong());
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
        verify(captureTransactionService, never()).markProcessing(anyLong(), any());
    }

    // #6
    @Test
    void process_succeeded_finalizesViaSharedFlow() throws Exception {
        Booking booking = booking(PI);
        PaymentIntent intent = intent("succeeded");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);

        bookingExpirationService.process(booking);

        verify(stripeWebhookService).finalizeIfSucceeded(booking, intent);
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    // #7
    @Test
    void process_canceled_cancelsBooking() throws Exception {
        Booking booking = booking(PI);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("canceled"));

        bookingExpirationService.process(booking);

        verify(captureTransactionService).cancelIfEligible(1L, PI);
        verify(stripePaymentService, never()).cancel(anyString(), anyLong());
    }

    // #8: không có id intent + Stripe search không thấy + quá grace -> huỷ.
    @Test
    void process_noIntentAnywhere_afterGrace_cancels() throws Exception {
        Booking booking = booking(null);
        when(stripePaymentService.findByBookingId(1L)).thenReturn(Optional.empty());

        bookingExpirationService.process(booking);

        verify(captureTransactionService).cancelIfEligible(1L, null);
    }

    // #8: vừa hết hạn, Stripe search có thể chưa index intent -> chờ.
    @Test
    void process_noIntentFound_withinGrace_waits() throws Exception {
        Booking booking = booking(null);
        booking.setExpirationTime(LocalDateTime.now().minusSeconds(30));
        when(stripePaymentService.findByBookingId(1L)).thenReturn(Optional.empty());

        bookingExpirationService.process(booking);

        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    // #8: intent tồn tại nhưng chưa lưu id -> gắn id rồi xử lý bình thường.
    @Test
    void process_unsavedIntentAuthorized_adoptsAndCaptures() throws Exception {
        Booking booking = booking(null);
        PaymentIntent intent = intent("requires_capture");
        when(stripePaymentService.findByBookingId(1L)).thenReturn(Optional.of(intent));
        when(captureTransactionService.adoptPaymentIntentId(1L, PI)).thenReturn(true);

        bookingExpirationService.process(booking);

        verify(stripeWebhookService).captureIfAuthorized(booking, intent);
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    @Test
    void process_recoveredIntentConflicts_skips() throws Exception {
        Booking booking = booking(null);
        when(stripePaymentService.findByBookingId(1L)).thenReturn(Optional.of(intent("requires_capture")));
        when(captureTransactionService.adoptPaymentIntentId(1L, PI)).thenReturn(false);

        bookingExpirationService.process(booking);

        verifyNoInteractions(stripeWebhookService);
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    // #9: Stripe timeout -> không đổi booking.
    @Test
    void process_stripeTimeout_leavesBookingUnchanged() throws Exception {
        Booking booking = booking(PI);
        when(stripePaymentService.retrieve(PI)).thenThrow(new ApiConnectionException("timeout"));

        bookingExpirationService.process(booking);

        verifyNoInteractions(captureTransactionService);
        verifyNoInteractions(stripeWebhookService);
    }

    // Cancel timeout -> giữ claim CANCELLING (không nhả, không huỷ booking),
    // lượt sau retry cùng idempotency key.
    @Test
    void process_cancelTimeout_keepsCancelClaim() throws Exception {
        Booking booking = booking(PI);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("requires_payment_method"));
        when(captureTransactionService.claimCancel(1L, PI)).thenReturn(true);
        when(stripePaymentService.cancel(PI, 1L)).thenThrow(new ApiConnectionException("timeout"));

        bookingExpirationService.process(booking);

        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
        verify(captureTransactionService, never()).releaseCancelClaim(anyLong(), any(), any());
    }

    // #25: khách vừa authorize đúng lúc cron huỷ -> Stripe từ chối huỷ ->
    // nhả claim, đánh giá lại -> capture thay vì huỷ.
    @Test
    void process_cancelRejectedBecauseAuthorized_releasesClaimAndCaptures() throws Exception {
        Booking booking = booking(PI);
        PaymentIntent authorized = intent("requires_capture");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("requires_action"), authorized);
        when(captureTransactionService.claimCancel(1L, PI)).thenReturn(true);
        when(stripePaymentService.cancel(PI, 1L)).thenThrow(
                new InvalidRequestException("cannot cancel", null, null, null, 400, null));
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        bookingExpirationService.process(booking);

        verify(captureTransactionService).releaseCancelClaim(1L, PI, null);
        verify(stripeWebhookService).captureIfAuthorized(booking, authorized);
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    @Test
    void process_cancelRejectedBecausePaid_finalizes() throws Exception {
        Booking booking = booking(PI);
        PaymentIntent paid = intent("succeeded");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("requires_action"), paid);
        when(captureTransactionService.claimCancel(1L, PI)).thenReturn(true);
        when(stripePaymentService.cancel(PI, 1L)).thenThrow(
                new InvalidRequestException("cannot cancel", null, null, null, 400, null));
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        bookingExpirationService.process(booking);

        verify(stripeWebhookService).finalizeIfSucceeded(booking, paid);
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    // ---------- Cron 5 phút ----------

    // #11 / #12 / #16 / #17: requires_capture -> luồng chung (claim mới,
    // bỏ qua IN_PROGRESS mới, reclaim IN_PROGRESS kẹt — xem StripeWebhookServiceTest).
    @Test
    void reconcile_pendingRequiresCapture_capturesViaSharedFlow() throws Exception {
        Booking booking = booking(PI);
        PaymentIntent intent = intent("requires_capture");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);

        bookingExpirationService.reconcile(booking);

        verify(stripeWebhookService).captureIfAuthorized(booking, intent);
    }

    @Test
    void reconcile_processingRequiresCapture_capturesViaSharedFlow() throws Exception {
        Booking booking = booking(PI);
        booking.setPaymentStatus(PaymentStatus.PROCESSING);
        booking.setCaptureStatus(CaptureStatus.IN_PROGRESS);
        booking.setCaptureStartedAt(LocalDateTime.now().minusMinutes(10));
        PaymentIntent intent = intent("requires_capture");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);

        bookingExpirationService.reconcile(booking);

        verify(stripeWebhookService).captureIfAuthorized(booking, intent);
    }

    // #13 / #18 / #35: Stripe succeeded nhưng DB chưa cập nhật.
    @Test
    void reconcile_succeeded_finalizes() throws Exception {
        Booking booking = booking(PI);
        booking.setPaymentStatus(PaymentStatus.PROCESSING);
        PaymentIntent intent = intent("succeeded");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);

        bookingExpirationService.reconcile(booking);

        verify(stripeWebhookService).finalizeIfSucceeded(booking, intent);
    }

    // #14: processing -> chờ.
    @Test
    void reconcile_processing_waits() throws Exception {
        Booking booking = booking(PI);
        booking.setPaymentStatus(PaymentStatus.PROCESSING);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("processing"));

        bookingExpirationService.reconcile(booking);

        verifyNoInteractions(captureTransactionService);
        verifyNoInteractions(stripeWebhookService);
    }

    // #15
    @Test
    void reconcile_requiresPaymentMethod_revertsToPending() throws Exception {
        Booking booking = booking(PI);
        booking.setPaymentStatus(PaymentStatus.PROCESSING);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("requires_payment_method"));

        bookingExpirationService.reconcile(booking);

        verify(captureTransactionService).revertToPending(1L, PI);
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    @ParameterizedTest(name = "status = {0}")
    @ValueSource(strings = {"requires_confirmation", "requires_action"})
    void reconcile_customerStillPaying_waits(String status) throws Exception {
        Booking booking = booking(PI);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent(status));

        bookingExpirationService.reconcile(booking);

        verifyNoInteractions(captureTransactionService);
    }

    // #19
    @Test
    void reconcile_canceledDuringRecovery_marksFailedAndCancels() throws Exception {
        Booking booking = booking(PI);
        booking.setCaptureStatus(CaptureStatus.IN_PROGRESS);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("canceled"));

        bookingExpirationService.reconcile(booking);

        verify(captureTransactionService).markCaptureFailed(1L, PI);
        verify(captureTransactionService).cancelIfEligible(1L, PI);
    }

    @Test
    void reconcile_stripeError_noChange() throws Exception {
        Booking booking = booking(PI);
        when(stripePaymentService.retrieve(PI)).thenThrow(new ApiConnectionException("timeout"));

        bookingExpirationService.reconcile(booking);

        verifyNoInteractions(captureTransactionService);
        verifyNoInteractions(stripeWebhookService);
    }

    // ---------- Case 4: booking Cancelled nhưng Stripe có tiền ----------

    @Test
    void checkCancelled_succeeded_finalizesToRefundPendingPath() throws Exception {
        Booking booking = booking(PI);
        booking.setPaymentStatus(PaymentStatus.Cancelled);
        PaymentIntent intent = intent("succeeded");
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);

        bookingExpirationService.checkCancelled(booking);

        verify(stripeWebhookService).finalizeIfSucceeded(booking, intent);
        verify(stripeWebhookService, never()).captureIfAuthorized(any(), any());
    }

    @Test
    void checkCancelled_authorized_releasesHoldWithoutCapture() throws Exception {
        Booking booking = booking(PI);
        booking.setPaymentStatus(PaymentStatus.Cancelled);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("requires_capture"));

        bookingExpirationService.checkCancelled(booking);

        verify(stripePaymentService).cancel(PI, 1L);
        verify(stripePaymentService, never()).capture(anyString(), anyLong());
        verifyNoInteractions(captureTransactionService);
    }

    @Test
    void checkCancelled_canceled_noop() throws Exception {
        Booking booking = booking(PI);
        booking.setPaymentStatus(PaymentStatus.Cancelled);
        when(stripePaymentService.retrieve(PI)).thenReturn(intent("canceled"));

        bookingExpirationService.checkCancelled(booking);

        verifyNoInteractions(captureTransactionService);
        verifyNoInteractions(stripeWebhookService);
        verify(stripePaymentService, never()).cancel(anyString(), anyLong());
    }

    @Test
    void getCancelledCandidates_queriesCancelledOnly() {
        bookingExpirationService.getCancelledCandidates();

        verify(bookingRepository).findCancelledStripeSince(
                org.mockito.ArgumentMatchers.eq(PaymentStatus.Cancelled), any(LocalDateTime.class));
        verify(bookingRepository, never()).findForPaymentReconcile(any(), any(), any(), isNull());
    }
}
