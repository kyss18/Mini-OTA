package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

// Mọi chuyển trạng thái booking/payment của Stripe webhook + cron đi qua đây:
// mỗi method là 1 transaction ngắn, lấy booking bằng PESSIMISTIC_WRITE ngay
// lúc SELECT, kiểm tra lại trạng thái HIỆN TẠI trong DB rồi mới ghi. KHÔNG
// gọi Stripe ở đây — lock nhả khi method return (commit).
// Tách class riêng (không để chung với StripeWebhookService) vì gọi
// @Transactional từ chính class đó sẽ không đi qua proxy của Spring.
@Service
public class CaptureTransactionService {
    private static final Logger log = LoggerFactory.getLogger(CaptureTransactionService.class);

    private final BookingRepository bookingRepository;
    private final RoomCalendarService roomCalendarService;

    public CaptureTransactionService(BookingRepository bookingRepository, RoomCalendarService roomCalendarService) {
        this.bookingRepository = bookingRepository;
        this.roomCalendarService = roomCalendarService;
    }

    // NOT_STARTED -> IN_PROGRESS. true = lượt gọi này được quyền gọi
    // Stripe capture; false = không capture (đã có người claim, đã capture,
    // booking không còn hợp lệ...).
    @Transactional
    public boolean claimCapture(Long bookingId, String paymentIntentId) {
        Optional<Booking> optionalBooking = lockMatching(bookingId, paymentIntentId);
        if (optionalBooking.isEmpty()) {
            return false;
        }
        Booking booking = optionalBooking.get();
        if (booking.getPaymentStatus() != PaymentStatus.Pending
                && booking.getPaymentStatus() != PaymentStatus.PROCESSING) {
            log.warn("Skip capture booking {} intent {}: payment status {}",
                    bookingId, paymentIntentId, booking.getPaymentStatus());
            return false;
        }
        CaptureStatus captureStatus = captureStatusOf(booking);
        if (captureStatus != CaptureStatus.NOT_STARTED) {
            log.info("Skip capture booking {} intent {}: capture status {}",
                    bookingId, paymentIntentId, captureStatus);
            return false;
        }
        booking.setCaptureStatus(CaptureStatus.IN_PROGRESS);
        booking.setCaptureStartedAt(LocalDateTime.now());
        bookingRepository.save(booking);
        return true;
    }

    // Cho job reconcile: capture IN_PROGRESS từ trước cutoff coi như bị kẹt
    // -> claim lại (đặt lại captureStartedAt) để chỉ 1 lượt được retry.
    @Transactional
    public boolean reclaimStuckCapture(Long bookingId, String paymentIntentId, LocalDateTime cutoff) {
        Optional<Booking> optionalBooking = lockMatching(bookingId, paymentIntentId);
        if (optionalBooking.isEmpty()) {
            return false;
        }
        Booking booking = optionalBooking.get();
        if (captureStatusOf(booking) != CaptureStatus.IN_PROGRESS
                || booking.getCaptureStartedAt() == null
                || !booking.getCaptureStartedAt().isBefore(cutoff)) {
            return false;
        }
        booking.setCaptureStartedAt(LocalDateTime.now());
        bookingRepository.save(booking);
        return true;
    }

    // Stripe đã xác nhận tiền vào (succeeded) -> Completed + SUCCEEDED.
    // Idempotent: đã Completed thì không làm gì. Booking đã bị huỷ mà tiền
    // vẫn vào -> REFUND_PENDING (xử lý thủ công, không tự refund).
    @Transactional
    public boolean finalizePaid(Long bookingId, String paymentIntentId) {
        Optional<Booking> optionalBooking = lockMatching(bookingId, paymentIntentId);
        if (optionalBooking.isEmpty()) {
            return false;
        }
        Booking booking = optionalBooking.get();
        switch (booking.getPaymentStatus()) {
            case Pending, PROCESSING -> {
                // Calendar is missing nights (reclaimed by another booking after
                // expiry) -> room cannot be held: REFUND_PENDING like the Cancelled
                // branch + release the remaining nights.
                if (!roomCalendarService.confirm(booking)) {
                    booking.setPaymentStatus(PaymentStatus.REFUND_PENDING);
                    booking.setCaptureStatus(CaptureStatus.SUCCEEDED);
                    bookingRepository.save(booking);
                    roomCalendarService.release(booking);
                    log.error("INCONSISTENCY booking {} intent {}: payment succeeded but room nights were reclaimed -> REFUND_PENDING",
                            bookingId, paymentIntentId);
                    return true;
                }
                booking.setPaymentStatus(PaymentStatus.Completed);
                booking.setCaptureStatus(CaptureStatus.SUCCEEDED);
                bookingRepository.save(booking);
                log.info("Booking {} paid via intent {}", bookingId, paymentIntentId);
                return true;
            }
            case Completed -> {
                if (booking.getCaptureStatus() != CaptureStatus.SUCCEEDED) {
                    booking.setCaptureStatus(CaptureStatus.SUCCEEDED);
                    bookingRepository.save(booking);
                }
                return false;
            }
            case Cancelled -> {
                booking.setPaymentStatus(PaymentStatus.REFUND_PENDING);
                booking.setCaptureStatus(CaptureStatus.SUCCEEDED);
                bookingRepository.save(booking);
                log.error("INCONSISTENCY booking {} intent {}: payment succeeded but booking was cancelled -> REFUND_PENDING",
                        bookingId, paymentIntentId);
                return true;
            }
            default -> {
                log.warn("Booking {} intent {}: payment succeeded but status is {}, no change",
                        bookingId, paymentIntentId, booking.getPaymentStatus());
                return false;
            }
        }
    }

