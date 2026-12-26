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

@Service
public class StripePaymentService {

    public PaymentIntent retrieve(String paymentIntentId) throws StripeException {
        return PaymentIntent.retrieve(paymentIntentId);
    }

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

    public Optional<PaymentIntent> findByBookingId(Long bookingId) throws StripeException {
        PaymentIntentSearchResult result = PaymentIntent.search(PaymentIntentSearchParams.builder()
                .setQuery("metadata['bookingId']:'" + bookingId + "'")
                .build());
        return result.getData().stream()
                .filter(pi -> !"canceled".equals(pi.getStatus()))
                .findFirst()
                .or(() -> result.getData().stream().findFirst());
    }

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
