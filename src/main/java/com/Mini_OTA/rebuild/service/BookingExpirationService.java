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
    static final long STUCK_CAPTURE_MINUTES = StripeWebhookService.STUCK_CAPTURE_MINUTES;
    // Stripe Search có độ trễ ~1 phút: booking không lưu id intent chỉ được
    // huỷ khi đã hết hạn quá chừng này (intent có thể vừa được tạo).
    static final long NO_INTENT_GRACE_MINUTES = 2;
    // Booking PROCESSING quá lâu sau hạn -> log cảnh báo để theo dõi (không huỷ).
    static final long LONG_PROCESSING_MINUTES = 30;
    // Cửa sổ quét booking đã huỷ nhưng Stripe vẫn authorize / succeeded.
    static final long CANCELLED_CHECK_HOURS = 24;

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

    // Cron 30s: 1 booking Pending đã hết hạn. Lỗi Stripe -> log, KHÔNG đổi
    // booking, lượt cron sau thử lại.
    public void process(Booking booking) {
        Long bookingId = booking.getId();
        String paymentIntentId = booking.getStripePaymentId();
        try {
            if (paymentIntentId == null) {
                // id null chưa chắc là không có intent — có thể Stripe đã tạo
                // nhưng backend chết trước khi lưu id.
                Optional<PaymentIntent> found = stripePaymentService.findByBookingId(bookingId);
                if (found.isEmpty()) {
                    LocalDateTime graceCutoff = LocalDateTime.now().minusMinutes(NO_INTENT_GRACE_MINUTES);
                    if (booking.getExpirationTime() != null && booking.getExpirationTime().isAfter(graceCutoff)) {
                        log.info("Booking {}: no intent found yet, wait for Stripe search lag", bookingId);
                        return;
                    }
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
                // Lock + CANCELLING: claimCapture() của webhook / /sync từ chối
                // trong lúc gọi Stripe cancel().
                if (!captureTransactionService.claimCancel(bookingId, paymentIntentId)) {
                    log.info("Booking {}: cannot claim cancel (capture active or state changed), skip intent {}",
                            bookingId, paymentIntentId);
                    return;
                }
                PaymentIntent canceled;
                try {
                    canceled = stripePaymentService.cancel(paymentIntentId, bookingId);
                } catch (InvalidRequestException e) {
                    // Thường là intent vừa đổi trạng thái (vd khách vừa trả xong)
                    // -> nhả claim, hỏi lại Stripe, đánh giá lại đúng 1 lần.
                    log.warn("Cancel booking {} intent {} rejected: {}", bookingId, paymentIntentId, e.getMessage());
                    captureTransactionService.releaseCancelClaim(bookingId, paymentIntentId, null);
                    if (retryOnStatusChange) {
                        evaluate(reload(booking), stripePaymentService.retrieve(paymentIntentId), false);
                    }
                    return;
                }
                // Lỗi khác (timeout...) ném ra ngoài: giữ CANCELLING, lượt sau
                // retry cùng idempotency key; quá cutoff thì capture được nhả.
                if ("canceled".equals(canceled.getStatus())) {
                    captureTransactionService.cancelIfEligible(bookingId, paymentIntentId);
                } else {
                    captureTransactionService.releaseCancelClaim(bookingId, paymentIntentId, null);
                    log.warn("Cancel booking {} intent {} returned status {}, booking unchanged",
                            bookingId, paymentIntentId, canceled.getStatus());
                }
            }
            // Đang xử lý: không huỷ, không capture — chờ Stripe.
            case "processing" -> captureTransactionService.markProcessing(bookingId, paymentIntentId);
            // Đã authorize trước/sau khi hết hạn -> vẫn capture (luồng chung;
            // claim huỷ CANCELLING bị kẹt quá cutoff được nhả trong đó).
            case "requires_capture" -> stripeWebhookService.captureIfAuthorized(booking, intent);
            case "succeeded" -> stripeWebhookService.finalizeIfSucceeded(booking, intent);
            case "canceled" -> captureTransactionService.cancelIfEligible(bookingId, paymentIntentId);
            default -> log.warn("Booking {} intent {}: unknown status {}, booking unchanged", bookingId, paymentIntentId, status);
        }
    }

    // Booking PROCESSING / Pending (webhook có thể bị miss) + capture kẹt IN_PROGRESS.
    public List<Booking> getReconcileCandidates() {
        return bookingRepository.findForPaymentReconcile(
                PaymentStatus.PROCESSING,
                PaymentStatus.Pending,
                CaptureStatus.IN_PROGRESS,
                LocalDateTime.now().minusMinutes(STUCK_CAPTURE_MINUTES)
        );
    }

    // Cron 5 phút: phục hồi thanh toán dở dang. Không lọc theo hạn booking.
    public void reconcile(Booking booking) {
        Long bookingId = booking.getId();
        String paymentIntentId = booking.getStripePaymentId();
        try {
            PaymentIntent intent = stripePaymentService.retrieve(paymentIntentId);
            switch (intent.getStatus()) {
                case "succeeded" -> stripeWebhookService.finalizeIfSucceeded(booking, intent);
                // Claim mới / retry capture kẹt (cùng idempotency key) / nhả
                // claim huỷ kẹt — đều nằm trong luồng chung.
                case "requires_capture" -> stripeWebhookService.captureIfAuthorized(booking, intent);
                case "canceled" -> {
                    captureTransactionService.markCaptureFailed(bookingId, paymentIntentId);
                    captureTransactionService.cancelIfEligible(bookingId, paymentIntentId);
                }
                // Thanh toán thất bại -> Pending, cron hết hạn xử lý tiếp.
                case "requires_payment_method" -> captureTransactionService.revertToPending(bookingId, paymentIntentId);
                default -> {
                    warnIfLongProcessing(booking);
                    log.info("Reconcile booking {} intent {}: status {}, wait",
                            bookingId, paymentIntentId, intent.getStatus());
                }
            }
        } catch (StripeException e) {
            log.error("Reconcile booking {} intent {}: Stripe error {}", bookingId, paymentIntentId, e.getMessage());
        }
    }

    // Case 4: booking đã Cancelled nhưng Stripe vẫn có tiền — query reconcile
    // chính không lấy Cancelled nên quét riêng. KHÔNG mở lại booking.
    public List<Booking> getCancelledCandidates() {
        return bookingRepository.findCancelledStripeSince(
                PaymentStatus.Cancelled,
                LocalDateTime.now().minusHours(CANCELLED_CHECK_HOURS)
        );
    }

    public void checkCancelled(Booking booking) {
        Long bookingId = booking.getId();
        String paymentIntentId = booking.getStripePaymentId();
        try {
            PaymentIntent intent = stripePaymentService.retrieve(paymentIntentId);
            switch (intent.getStatus()) {
                // finalizePaid: Cancelled -> REFUND_PENDING + log INCONSISTENCY.
                case "succeeded" -> stripeWebhookService.finalizeIfSucceeded(booking, intent);
                // Tiền đang bị giữ cho booking đã huỷ -> nhả authorization.
                // claimCapture luôn từ chối booking Cancelled nên không race capture.
                case "requires_capture" -> {
                    log.error("INCONSISTENCY booking {} intent {}: cancelled booking has authorized payment, releasing hold",
                            bookingId, paymentIntentId);
                    stripePaymentService.cancel(paymentIntentId, bookingId);
                }
                default -> {
                }
            }
        } catch (StripeException e) {
            log.error("Check cancelled booking {} intent {}: Stripe error {}", bookingId, paymentIntentId, e.getMessage());
        }
    }

    private void warnIfLongProcessing(Booking booking) {
        if (booking.getPaymentStatus() == PaymentStatus.PROCESSING
                && booking.getExpirationTime() != null
                && booking.getExpirationTime().isBefore(LocalDateTime.now().minusMinutes(LONG_PROCESSING_MINUTES))) {
            log.warn("LONG_PROCESSING booking {} intent {}: still PROCESSING {} min after expiration",
                    booking.getId(), booking.getStripePaymentId(), LONG_PROCESSING_MINUTES);
        }
    }

    // Đọc lại booking sau khi các transaction trước vừa đổi captureStatus.
    private Booking reload(Booking booking) {
        return bookingRepository.findById(booking.getId()).orElse(booking);
    }
}