    // Stripe đang xử lý / đã authorize chưa capture -> PROCESSING (không huỷ).
    @Transactional
    public boolean markProcessing(Long bookingId, String paymentIntentId) {
        Optional<Booking> optionalBooking = lockMatching(bookingId, paymentIntentId);
        if (optionalBooking.isEmpty()) {
            return false;
        }
        Booking booking = optionalBooking.get();
        if (booking.getPaymentStatus() != PaymentStatus.Pending) {
            return false;
        }
        booking.setPaymentStatus(PaymentStatus.PROCESSING);
        bookingRepository.save(booking);
        // Make the calendar hold firm; missing nights are handled by finalizePaid (REFUND_PENDING).
        roomCalendarService.confirm(booking);
        log.info("Booking {} -> PROCESSING (intent {})", bookingId, paymentIntentId);
        return true;
    }

    // paymentIntentId null = booking không có intent nào (huỷ thẳng). Không
    // huỷ khi đang có capture chạy dở hoặc đã capture xong.
    @Transactional
    public boolean cancelIfEligible(Long bookingId, String paymentIntentId) {
        Optional<Booking> optionalBooking = bookingRepository.findByIdForUpdate(bookingId);
        if (optionalBooking.isEmpty()) {
            return false;
        }
        Booking booking = optionalBooking.get();
        if (!Objects.equals(booking.getStripePaymentId(), paymentIntentId)) {
            log.warn("Skip cancel booking {}: intent {} does not match stored intent {}",
                    bookingId, paymentIntentId, booking.getStripePaymentId());
            return false;
        }
        if (booking.getPaymentStatus() != PaymentStatus.Pending
                && booking.getPaymentStatus() != PaymentStatus.PROCESSING) {
            return false;
        }
        CaptureStatus captureStatus = captureStatusOf(booking);
        if (captureStatus == CaptureStatus.IN_PROGRESS || captureStatus == CaptureStatus.SUCCEEDED) {
            log.info("Skip cancel booking {}: capture status {}", bookingId, captureStatus);
            return false;
        }
        booking.setPaymentStatus(PaymentStatus.Cancelled);
        // Claim huỷ (CANCELLING) xong việc — chưa capture gì.
        if (captureStatus == CaptureStatus.CANCELLING) {
            booking.setCaptureStatus(CaptureStatus.NOT_STARTED);
        }
        bookingRepository.save(booking);
        roomCalendarService.release(booking);
        log.info("Booking {} -> Cancelled (intent {})", bookingId, paymentIntentId);
        return true;
    }

    // Cron chuẩn bị gọi Stripe cancel(): Pending + chưa capture -> CANCELLING
    // để claimCapture() (webhook / /sync / cron khác) từ chối trong lúc huỷ.
    // Đã CANCELLING (lượt trước timeout) -> claim lại, retry cùng idempotency key.
    @Transactional
    public boolean claimCancel(Long bookingId, String paymentIntentId) {
        Optional<Booking> optionalBooking = lockMatching(bookingId, paymentIntentId);
        if (optionalBooking.isEmpty()) {
            return false;
        }
        Booking booking = optionalBooking.get();
        if (booking.getPaymentStatus() != PaymentStatus.Pending) {
            return false;
        }
        CaptureStatus captureStatus = captureStatusOf(booking);
        if (captureStatus == CaptureStatus.IN_PROGRESS || captureStatus == CaptureStatus.SUCCEEDED) {
            log.info("Skip cancel claim booking {}: capture status {}", bookingId, captureStatus);
            return false;
        }
        booking.setCaptureStatus(CaptureStatus.CANCELLING);
        booking.setCaptureStartedAt(LocalDateTime.now());
        bookingRepository.save(booking);
        return true;
    }

