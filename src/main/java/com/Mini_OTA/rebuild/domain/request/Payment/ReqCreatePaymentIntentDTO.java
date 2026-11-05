package com.Mini_OTA.rebuild.domain.request.Payment;

import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

@Data
public class ReqCreatePaymentIntentDTO {
    private Long bookingId;
    private String paymentMethodId;
    private boolean saveCard;
    // FE gửi "provider" hoặc "paymentProvider"; null = STRIPE.
    @JsonAlias("provider")
    private PaymentProvider paymentProvider;
}
