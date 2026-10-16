package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.stripe.exception.InvalidRequestException;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// Logic từng booking của BookingScheduler — xem
// docs/modules/scheduler/Cronbookingremake.md. Hỏi Stripe trạng thái
// PaymentIntent trước khi huỷ booking hết hạn; ghi DB qua
// CaptureTransactionService (lock ngắn, kiểm tra lại trạng thái hiện tại),
// không giữ transaction/lock nào trong lúc gọi Stripe.
@Service
public class BookingExpirationService {
    private static final Logger log = LoggerFactory.getLogger(BookingExpirationService.class);
    // Capture IN_PROGRESS lâu hơn chừng này coi như bị kẹt -> reconcile retry.
    static final long STUCK_CAPTURE_MINUTES = 5;

    private final StripePaymentService stripePaymentService;
    private final CaptureTransactionService captureTransactionService;
    private final StripeWebhookService stripeWebhookService;
    private final BookingRepository bookingRepository;

    public BookingExpirationService(StripePaymentService stripePaymentService,
                                    CaptureTransactionService captureTransactionService,
                                    StripeWebhookService stripeWebhookService,
                                    BookingRepository bookingRepository) {
        this.stripePaymentService = stripePaymentService;
        this.captureTransactionService = captureTransactionService;
        this.stripeWebhookService = stripeWebhookService;
        this.bookingRepository = bookingRepository;
    }

    // 1 booking Pending đã hết hạn. Lỗi Stripe -> log, KHÔNG đổi booking,
    // lượt cron sau thử lại.
    public void process(Booking booking) {
        Long bookingId = booking.getId();
        String paymentIntentId = booking.getStripePaymentId();
        try {
            if (paymentIntentId == null) {
                // id null chưa chắc là không có intent — có thể Stripe đã tạo
                // nhưng backend chết trước khi lưu id.
                Optional<PaymentIntent> found = stripePaymentService.findByBookingId(bookingId);
                if (found.isEmpty()) {
                    captureTransactionService.cancelIfEligible(bookingId, null);
                    return;
                }
                paymentIntentId = found.get().getId();
                if (!captureTransactionService.adoptPaymentIntentId(bookingId, paymentIntentId)) {
                    log.warn("Booking {}: recovered intent {} conflicts with stored intent, skip", bookingId, paymentIntentId);
                    return;
                }
                booking.setStripePaymentId(paymentIntentId);
                log.info("Booking {}: recovered unsaved intent {}", bookingId, paymentIntentId);
                evaluate(booking, found.get(), true);
                return;
            }
            evaluate(booking, stripePaymentService.retrieve(paymentIntentId), true);
        } catch (StripeException e) {
            log.error("Expire booking {} intent {}: Stripe error {}", bookingId, paymentIntentId, e.getMessage());
        }
    }

