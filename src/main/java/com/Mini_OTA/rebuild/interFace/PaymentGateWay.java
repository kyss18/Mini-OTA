package com.Mini_OTA.rebuild.interFace;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.response.Payment.PaymentInitResult;
import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import org.springframework.http.ResponseEntity;

public interface PaymentGateWay {
    PaymentProvider getPaymentProvider();

    // throws Exception — không còn ép kiểu StripeException. Interface này giờ
    // dùng chung cho cả SePay (không gọi SDK Stripe nên không bao giờ ném
    // StripeException). Override hẹp hơn (StripeException) ở StripePayment vẫn
    // hợp lệ, vì Java cho phép override khai báo exception hẹp hơn interface.
    PaymentInitResult createPayment(Booking booking, String paymentMethodId) throws Exception;
}
