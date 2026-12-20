package com.Mini_OTA.rebuild.interFace;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.response.Payment.PaymentInitResult;
import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.stripe.exception.StripeException;

public interface PaymentGateWay {
    PaymentProvider getPaymentProvider();
    PaymentInitResult createPayment(Booking booking,String paymentMethodId, boolean saveCard) throws StripeException;

}