    // Stripe không huỷ (intent vừa đổi trạng thái) hoặc claim huỷ bị kẹt quá
    // cutoff -> CANCELLING -> NOT_STARTED để capture được claim lại.
    // cutoff null = nhả luôn (chính lượt đang giữ claim).
    @Transactional
    public boolean releaseCancelClaim(Long bookingId, String paymentIntentId, LocalDateTime cutoff) {
        Optional<Booking> optionalBooking = lockMatching(bookingId, paymentIntentId);
        if (optionalBooking.isEmpty()) {
            return false;
        }
        Booking booking = optionalBooking.get();
        if (captureStatusOf(booking) != CaptureStatus.CANCELLING) {
            return false;
        }
        if (cutoff != null && booking.getCaptureStartedAt() != null
                && !booking.getCaptureStartedAt().isBefore(cutoff)) {
            return false;
        }
        booking.setCaptureStatus(CaptureStatus.NOT_STARTED);
        booking.setCaptureStartedAt(null);
        bookingRepository.save(booking);
        log.info("Booking {}: released cancel claim (intent {})", bookingId, paymentIntentId);
        return true;
    }

    // payment_failed: PROCESSING -> Pending để khách thử thẻ khác nếu chưa
    // hết hạn; hết hạn thì cron huỷ ở lượt quét sau. KHÔNG tự huỷ ở đây.
    @Transactional
    public boolean revertToPending(Long bookingId, String paymentIntentId) {
        Optional<Booking> optionalBooking = lockMatching(bookingId, paymentIntentId);
        if (optionalBooking.isEmpty()) {
            return false;
        }
        Booking booking = optionalBooking.get();
        CaptureStatus captureStatus = captureStatusOf(booking);
        if (booking.getPaymentStatus() != PaymentStatus.PROCESSING
                || captureStatus == CaptureStatus.IN_PROGRESS
                || captureStatus == CaptureStatus.SUCCEEDED) {
            return false;
        }
        booking.setPaymentStatus(PaymentStatus.Pending);
        bookingRepository.save(booking);
        // Back to a temporary hold until expirationTime.
        roomCalendarService.reopen(booking);
        log.info("Booking {} -> Pending after failed payment (intent {})", bookingId, paymentIntentId);
        return true;
    }

    // Gắn id intent vào booking nếu booking chưa có — không ghi đè id khác.
    // true = sau khi gọi, booking đang trỏ đúng intent này.
    @Transactional
    public boolean adoptPaymentIntentId(Long bookingId, String paymentIntentId) {
        Optional<Booking> optionalBooking = bookingRepository.findByIdForUpdate(bookingId);
        if (optionalBooking.isEmpty()) {
            return false;
        }
        Booking booking = optionalBooking.get();
        if (booking.getStripePaymentId() == null) {
            booking.setStripePaymentId(paymentIntentId);
            bookingRepository.save(booking);
            return true;
        }
        return booking.getStripePaymentId().equals(paymentIntentId);
    }

    // Intent bị huỷ trong lúc đang capture -> capture coi như thất bại.
    @Transactional
    public boolean markCaptureFailed(Long bookingId, String paymentIntentId) {
        Optional<Booking> optionalBooking = lockMatching(bookingId, paymentIntentId);
        if (optionalBooking.isEmpty()) {
            return false;
        }
        Booking booking = optionalBooking.get();
        if (captureStatusOf(booking) != CaptureStatus.IN_PROGRESS) {
            return false;
        }
        booking.setCaptureStatus(CaptureStatus.FAILED);
        bookingRepository.save(booking);
        return true;
    }

    private Optional<Booking> lockMatching(Long bookingId, String paymentIntentId) {
        Optional<Booking> optionalBooking = bookingRepository.findByIdForUpdate(bookingId);
        if (optionalBooking.isEmpty()) {
            log.warn("Booking {} not found (intent {})", bookingId, paymentIntentId);
            return Optional.empty();
        }
        if (paymentIntentId == null || !paymentIntentId.equals(optionalBooking.get().getStripePaymentId())) {
            log.warn("Booking {}: intent {} does not match stored intent {}",
                    bookingId, paymentIntentId, optionalBooking.get().getStripePaymentId());
            return Optional.empty();
        }
        return optionalBooking;
    }

    private CaptureStatus captureStatusOf(Booking booking) {
        return booking.getCaptureStatus() == null ? CaptureStatus.NOT_STARTED : booking.getCaptureStatus();
    }
}
