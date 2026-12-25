package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.ServiceUnavailable;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.CurrentUserHotel;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.stripe.exception.InvalidRequestException;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class BookingCancellationService {
    private static final Logger log = LoggerFactory.getLogger(BookingCancellationService.class);

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final AuthorizeUtil authorizeUtil;
    private final StripePaymentService stripePaymentService;
    private final CaptureTransactionService captureTransactionService;
    private final CurrentUserHotel currentUserHotel;

    public BookingCancellationService(BookingRepository bookingRepository,
                                      UserRepository userRepository,
                                      AuthorizeUtil authorizeUtil,
                                      StripePaymentService stripePaymentService,
                                      CaptureTransactionService captureTransactionService,
                                      CurrentUserHotel currentUserHotel) {
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.authorizeUtil = authorizeUtil;
        this.stripePaymentService = stripePaymentService;
        this.captureTransactionService = captureTransactionService;
        this.currentUserHotel = currentUserHotel;
    }

    public void cancel(Long bookingId) {
        Booking booking = bookingRepository.findBookingByUser_Authorize(bookingId)
                .orElseThrow(() -> new NotFound("This booking does not exist"));
        authorize(booking);
        assertCancellable(booking);
        doCancel(booking);
    }

    public void cancelForManagedHotel(Long bookingId) {
        Long hotelId = currentUserHotel.currentUserHotelId();
        Booking booking = bookingRepository.findBookingByUser_Authorize(bookingId)
                .orElseThrow(() -> new NotFound("This booking does not exist"));
        if (!Objects.equals(hotelId, hotelIdOf(booking))) {
            log.warn("Manager cancel booking {}: caller hotel {} does not own it", bookingId, hotelId);
            throw new NotFound("This booking does not exist");
        }
        assertCancellable(booking);
        doCancel(booking);
    }

    private void doCancel(Booking booking) {
        Long bookingId = booking.getId();
        String paymentIntentId = booking.getStripePaymentId();
        if (paymentIntentId == null) {
            if (!captureTransactionService.cancelIfEligible(bookingId, null)) {
                throw new Confict("Booking status changed, please refresh and try again");
            }
            log.info("Cancel booking {}: cancelled (no payment intent)", bookingId);
            return;
        }

        if (!captureTransactionService.claimCancel(bookingId, paymentIntentId)) {
            log.info("Cancel booking {}: rejected, payment is being captured (intent {})", bookingId, paymentIntentId);
            throw new Confict("Payment is being processed, this booking can no longer be cancelled");
        }
        PaymentIntent canceled;
        try {
            canceled = stripePaymentService.cancel(paymentIntentId, bookingId);
        } catch (InvalidRequestException e) {
            captureTransactionService.releaseCancelClaim(bookingId, paymentIntentId, null);
            log.warn("Cancel booking {}: Stripe refused to cancel intent {}: {}", bookingId, paymentIntentId, e.getMessage());
            throw new Confict("Payment is already in progress, this booking can no longer be cancelled");
        } catch (StripeException e) {
            captureTransactionService.releaseCancelClaim(bookingId, paymentIntentId, null);
            log.error("Cancel booking {}: Stripe error cancelling intent {}: {}", bookingId, paymentIntentId, e.getMessage());
            throw new ServiceUnavailable("Payment provider is temporarily unavailable, please try again");
        }

        if (!"canceled".equals(canceled.getStatus())) {
            captureTransactionService.releaseCancelClaim(bookingId, paymentIntentId, null);
            log.warn("Cancel booking {}: Stripe returned status {} for intent {}", bookingId, canceled.getStatus(), paymentIntentId);
            throw new Confict("Payment could not be cancelled, please try again");
        }
        if (!captureTransactionService.cancelIfEligible(bookingId, paymentIntentId)) {
            log.warn("Cancel booking {}: intent {} cancelled at Stripe but booking was not cancellable", bookingId, paymentIntentId);
            throw new Confict("Booking status changed, please refresh and try again");
        }
        log.info("Cancel booking {}: cancelled, Stripe intent {} cancelled", bookingId, paymentIntentId);
    }

    private void authorize(Booking booking) {
        if (authorizeUtil.check_role_all("BOOKING_CANCEL_ALL")) {
            return;
        }
        User caller = userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse(""))
                .orElseThrow(() -> new Forbidden("You are not authorized to cancel this booking"));
        if (authorizeUtil.check_role_all("BOOKING_CANCEL_ROOM")
                && caller.getHotel() != null
                && Objects.equals(caller.getHotel().getId(), hotelIdOf(booking))) {
            return;
        }
        if (authorizeUtil.check_role_all("BOOKING_CANCEL_OWN")
                && booking.getUser() != null
                && Objects.equals(booking.getUser().getId(), caller.getId())) {
            return;
        }
        log.warn("Cancel booking {}: caller {} not authorized", booking.getId(), caller.getId());
        throw new Forbidden("You are not authorized to cancel this booking");
    }

    private static Long hotelIdOf(Booking booking) {
        if (booking.getHotel() != null) {
            return booking.getHotel().getId();
        }
        if (booking.getBookingRooms() != null && !booking.getBookingRooms().isEmpty()) {
            return booking.getBookingRooms().get(0).getRoom().getHotel().getId();
        }
        return null;
    }

    private void assertCancellable(Booking booking) {
        PaymentStatus status = booking.getPaymentStatus();
        if (status == PaymentStatus.Cancelled) {
            throw new Confict("This booking is already cancelled");
        }
        if (status == PaymentStatus.Pending
                && booking.getExpirationTime() != null
                && booking.getExpirationTime().isBefore(LocalDateTime.now())) {
            throw new Confict("This booking has expired and cannot be cancelled");
        }
        if (status == PaymentStatus.Completed
                || status == PaymentStatus.REFUND_PENDING
                || status == PaymentStatus.REFUNDED) {
            throw new Confict("This booking is already paid and cannot be cancelled");
        }
        if (status == PaymentStatus.PROCESSING) {
            throw new Confict("Payment is being processed, this booking can no longer be cancelled");
        }
    }
}
