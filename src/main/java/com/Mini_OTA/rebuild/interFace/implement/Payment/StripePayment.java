package com.Mini_OTA.rebuild.interFace.implement.Payment;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.response.Payment.PaymentInitResult;
import com.Mini_OTA.rebuild.interFace.PaymentGateWay;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.CaptureTransactionService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.PaymentMethod;
import com.stripe.net.RequestOptions;
import com.stripe.param.PaymentIntentCancelParams;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.PaymentIntentUpdateParams;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

@Service
public class StripePayment  implements PaymentGateWay {
    // Tiền tệ + cách quy đổi số tiền dùng chung với StripePaymentService.verify
    // — webhook/cron so khớp đúng con số đã gửi lên Stripe lúc tạo intent.
    public static final String CURRENCY = "usd";
    // Intent ở các trạng thái này chưa trừ tiền — khách thử lại thẻ khác thì
    // dùng lại intent cũ (đổi payment method) thay vì tạo intent mới.
    private static final Set<String> REUSABLE_STATUSES =
            Set.of("requires_payment_method", "requires_confirmation", "requires_action");

    private PaymentProvider paymentProvider;
    private final UserRepository userRepository;
    private final CaptureTransactionService captureTransactionService;

    public StripePayment(UserRepository userRepository, CaptureTransactionService captureTransactionService) {
        this.userRepository = userRepository;
        this.captureTransactionService = captureTransactionService;
    }

    public static long toCents(BigDecimal amount) {
        return amount.multiply(BigDecimal.valueOf(100)).longValueExact();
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
        if (booking.getStripePaymentId() != null) {
            PaymentIntent existing = PaymentIntent.retrieve(booking.getStripePaymentId());
            if (!REUSABLE_STATUSES.contains(existing.getStatus())) {
                throw new Confict("This booking already has a payment in progress");
            }
            PaymentIntent updated = existing.update(PaymentIntentUpdateParams.builder()
                    .setPaymentMethod(paymentMethodId)
                    .build());
            return new PaymentInitResult(getPaymentProvider(), updated.getClientSecret(), null, null, null, null, null, null);
        }
        PaymentIntentCreateParams params =
                PaymentIntentCreateParams.builder()
                        .setAmount(toCents(amount))
                        .setCurrency(CURRENCY)
                        .setCustomer(customerId)
                        .setPaymentMethod(paymentMethodId)
                        // Chỉ authorize — webhook amount_capturable_updated
                        // mới capture (xem StripeWebhookService).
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
                        )
                        .build();
        // Retry cùng request (mạng lỗi sau khi Stripe đã tạo) trả lại đúng
        // intent cũ thay vì tạo intent thứ 2 cho cùng booking.
        RequestOptions options = RequestOptions.builder()
                .setIdempotencyKey("create:booking:" + booking.getId() + ":pm:" + paymentMethodId)
                .build();
        PaymentIntent paymentIntent = PaymentIntent.create(params, options);
        // Lưu pi_xxx ngay — cron/webhook tìm booking qua id này. Booking đã
        // có intent khác (request song song) -> huỷ intent vừa tạo, trả 409.
        if (!captureTransactionService.adoptPaymentIntentId(booking.getId(), paymentIntent.getId())) {
            paymentIntent.cancel(PaymentIntentCancelParams.builder().build());
            throw new Confict("This booking already has a payment in progress");
        }
        // field "paymentProvider" ở trên chưa từng được gán (luôn null) — dùng
        // thẳng getPaymentProvider() cho đúng, tiện sửa vì đang đụng đúng dòng
        // này để thêm 5 field mới của PaymentInitResult (null hết, Stripe không
        // dùng tới).
        return new PaymentInitResult(getPaymentProvider(), paymentIntent.getClientSecret(), null, null, null, null, null, null);
    }
}
