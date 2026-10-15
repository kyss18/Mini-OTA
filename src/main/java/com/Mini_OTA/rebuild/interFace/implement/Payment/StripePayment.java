package com.Mini_OTA.rebuild.interFace.implement.Payment;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.response.Payment.PaymentInitResult;
import com.Mini_OTA.rebuild.interFace.PaymentGateWay;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.CaptureTransactionService;
import com.Mini_OTA.rebuild.service.StripeService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.PaymentMethod;
import com.stripe.param.PaymentIntentCreateParams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class StripePayment  implements PaymentGateWay {
    private static final Logger log = LoggerFactory.getLogger(StripePayment.class);
    // StripePaymentService.verify so khớp intent với 2 giá trị này.
    public static final String CURRENCY = "usd";

    private final UserRepository userRepository;
    private final StripeService stripeService;
    private final CaptureTransactionService captureTransactionService;

    public StripePayment(UserRepository userRepository, StripeService stripeService,
                         CaptureTransactionService captureTransactionService) {
        this.userRepository = userRepository;
        this.stripeService = stripeService;
        this.captureTransactionService = captureTransactionService;
    }

    public static Long toCents(BigDecimal amount) {
        return amount.multiply(BigDecimal.valueOf(100)).longValueExact();
    }

    @Override
    public PaymentProvider getPaymentProvider() {
        return PaymentProvider.STRIPE;
    }

    @Override
    public PaymentInitResult createPayment(
            Booking booking,
            String paymentMethodId,
            boolean saveCard
    ) throws StripeException {

        PaymentIntentCreateParams.Builder builder =
                PaymentIntentCreateParams.builder()
                        .setAmount(toCents(booking.getAmount()))
                        .setCurrency(CURRENCY)
                        // Manual capture: webhook amount_capturable_updated
                        // capture tiền (xem docs/modules/Payment/Stripe/Webhook.md).
                        .setCaptureMethod(PaymentIntentCreateParams.CaptureMethod.MANUAL)
                        .putMetadata(
                                "bookingId",
                                booking.getId().toString()
                        )
                        .setAutomaticPaymentMethods(
                                PaymentIntentCreateParams.AutomaticPaymentMethods
                                        .builder()
                                        .setEnabled(true)
                                        .build()
                        );

        // CASE 1: User chọn saved card
        if (paymentMethodId != null && !paymentMethodId.isBlank()) {

            Long userId = JwtUtils.getIdUserLogin();

            User user = userRepository.findById(userId)
                    .orElseThrow();

            String customerId = user.getStripeCustomerId();

            if (customerId == null || customerId.isBlank()) {
                throw new IllegalStateException(
                        "Stripe customer does not exist"
                );
            }

            PaymentMethod paymentMethod =
                    PaymentMethod.retrieve(paymentMethodId);

            if (!customerId.equals(paymentMethod.getCustomer())) {
                throw new IllegalArgumentException(
                        "Payment method does not belong to this customer"
                );
            }

            builder.setCustomer(customerId);
            builder.setPaymentMethod(paymentMethodId);
        }

        // CASE 2: New card
        // Không có paymentMethodId
        // Stripe.js sẽ cung cấp thẻ khi confirmCardPayment()
        // saveCard = true → gắn Customer + lưu thẻ sau khi thanh toán thành công
        else if (saveCard) {
            String customerId = stripeService.getOrCreateCustomer();
            builder.setCustomer(customerId);
            builder.setSetupFutureUsage(
                    PaymentIntentCreateParams.SetupFutureUsage.OFF_SESSION
            );
        }

        PaymentIntent paymentIntent =
                PaymentIntent.create(builder.build());

        // Lưu id intent để cron/webhook tìm đúng booking. Lỗi ở đây vẫn phục
        // hồi được qua metadata.bookingId (StripePaymentService.findByBookingId).
        if (!captureTransactionService.adoptPaymentIntentId(booking.getId(), paymentIntent.getId())) {
            log.warn("Booking {} already linked to another intent, new intent {} not stored",
                    booking.getId(), paymentIntent.getId());
        }

        return new PaymentInitResult(
                getPaymentProvider(),
                paymentIntent.getClientSecret(),
                null,null,null,null,null,null
        );
    }
}
