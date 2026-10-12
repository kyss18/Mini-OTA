package com.Mini_OTA.rebuild.interFace.implement.Payment;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.response.Payment.PaymentInitResult;
import com.Mini_OTA.rebuild.interFace.PaymentGateWay;
import com.Mini_OTA.rebuild.repository.UserRepository;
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

    public StripePayment(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public PaymentProvider getPaymentProvider() {
        return PaymentProvider.STRIPE;
    }

    @Override
    public PaymentInitResult createPayment(Booking booking,String paymentMethodId) throws StripeException {
        BigDecimal amount = booking.getAmount();

        Long userId = JwtUtils.getIdUserLogin();
        User user = userRepository.findById(userId).orElseThrow();

        String customerId = user.getStripeCustomerId();
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalStateException("Stripe customer does not exist");
        }
        PaymentMethod paymentMethod =
                PaymentMethod.retrieve(paymentMethodId);
        if (!customerId.equals(paymentMethod.getCustomer())) {
            throw new IllegalArgumentException(
                    "Payment method does not belong to this customer"
            );
        }
        long amountInCents = amount
                .multiply(BigDecimal.valueOf(100))
                .longValueExact();
        PaymentIntentCreateParams params =
                PaymentIntentCreateParams.builder()
                        .setAmount(amountInCents)
                        .setCurrency("usd")
                        .setCustomer(customerId)
                        .setPaymentMethod(paymentMethodId)
                        .putMetadata(
                                "bookingId",
                                booking.getId().toString()
                        )
                        .setAutomaticPaymentMethods(
                                PaymentIntentCreateParams.AutomaticPaymentMethods
                                        .builder()
                                        .setEnabled(true)
                                        .build()
                        )
                        .build();
        PaymentIntent paymentIntent = PaymentIntent.create(params);
        // field "paymentProvider" ở trên chưa từng được gán (luôn null) — dùng
        // thẳng getPaymentProvider() cho đúng, tiện sửa vì đang đụng đúng dòng
        // này để thêm 5 field mới của PaymentInitResult (null hết, Stripe không
        // dùng tới).
        return new PaymentInitResult(getPaymentProvider(), paymentIntent.getClientSecret(), null, null, null, null, null, null);
    }
}
