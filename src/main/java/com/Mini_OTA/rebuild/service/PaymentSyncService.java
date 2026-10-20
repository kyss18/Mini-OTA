package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.ServiceUnavailable;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.response.Payment.ResPaymentSyncDTO;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.HashUtils;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.RoleEnum;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Objects;
import java.util.Optional;

// POST /payments/{bookingId}/sync — xem docs/modules/Payment/Stripe/Sync.md.
// FE gọi ngay sau khi confirm thanh toán bằng Stripe.js để khỏi chờ
// webhook/cron. Không tin trạng thái FE gửi: luôn retrieve intent từ Stripe
// rồi đi đúng luồng dùng chung với webhook + cron (StripeWebhookService /
// CaptureTransactionService) — không có logic capture riêng ở đây.
@Service
public class PaymentSyncService {
    private static final Logger log = LoggerFactory.getLogger(PaymentSyncService.class);

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final StripePaymentService stripePaymentService;
    private final StripeWebhookService stripeWebhookService;
    private final CaptureTransactionService captureTransactionService;

    public PaymentSyncService(BookingRepository bookingRepository,
                              UserRepository userRepository,
                              StripePaymentService stripePaymentService,
                              StripeWebhookService stripeWebhookService,
                              CaptureTransactionService captureTransactionService) {
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.stripePaymentService = stripePaymentService;
        this.stripeWebhookService = stripeWebhookService;
        this.captureTransactionService = captureTransactionService;
    }

    public ResPaymentSyncDTO sync(Long bookingId, String guestAccessToken) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFound("Booking not found"));
        authorize(booking, guestAccessToken);

        // Đã chốt rồi -> không capture lại, không mở lại booking đã huỷ.
        if (booking.getPaymentStatus() != PaymentStatus.Pending
                && booking.getPaymentStatus() != PaymentStatus.PROCESSING) {
            return toDTO(booking, null);
        }
        String paymentIntentId = booking.getStripePaymentId();
        if (paymentIntentId == null) {
            throw new Confict("Booking has no Stripe payment");
        }

        PaymentIntent intent;
        try {
            intent = stripePaymentService.retrieve(paymentIntentId);
        } catch (StripeException e) {
            log.error("Sync booking {} intent {}: Stripe error {}", bookingId, paymentIntentId, e.getMessage());
            throw new ServiceUnavailable("Payment provider is temporarily unavailable, please retry");
        }

        switch (intent.getStatus()) {
            case "processing" -> captureTransactionService.markProcessing(bookingId, paymentIntentId);
            // Claim bằng lock; lượt khác (webhook/cron/sync) đã claim thì bỏ qua.
            case "requires_capture" -> stripeWebhookService.captureIfAuthorized(booking, intent);
            case "succeeded" -> stripeWebhookService.finalizeIfSucceeded(booking, intent);
            case "canceled" -> {
                captureTransactionService.markCaptureFailed(bookingId, paymentIntentId);
                captureTransactionService.cancelIfEligible(bookingId, paymentIntentId);
            }
            // requires_payment_method / requires_confirmation / requires_action:
            // khách chưa trả xong -> giữ nguyên.
            default -> {
            }
        }

        Booking latest = bookingRepository.findById(bookingId).orElse(booking);
        return toDTO(latest, intent.getStatus());
    }

    // Có JWT: chủ booking hoặc ADMIN. Không có JWT: booking khách vãng lai +
    // đúng token đã cấp lúc tạo booking (so hash, constant-time).
    private void authorize(Booking booking, String guestAccessToken) {
        String currentEmail = JwtUtils.getCurrentUserLogin().orElse("");
        if (!currentEmail.isBlank()) {
            Optional<User> optionalUser = userRepository.findByEmail(currentEmail);
            if (optionalUser.isPresent()) {
                User user = optionalUser.get();
                boolean isOwner = booking.getUser() != null
                        && Objects.equals(booking.getUser().getId(), user.getId());
                if (isOwner || user.getRole() == RoleEnum.ADMIN) {
                    return;
                }
            }
            throw new Forbidden("You do not have access to this booking");
        }
        if (booking.getUser() == null
                && booking.getGuestAccessTokenHash() != null
                && guestAccessToken != null && !guestAccessToken.isBlank()
                && MessageDigest.isEqual(
                        HashUtils.sha256Hex(guestAccessToken).getBytes(StandardCharsets.UTF_8),
                        booking.getGuestAccessTokenHash().getBytes(StandardCharsets.UTF_8))) {
            return;
        }
        throw new Forbidden("You do not have access to this booking");
    }

    private ResPaymentSyncDTO toDTO(Booking booking, String stripeStatus) {
        CaptureStatus captureStatus = booking.getCaptureStatus() == null
                ? CaptureStatus.NOT_STARTED
                : booking.getCaptureStatus();
        return new ResPaymentSyncDTO(booking.getId(), booking.getPaymentStatus(), captureStatus, stripeStatus);
    }
}
