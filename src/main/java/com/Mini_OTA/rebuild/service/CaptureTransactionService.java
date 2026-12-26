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

@Service
public class CaptureTransactionService {
    private static final Logger log = LoggerFactory.getLogger(CaptureTransactionService.class);

    private final BookingRepository bookingRepository;
    private final RoomCalendarService roomCalendarService;

    public CaptureTransactionService(BookingRepository bookingRepository, RoomCalendarService roomCalendarService) {
        this.bookingRepository = bookingRepository;
        this.roomCalendarService = roomCalendarService;
    }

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

    @Transactional
    public boolean finalizePaid(Long bookingId, String paymentIntentId) {
        Optional<Booking> optionalBooking = lockMatching(bookingId, paymentIntentId);
        if (optionalBooking.isEmpty()) {
            return false;
        }
        Booking booking = optionalBooking.get();
        switch (booking.getPaymentStatus()) {
            case Pending, PROCESSING -> {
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
        roomCalendarService.confirm(booking);
        log.info("Booking {} -> PROCESSING (intent {})", bookingId, paymentIntentId);
        return true;
    }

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
        if (captureStatus == CaptureStatus.CANCELLING) {
            booking.setCaptureStatus(CaptureStatus.NOT_STARTED);
        }
        bookingRepository.save(booking);
        roomCalendarService.release(booking);
        log.info("Booking {} -> Cancelled (intent {})", bookingId, paymentIntentId);
        return true;
    }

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
        roomCalendarService.reopen(booking);
        log.info("Booking {} -> Pending after failed payment (intent {})", bookingId, paymentIntentId);
        return true;
    }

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
