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

// PATCH /bookings/{id}/cancel — xem docs/modules/Booking/cancelbooking.md.
// Booking đã huỷ hoặc đã hết hạn thì không huỷ được; còn lại huỷ. Booking có
// PaymentIntent Stripe: huỷ intent bên Stripe TRƯỚC (nhả tiền đang giữ), giữ
// claim CANCELLING trong lúc gọi để webhook / cron / /sync không capture
// chen vào (dùng chung cơ chế với cron hết hạn — CaptureTransactionService).
@Service
public class BookingCancellationService {
    private static final Logger log = LoggerFactory.getLogger(BookingCancellationService.class);

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final AuthorizeUtil authorizeUtil;
    private final StripePaymentService stripePaymentService;
    private final CaptureTransactionService captureTransactionService;

    public BookingCancellationService(BookingRepository bookingRepository,
                                      UserRepository userRepository,
                                      AuthorizeUtil authorizeUtil,
                                      StripePaymentService stripePaymentService,
                                      CaptureTransactionService captureTransactionService) {
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.authorizeUtil = authorizeUtil;
        this.stripePaymentService = stripePaymentService;
        this.captureTransactionService = captureTransactionService;
    }

    public void cancel(Long bookingId) {
        Booking booking = bookingRepository.findBookingByUser_Authorize(bookingId)
                .orElseThrow(() -> new NotFound("This booking does not exist"));
        authorize(booking);
        assertCancellable(booking);

        String paymentIntentId = booking.getStripePaymentId();
        if (paymentIntentId == null) {
            // Chưa có PaymentIntent: huỷ thẳng dưới lock (cancelIfEligible
            // kiểm tra lại trạng thái + intent vẫn null).
            if (!captureTransactionService.cancelIfEligible(bookingId, null)) {
                throw new Confict("Booking status changed, please refresh and try again");
            }
            log.info("Cancel booking {}: cancelled (no payment intent)", bookingId);
            return;
        }

        // Lock + CANCELLING: capture không được claim trong lúc huỷ bên Stripe.
        if (!captureTransactionService.claimCancel(bookingId, paymentIntentId)) {
            log.info("Cancel booking {}: rejected, payment is being captured (intent {})", bookingId, paymentIntentId);
            throw new Confict("Payment is being processed, this booking can no longer be cancelled");
        }
        PaymentIntent canceled;
        try {
            canceled = stripePaymentService.cancel(paymentIntentId, bookingId);
        } catch (InvalidRequestException e) {
            // Stripe không huỷ được — thường do khách vừa trả xong (intent đã
            // processing / succeeded). Nhả claim để luồng thanh toán chạy tiếp.
            captureTransactionService.releaseCancelClaim(bookingId, paymentIntentId, null);
            log.warn("Cancel booking {}: Stripe refused to cancel intent {}: {}", bookingId, paymentIntentId, e.getMessage());
            throw new Confict("Payment is already in progress, this booking can no longer be cancelled");
        } catch (StripeException e) {
            // Không biết Stripe đã huỷ chưa -> không đổi booking. Nếu thật ra đã
            // huỷ, webhook payment_intent.canceled sẽ huỷ booking.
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

    // Đủ 1 trong 3 quyền: CANCEL_ALL (admin), CANCEL_ROOM (nhân viên đúng hotel
    // của booking), CANCEL_OWN (chủ booking).
    private void authorize(Booking booking) {
        if (authorizeUtil.check_role_all("BOOKING_CANCEL_ALL")) {
            return;
        }
        User caller = userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse(""))
                .orElseThrow(() -> new Forbidden("You are not authorized to cancel this booking"));
        if (authorizeUtil.check_role_all("BOOKING_CANCEL_ROOM")
                && caller.getHotel() != null
                && booking.getBookingRooms() != null && !booking.getBookingRooms().isEmpty()
                && Objects.equals(caller.getHotel().getId(),
                booking.getBookingRooms().get(0).getRoom().getHotel().getId())) {
            return;
        }
        // booking.getUser() null = booking khách vãng lai — chỉ admin / nhân
        // viên hotel huỷ được.
        if (authorizeUtil.check_role_all("BOOKING_CANCEL_OWN")
                && booking.getUser() != null
                && Objects.equals(booking.getUser().getId(), caller.getId())) {
            return;
        }
        log.warn("Cancel booking {}: caller {} not authorized", booking.getId(), caller.getId());
        throw new Forbidden("You are not authorized to cancel this booking");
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
        // Đã trả tiền / đang hoàn tiền: huỷ ở đây sẽ mất tiền khách (chưa có
        // luồng refund tự động).
        if (status == PaymentStatus.Completed
                || status == PaymentStatus.REFUND_PENDING
                || status == PaymentStatus.REFUNDED) {
            throw new Confict("This booking is already paid and cannot be cancelled");
        }
        // Stripe đang xử lý tiền — intent processing không huỷ được.
        if (status == PaymentStatus.PROCESSING) {
            throw new Confict("Payment is being processed, this booking can no longer be cancelled");
        }
    }
}
