package com.Mini_OTA.rebuild.interFace.implement.Payment;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.ExceptionMessageArrayList;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.response.Payment.PaymentInitResult;
import com.Mini_OTA.rebuild.interFace.PaymentGateWay;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.CaptureTransactionService;
import com.Mini_OTA.rebuild.service.StripeService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.PaymentMethod;
import com.stripe.net.RequestOptions;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.PaymentIntentUpdateParams;
import com.stripe.param.common.EmptyParam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
public class StripePayment  implements PaymentGateWay {
    private static final Logger log = LoggerFactory.getLogger(StripePayment.class);
    public static final String CURRENCY = "vnd";

    private final UserRepository userRepository;
    private final StripeService stripeService;
    private final CaptureTransactionService captureTransactionService;
    private final BookingRepository bookingRepository;

    public StripePayment(UserRepository userRepository, StripeService stripeService,
                         CaptureTransactionService captureTransactionService,
                         BookingRepository bookingRepository) {
        this.userRepository = userRepository;
        this.stripeService = stripeService;
        this.captureTransactionService = captureTransactionService;
        this.bookingRepository = bookingRepository;
    }

    public static Long toStripeAmount(BigDecimal amount) {
        return amount.setScale(0, java.math.RoundingMode.HALF_UP).longValueExact();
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
        BigDecimal payable = booking.resolvePayableAmount();
        if (payable == null || payable.signum() <= 0) {
            throw new ExceptionMessageArrayList(List.of("This booking has nothing to pay"));
        }
        PaymentIntent paymentIntent = booking.getStripePaymentId() != null
                ? PaymentIntent.retrieve(booking.getStripePaymentId())
                : createOrReuseBaseIntent(booking);

        assertUpdatable(paymentIntent);
        paymentIntent = applyPaymentOptions(paymentIntent, paymentMethodId, saveCard);

        return new PaymentInitResult(
                getPaymentProvider(),
                paymentIntent.getClientSecret(),
                null,null,null,null,null,null
        );
    }

    private PaymentIntent createOrReuseBaseIntent(Booking booking) throws StripeException {
        PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                .setAmount(toStripeAmount(booking.resolvePayableAmount()))
                .setCurrency(CURRENCY)
                .setCaptureMethod(PaymentIntentCreateParams.CaptureMethod.MANUAL)
                .putMetadata("bookingId", booking.getId().toString())
                .setAutomaticPaymentMethods(
                        PaymentIntentCreateParams.AutomaticPaymentMethods
                                .builder()
                                .setEnabled(true)
                                .build()
                )
                .build();
        RequestOptions options = RequestOptions.builder()
                .setIdempotencyKey("create:booking:" + booking.getId())
                .build();
        PaymentIntent paymentIntent = PaymentIntent.create(params, options);

        if (captureTransactionService.adoptPaymentIntentId(booking.getId(), paymentIntent.getId())) {
            return paymentIntent;
        }
        String storedId = bookingRepository.findById(booking.getId())
                .map(Booking::getStripePaymentId)
                .orElseThrow(() -> new IllegalStateException("Booking not found"));
        log.warn("Booking {} already linked to intent {}, ignoring new intent {}",
                booking.getId(), storedId, paymentIntent.getId());
        return PaymentIntent.retrieve(storedId);
    }

    private void assertUpdatable(PaymentIntent paymentIntent) {
        switch (paymentIntent.getStatus()) {
            case "requires_payment_method", "requires_confirmation", "requires_action" -> {
            }
            case "canceled" -> throw new IllegalStateException("Payment intent was canceled");
            default -> throw new IllegalStateException(
                    "Payment already in progress (status: " + paymentIntent.getStatus() + ")");
        }
    }

    private PaymentIntent applyPaymentOptions(PaymentIntent paymentIntent, String paymentMethodId, boolean saveCard)
            throws StripeException {
        String customerId = null;
        String targetPaymentMethod = null;
        String targetSetupFutureUsage = null;

        if (paymentMethodId != null && !paymentMethodId.isBlank()) {
            customerId = requireOwnedPaymentMethod(paymentMethodId);
            targetPaymentMethod = paymentMethodId;
        }
        else if (saveCard) {
            customerId = stripeService.getOrCreateCustomer();
            targetSetupFutureUsage = "off_session";
        }

        boolean customerChanged = customerId != null && !customerId.equals(paymentIntent.getCustomer());
        boolean paymentMethodChanged = !Objects.equals(targetPaymentMethod, paymentIntent.getPaymentMethod());
        boolean setupFutureUsageChanged = !Objects.equals(targetSetupFutureUsage, paymentIntent.getSetupFutureUsage());
        if (!customerChanged && !paymentMethodChanged && !setupFutureUsageChanged) {
            return paymentIntent;
        }

        PaymentIntentUpdateParams.Builder builder = PaymentIntentUpdateParams.builder();
        if (customerChanged) {
            builder.setCustomer(customerId);
        }
        if (paymentMethodChanged) {
            if (targetPaymentMethod != null) {
                builder.setPaymentMethod(targetPaymentMethod);
            } else {
                builder.setPaymentMethod(EmptyParam.EMPTY);
            }
        }
        if (setupFutureUsageChanged) {
            if (targetSetupFutureUsage != null) {
                builder.setSetupFutureUsage(PaymentIntentUpdateParams.SetupFutureUsage.OFF_SESSION);
            } else {
                builder.setSetupFutureUsage(EmptyParam.EMPTY);
            }
        }
        return paymentIntent.update(builder.build());
    }

    private String requireOwnedPaymentMethod(String paymentMethodId) throws StripeException {
        Long userId = JwtUtils.getIdUserLogin();
        User user = userRepository.findById(userId)
                .orElseThrow();

        String customerId = user.getStripeCustomerId();
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalStateException(
                    "Stripe customer does not exist"
            );
        }

        PaymentMethod paymentMethod = PaymentMethod.retrieve(paymentMethodId);
        if (!customerId.equals(paymentMethod.getCustomer())) {
            throw new IllegalArgumentException(
                    "Payment method does not belong to this customer"
            );
        }
        return customerId;
    }
}