    private void evaluate(Booking booking, PaymentIntent intent, boolean retryOnStatusChange) throws StripeException {
        Long bookingId = booking.getId();
        String paymentIntentId = intent.getId();
        String status = intent.getStatus();
        log.info("Expire booking {} intent {}: status {}", bookingId, paymentIntentId, status);
        switch (status) {
            case "requires_payment_method", "requires_action", "requires_confirmation" -> {
                if (hasActiveCapture(bookingId)) {
                    log.info("Booking {}: capture in progress, do not cancel intent {}", bookingId, paymentIntentId);
                    return;
                }
                PaymentIntent canceled;
                try {
                    canceled = stripePaymentService.cancel(paymentIntentId, bookingId);
                } catch (InvalidRequestException e) {
                    // Thường là intent vừa đổi trạng thái (vd khách vừa trả xong)
                    // -> hỏi lại Stripe, đánh giá lại đúng 1 lần.
                    log.warn("Cancel booking {} intent {} rejected: {}", bookingId, paymentIntentId, e.getMessage());
                    if (retryOnStatusChange) {
                        evaluate(booking, stripePaymentService.retrieve(paymentIntentId), false);
                    }
                    return;
                }
                if ("canceled".equals(canceled.getStatus())) {
                    captureTransactionService.cancelIfEligible(bookingId, paymentIntentId);
                } else {
                    log.warn("Cancel booking {} intent {} returned status {}, booking unchanged",
                            bookingId, paymentIntentId, canceled.getStatus());
                }
            }
            // Đang xử lý / đã authorize: không huỷ, không tự capture ở đây.
            case "processing", "requires_capture" -> captureTransactionService.markProcessing(bookingId, paymentIntentId);
            case "succeeded" -> {
                if (stripePaymentService.verify(booking, intent)) {
                    captureTransactionService.finalizePaid(bookingId, paymentIntentId);
                } else {
                    log.error("INCONSISTENCY booking {} intent {}: payment succeeded but amount/currency/booking mismatch",
                            bookingId, paymentIntentId);
                }
            }
            case "canceled" -> captureTransactionService.cancelIfEligible(bookingId, paymentIntentId);
            default -> log.warn("Booking {} intent {}: unknown status {}, booking unchanged", bookingId, paymentIntentId, status);
        }
    }

    // Booking PROCESSING (webhook có thể bị miss) + capture kẹt IN_PROGRESS.
    public List<Booking> getReconcileCandidates() {
        return bookingRepository.findForPaymentReconcile(
                PaymentStatus.PROCESSING,
                PaymentStatus.Pending,
                CaptureStatus.IN_PROGRESS,
                LocalDateTime.now().minusMinutes(STUCK_CAPTURE_MINUTES)
        );
    }

    public void reconcile(Booking booking) {
        Long bookingId = booking.getId();
        String paymentIntentId = booking.getStripePaymentId();
        try {
            PaymentIntent intent = stripePaymentService.retrieve(paymentIntentId);
            switch (intent.getStatus()) {
                case "succeeded" -> {
                    if (stripePaymentService.verify(booking, intent)) {
                        captureTransactionService.finalizePaid(bookingId, paymentIntentId);
                    } else {
                        log.error("INCONSISTENCY booking {} intent {}: payment succeeded but amount/currency/booking mismatch",
                                bookingId, paymentIntentId);
                    }
                }
                case "requires_capture" -> {
                    if (booking.getCaptureStatus() == CaptureStatus.IN_PROGRESS) {
                        // Retry capture kẹt — cùng idempotency key nên không capture 2 lần.
                        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(STUCK_CAPTURE_MINUTES);
                        if (captureTransactionService.reclaimStuckCapture(bookingId, paymentIntentId, cutoff)) {
                            stripeWebhookService.captureClaimed(bookingId, paymentIntentId);
                        }
                    } else {
                        // Webhook amount_capturable_updated bị miss.
                        stripeWebhookService.onCapturable(paymentIntentId);
                    }
                }
                case "canceled" -> {
                    captureTransactionService.markCaptureFailed(bookingId, paymentIntentId);
                    captureTransactionService.cancelIfEligible(bookingId, paymentIntentId);
                }
                // Thanh toán thất bại -> Pending, cron hết hạn xử lý tiếp.
                case "requires_payment_method" -> captureTransactionService.revertToPending(bookingId, paymentIntentId);
                default -> log.info("Reconcile booking {} intent {}: status {}, nothing to do",
                        bookingId, paymentIntentId, intent.getStatus());
            }
        } catch (StripeException e) {
            log.error("Reconcile booking {} intent {}: Stripe error {}", bookingId, paymentIntentId, e.getMessage());
        }
    }

    // Đọc lại DB ngay trước khi huỷ intent — không huỷ intent đang có capture.
    private boolean hasActiveCapture(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .map(b -> b.getCaptureStatus() == CaptureStatus.IN_PROGRESS
                        || b.getCaptureStatus() == CaptureStatus.SUCCEEDED)
                .orElse(false);
    }
}
