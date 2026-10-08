package com.Mini_OTA.rebuild.interFace.implement.Payment;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.response.Payment.PaymentInitResult;
import com.Mini_OTA.rebuild.interFace.PaymentGateWay;
import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.stripe.exception.StripeException;

public class MomoPayment implements PaymentGateWay {
    @Override
    public PaymentProvider getPaymentProvider() {
        return null;
    }

    @Override
    public PaymentInitResult createPayment(Booking booking,String paymentMethodId, boolean saveCard) throws StripeException {
        return null;
    }
}
