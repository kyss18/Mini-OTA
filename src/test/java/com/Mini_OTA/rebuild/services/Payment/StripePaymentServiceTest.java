package com.Mini_OTA.rebuild.services.Payment;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.service.StripePaymentService;
import com.stripe.model.PaymentIntent;
import com.stripe.net.RequestOptions;
import com.stripe.param.PaymentIntentCaptureParams;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// docs/modules/Payment/Stripe/AuthenticationPayment.md mục 8 (verify) +
// test #37 (retry dùng đúng idempotency key).
public class StripePaymentServiceTest {
    private static final String PI = "pi_123";

    private final StripePaymentService stripePaymentService = new StripePaymentService();

    private Booking booking() {
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setStripePaymentId(PI);
        booking.setAmount(new BigDecimal("1500000"));
        return booking;
    }

    private PaymentIntent intent() {
        PaymentIntent intent = new PaymentIntent();
        intent.setId(PI);
        intent.setAmount(1500000L); // VND, zero-decimal: no ×100
        intent.setCurrency("vnd");
        intent.setMetadata(Map.of("bookingId", "1"));
        return intent;
    }

    @Test
    void verify_allMatch_true() {
        assertTrue(stripePaymentService.verify(booking(), intent()));
    }

    // #28
    @Test
    void verify_wrongIntentId_false() {
        PaymentIntent intent = intent();
        intent.setId("pi_other");
        assertFalse(stripePaymentService.verify(booking(), intent));
    }

    // #29
    @Test
    void verify_wrongMetadataBookingId_false() {
        PaymentIntent intent = intent();
        intent.setMetadata(Map.of("bookingId", "2"));
        assertFalse(stripePaymentService.verify(booking(), intent));
    }

    @Test
    void verify_missingMetadata_false() {
        PaymentIntent intent = intent();
        intent.setMetadata(null);
        assertFalse(stripePaymentService.verify(booking(), intent));
    }

    // #30
    @Test
    void verify_wrongAmount_false() {
        PaymentIntent intent = intent();
        intent.setAmount(100L);
        assertFalse(stripePaymentService.verify(booking(), intent));
    }

    // #31
    @Test
    void verify_wrongCurrency_false() {
        PaymentIntent intent = intent();
        intent.setCurrency("usd");
        assertFalse(stripePaymentService.verify(booking(), intent));
    }

    // #37: 2 lần capture (retry sau timeout / reclaim) dùng CÙNG 1 idempotency key.
    @Test
    void capture_retry_usesSameIdempotencyKey() throws Exception {
        PaymentIntent remote = mock(PaymentIntent.class);
        when(remote.capture(any(PaymentIntentCaptureParams.class), any(RequestOptions.class))).thenReturn(remote);
        try (MockedStatic<PaymentIntent> mocked = Mockito.mockStatic(PaymentIntent.class)) {
            mocked.when(() -> PaymentIntent.retrieve(PI)).thenReturn(remote);

            stripePaymentService.capture(PI, 1L);
            stripePaymentService.capture(PI, 1L);
        }

        ArgumentCaptor<RequestOptions> options = ArgumentCaptor.forClass(RequestOptions.class);
        verify(remote, times(2)).capture(any(PaymentIntentCaptureParams.class), options.capture());
        List<RequestOptions> calls = options.getAllValues();
        assertEquals("capture:booking:1:intent:" + PI, calls.get(0).getIdempotencyKey());
        assertEquals(calls.get(0).getIdempotencyKey(), calls.get(1).getIdempotencyKey());
    }
}
