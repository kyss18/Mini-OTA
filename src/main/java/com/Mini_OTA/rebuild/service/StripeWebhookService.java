package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

// Xử lý các event PaymentIntent của Stripe (capture_method=manual) — xem
// docs/modules/Payment/Stripe/Webhook.md. Luôn retrieve lại intent từ Stripe
// thay vì tin payload, mọi ghi DB đi qua CaptureTransactionService (lock
// ngắn), lời gọi Stripe nằm NGOÀI transaction.
@Service
public class StripeWebhookService {
    private static final Logger log = LoggerFactory.getLogger(StripeWebhookService.class);

    private final StripePaymentService stripePaymentService;
    private final CaptureTransactionService captureTransactionService;
    private final BookingRepository bookingRepository;

    public StripeWebhookService(StripePaymentService stripePaymentService,
                                CaptureTransactionService captureTransactionService,
                                BookingRepository bookingRepository) {
        this.stripePaymentService = stripePaymentService;
        this.captureTransactionService = captureTransactionService;
        this.bookingRepository = bookingRepository;
    }

    // payment_intent.amount_capturable_updated — tiền đã authorize, capture.
    public void onCapturable(String paymentIntentId) throws StripeException {
        PaymentIntent intent = stripePaymentService.retrieve(paymentIntentId);
        Optional<Booking> optionalBooking = resolveBooking(intent);
        if (optionalBooking.isEmpty()) {
            return;
        }
        Booking booking = optionalBooking.get();
        if (!"requires_capture".equals(intent.getStatus())) {
            log.info("Skip capture booking {} intent {}: status {}", booking.getId(), paymentIntentId, intent.getStatus());
            return;
        }
        if (!stripePaymentService.verify(booking, intent)) {
            log.error("Skip capture booking {} intent {}: amount/currency/booking mismatch", booking.getId(), paymentIntentId);
            return;
        }
        // Transaction 1: lock + claim (NOT_STARTED -> IN_PROGRESS), commit.
        if (!captureTransactionService.claimCapture(booking.getId(), paymentIntentId)) {
            return;
        }
        captureClaimed(booking.getId(), paymentIntentId);
    }

    // Gọi khi lượt này ĐÃ giữ claim IN_PROGRESS (webhook, hoặc job reconcile
    // claim lại capture bị kẹt). Không giữ lock DB nào trong lúc gọi Stripe.
    public void captureClaimed(Long bookingId, String paymentIntentId) {
        try {
            PaymentIntent captured = stripePaymentService.capture(paymentIntentId, bookingId);
            if ("succeeded".equals(captured.getStatus())) {
                // Transaction 2: lock lại + Completed/SUCCEEDED.
                captureTransactionService.finalizePaid(bookingId, paymentIntentId);
            } else {
                log.warn("Capture booking {} intent {} returned status {}, left IN_PROGRESS for reconcile",
                        bookingId, paymentIntentId, captured.getStatus());
            }
        } catch (StripeException e) {
            // Timeout != capture thất bại — KHÔNG reset IN_PROGRESS, hỏi lại
            // Stripe trạng thái thật.
            log.error("Capture booking {} intent {} failed: {}", bookingId, paymentIntentId, e.getMessage());
            recoverAfterCaptureError(bookingId, paymentIntentId);
        }
    }

    // payment_intent.succeeded — cũng là đường phục hồi khi capture đã thành
    // công bên Stripe nhưng backend chết trước khi kịp cập nhật DB.
    public void onSucceeded(String paymentIntentId) throws StripeException {
        PaymentIntent intent = stripePaymentService.retrieve(paymentIntentId);
        Optional<Booking> optionalBooking = resolveBooking(intent);
        if (optionalBooking.isEmpty()) {
            return;
        }
        Booking booking = optionalBooking.get();
        if (!"succeeded".equals(intent.getStatus())) {
            log.info("Skip succeeded event booking {} intent {}: status {}", booking.getId(), paymentIntentId, intent.getStatus());
            return;
        }
        if (!stripePaymentService.verify(booking, intent)) {
            log.error("INCONSISTENCY booking {} intent {}: payment succeeded but amount/currency/booking mismatch",
                    booking.getId(), paymentIntentId);
            return;
        }
        captureTransactionService.finalizePaid(booking.getId(), paymentIntentId);
    }

    // payment_intent.payment_failed — không huỷ booking, chỉ trả về Pending
    // cho khách thử lại; hết hạn thì cron xử lý.
    public void onFailed(String paymentIntentId) throws StripeException {
        PaymentIntent intent = stripePaymentService.retrieve(paymentIntentId);
        resolveBooking(intent).ifPresent(booking ->
                captureTransactionService.revertToPending(booking.getId(), paymentIntentId));
    }

    // payment_intent.canceled
    public void onCanceled(String paymentIntentId) throws StripeException {
        PaymentIntent intent = stripePaymentService.retrieve(paymentIntentId);
        Optional<Booking> optionalBooking = resolveBooking(intent);
        if (optionalBooking.isEmpty()) {
            return;
        }
        if (!"canceled".equals(intent.getStatus())) {
            log.info("Skip canceled event booking {} intent {}: status {}",
                    optionalBooking.get().getId(), paymentIntentId, intent.getStatus());
            return;
        }
        Long bookingId = optionalBooking.get().getId();
        captureTransactionService.markCaptureFailed(bookingId, paymentIntentId);
        captureTransactionService.cancelIfEligible(bookingId, paymentIntentId);
    }

    private void recoverAfterCaptureError(Long bookingId, String paymentIntentId) {
        try {
            PaymentIntent latest = stripePaymentService.retrieve(paymentIntentId);
            switch (latest.getStatus()) {
                case "succeeded" -> captureTransactionService.finalizePaid(bookingId, paymentIntentId);
                case "canceled" -> {
                    captureTransactionService.markCaptureFailed(bookingId, paymentIntentId);
                    captureTransactionService.cancelIfEligible(bookingId, paymentIntentId);
                }
                // requires_capture (capture chưa chạy) hoặc khác: giữ
                // IN_PROGRESS, job reconcile retry với cùng idempotency key.
                default -> log.warn("Capture booking {} intent {} uncertain (status {}), left IN_PROGRESS for reconcile",
                        bookingId, paymentIntentId, latest.getStatus());
            }
        } catch (StripeException e) {
            log.error("Recover capture booking {} intent {} failed: {}", bookingId, paymentIntentId, e.getMessage());
        }
    }

    // Tìm booking theo stripe_payment_id; không có (intent tạo xong nhưng
    // chưa kịp lưu id) thì theo metadata.bookingId rồi gắn id vào booking.
    private Optional<Booking> resolveBooking(PaymentIntent intent) {
        Optional<Booking> byIntent = bookingRepository.findByStripePaymentId(intent.getId());
        if (byIntent.isPresent()) {
            return byIntent;
        }
        String metadataBookingId = intent.getMetadata() == null ? null : intent.getMetadata().get("bookingId");
        if (metadataBookingId == null) {
            log.warn("Intent {} has no booking", intent.getId());
            return Optional.empty();
        }
        Long bookingId;
        try {
            bookingId = Long.parseLong(metadataBookingId);
        } catch (NumberFormatException e) {
            log.warn("Intent {} has invalid bookingId metadata {}", intent.getId(), metadataBookingId);
            return Optional.empty();
        }
        if (!captureTransactionService.adoptPaymentIntentId(bookingId, intent.getId())) {
            log.warn("Intent {} does not match booking {}", intent.getId(), bookingId);
            return Optional.empty();
        }
        return bookingRepository.findById(bookingId);
    }
}
