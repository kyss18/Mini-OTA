package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class StripeWebhookService {
    private static final Logger log = LoggerFactory.getLogger(StripeWebhookService.class);
    public static final long STUCK_CAPTURE_MINUTES = 5;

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

    public void onCapturable(String paymentIntentId) throws StripeException {
        PaymentIntent intent = stripePaymentService.retrieve(paymentIntentId);
        resolveBooking(intent).ifPresent(booking -> captureIfAuthorized(booking, intent));
    }

    public void captureIfAuthorized(Booking booking, PaymentIntent intent) {
        Long bookingId = booking.getId();
        String paymentIntentId = intent.getId();
        if (!"requires_capture".equals(intent.getStatus())) {
            log.info("Skip capture booking {} intent {}: status {}", bookingId, paymentIntentId, intent.getStatus());
            return;
        }
        if (!stripePaymentService.verify(booking, intent)) {
            log.error("INCONSISTENCY booking {} intent {}: authorized but amount/currency/booking mismatch, not captured",
                    bookingId, paymentIntentId);
            return;
        }
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(STUCK_CAPTURE_MINUTES);
        boolean claimed;
        if (booking.getCaptureStatus() == CaptureStatus.IN_PROGRESS) {
            claimed = captureTransactionService.reclaimStuckCapture(bookingId, paymentIntentId, cutoff);
        } else {
            if (booking.getCaptureStatus() == CaptureStatus.CANCELLING) {
                captureTransactionService.releaseCancelClaim(bookingId, paymentIntentId, cutoff);
            }
            claimed = captureTransactionService.claimCapture(bookingId, paymentIntentId);
        }
        if (claimed) {
            captureClaimed(bookingId, paymentIntentId);
        }
    }

    public void captureClaimed(Long bookingId, String paymentIntentId) {
        try {
            PaymentIntent captured = stripePaymentService.capture(paymentIntentId, bookingId);
            if ("succeeded".equals(captured.getStatus())) {
                captureTransactionService.finalizePaid(bookingId, paymentIntentId);
            } else {
                log.warn("Capture booking {} intent {} returned status {}, left IN_PROGRESS for reconcile",
                        bookingId, paymentIntentId, captured.getStatus());
            }
        } catch (StripeException e) {
            log.error("Capture booking {} intent {} failed: {}", bookingId, paymentIntentId, e.getMessage());
            recoverAfterCaptureError(bookingId, paymentIntentId);
        }
    }

    public void onSucceeded(String paymentIntentId) throws StripeException {
        PaymentIntent intent = stripePaymentService.retrieve(paymentIntentId);
        resolveBooking(intent).ifPresent(booking -> finalizeIfSucceeded(booking, intent));
    }

    public void finalizeIfSucceeded(Booking booking, PaymentIntent intent) {
        if (!"succeeded".equals(intent.getStatus())) {
            log.info("Skip finalize booking {} intent {}: status {}", booking.getId(), intent.getId(), intent.getStatus());
            return;
        }
        if (!stripePaymentService.verify(booking, intent)) {
            log.error("INCONSISTENCY booking {} intent {}: payment succeeded but amount/currency/booking mismatch",
                    booking.getId(), intent.getId());
            return;
        }
        captureTransactionService.finalizePaid(booking.getId(), intent.getId());
    }

    public void onFailed(String paymentIntentId) throws StripeException {
        PaymentIntent intent = stripePaymentService.retrieve(paymentIntentId);
        resolveBooking(intent).ifPresent(booking ->
                captureTransactionService.revertToPending(booking.getId(), paymentIntentId));
    }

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
                default -> log.warn("Capture booking {} intent {} uncertain (status {}), left IN_PROGRESS for reconcile",
                        bookingId, paymentIntentId, latest.getStatus());
            }
        } catch (StripeException e) {
            log.error("Recover capture booking {} intent {} failed: {}", bookingId, paymentIntentId, e.getMessage());
        }
    }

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
