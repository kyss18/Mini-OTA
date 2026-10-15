package com.Mini_OTA.rebuild.interFace.implement.Payment;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.response.Payment.PaymentInitResult;
import com.Mini_OTA.rebuild.interFace.PaymentGateWay;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.StripeService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.PaymentMethod;
import com.stripe.param.PaymentIntentCreateParams;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class StripePayment  implements PaymentGateWay {
    private PaymentProvider paymentProvider;
    private final UserRepository userRepository;
    private final StripeService stripeService;

    public StripePayment(UserRepository userRepository, StripeService stripeService) {
        this.userRepository = userRepository;
        this.stripeService = stripeService;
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

        BigDecimal amount = booking.getAmount();

        long amountInCents = amount
                .multiply(BigDecimal.valueOf(100))
                .longValueExact();

        PaymentIntentCreateParams.Builder builder =
                PaymentIntentCreateParams.builder()
                        .setAmount(amountInCents)
                        .setCurrency("usd")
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

        return new PaymentInitResult(
                getPaymentProvider(),
                paymentIntent.getClientSecret(),
                null
        );
    }
}
