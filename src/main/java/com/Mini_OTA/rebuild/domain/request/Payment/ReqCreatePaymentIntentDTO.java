package com.Mini_OTA.rebuild.domain.request.Payment;

import lombok.Data;

@Data
public class ReqCreatePaymentIntentDTO {
    private Long bookingId;
    private String paymentMethodId;
    private boolean saveCard;
}
