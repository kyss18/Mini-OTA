package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.interFace.implement.Payment.StripePayment;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.PaymentIntentSearchResult;
import com.stripe.net.RequestOptions;
import com.stripe.param.PaymentIntentCancelParams;
import com.stripe.param.PaymentIntentCaptureParams;
import com.stripe.param.PaymentIntentSearchParams;
import org.springframework.stereotype.Service;

import java.util.Optional;

// Bọc các lời gọi static của Stripe SDK (PaymentIntent.retrieve/capture/...)
// thành bean để webhook/cron mock được trong unit test. KHÔNG đụng DB —
// gọi ở đây thì không được đang giữ transaction/lock nào.
@Service
public class StripePaymentService {

    public PaymentIntent retrieve(String paymentIntentId) throws StripeException {
        return PaymentIntent.retrieve(paymentIntentId);
    }

    // Idempotency key cố định theo booking + intent: retry cùng 1 lượt capture
    // (webhook trùng, job reconcile) không bao giờ capture 2 lần.
    public PaymentIntent capture(String paymentIntentId, Long bookingId) throws StripeException {
        PaymentIntent intent = PaymentIntent.retrieve(paymentIntentId);
        RequestOptions options = RequestOptions.builder()
                .setIdempotencyKey("capture:booking:" + bookingId + ":intent:" + paymentIntentId)
                .build();
        return intent.capture(PaymentIntentCaptureParams.builder().build(), options);
    }

    public PaymentIntent cancel(String paymentIntentId, Long bookingId) throws StripeException {
        PaymentIntent intent = PaymentIntent.retrieve(paymentIntentId);
        RequestOptions options = RequestOptions.builder()
                .setIdempotencyKey("cancel:booking:" + bookingId + ":intent:" + paymentIntentId)
                .build();
        return intent.cancel(PaymentIntentCancelParams.builder()
                .setCancellationReason(PaymentIntentCancelParams.CancellationReason.ABANDONED)
                .build(), options);
    }

    // Tìm lại PaymentIntent đã tạo cho booking nhưng chưa kịp lưu id vào DB
    // (StripePayment luôn gắn metadata.bookingId). Search API của Stripe có độ
    // trễ ~1 phút nên intent vừa tạo có thể chưa tìm thấy ngay.
    public Optional<PaymentIntent> findByBookingId(Long bookingId) throws StripeException {
        PaymentIntentSearchResult result = PaymentIntent.search(PaymentIntentSearchParams.builder()
                .setQuery("metadata['bookingId']:'" + bookingId + "'")
                .build());
        // Nhiều intent cho cùng 1 booking -> ưu tiên cái chưa bị huỷ.
        return result.getData().stream()
                .filter(pi -> !"canceled".equals(pi.getStatus()))
                .findFirst()
                .or(() -> result.getData().stream().findFirst());
    }

    // PaymentIntent có đúng là của booking này, đúng số tiền + tiền tệ mà
    // StripePayment đã tạo không.
    public boolean verify(Booking booking, PaymentIntent intent) {
        if (booking.getStripePaymentId() != null && !booking.getStripePaymentId().equals(intent.getId())) {
            return false;
        }
        String metadataBookingId = intent.getMetadata() == null ? null : intent.getMetadata().get("bookingId");
        if (metadataBookingId == null || !metadataBookingId.equals(String.valueOf(booking.getId()))) {
            return false;
        }
        Long expectedAmount = StripePayment.toStripeAmount(booking.resolvePayableAmount());
        return expectedAmount.equals(intent.getAmount())
                && StripePayment.CURRENCY.equalsIgnoreCase(intent.getCurrency());
    }
}
