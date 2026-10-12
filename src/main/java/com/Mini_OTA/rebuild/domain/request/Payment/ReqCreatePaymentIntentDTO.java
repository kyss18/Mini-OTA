package com.Mini_OTA.rebuild.domain.request.Payment;

import lombok.Data;

@Data
public class ReqCreatePaymentIntentDTO {
    private Long bookingId;
    private String paymentMethodId;
    // "SEPAY" -> chuyển khoản ngân hàng; để trống/bất kỳ giá trị khác -> Stripe
    // (giữ hành vi cũ, FE Stripe hiện tại không gửi field này).
    private String provider;
}
