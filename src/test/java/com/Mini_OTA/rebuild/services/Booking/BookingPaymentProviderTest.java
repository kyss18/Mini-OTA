package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

// Booking.getPaymentProvider() — suy ra cổng thanh toán cho response booking.
public class BookingPaymentProviderTest {

    private Booking booking(PaymentStatus status, String stripePaymentId) {
        Booking booking = new Booking();
        booking.setPaymentStatus(status);
        booking.setStripePaymentId(stripePaymentId);
        return booking;
    }

    @ParameterizedTest
    @EnumSource(PaymentStatus.class)
    void hasPaymentIntent_isStripe(PaymentStatus status) {
        assertEquals(PaymentProvider.STRIPE, booking(status, "pi_123").getPaymentProvider());
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = {"Completed", "REFUND_PENDING", "REFUNDED"})
    void paidWithoutPaymentIntent_isSePay(PaymentStatus status) {
        assertEquals(PaymentProvider.SEPAY, booking(status, null).getPaymentProvider());
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = {"Pending", "PROCESSING", "Cancelled"})
    void notPaidWithoutPaymentIntent_isUnknown(PaymentStatus status) {
        assertNull(booking(status, null).getPaymentProvider());
    }

    @Test
    void nullStatus_isUnknown() {
        assertNull(booking(null, null).getPaymentProvider());
    }
}
