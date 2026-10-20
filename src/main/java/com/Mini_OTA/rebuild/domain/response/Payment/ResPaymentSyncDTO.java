package com.Mini_OTA.rebuild.domain.response.Payment;

import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

// Response của POST /payments/{bookingId}/sync — trạng thái booking SAU khi
// backend đối soát với Stripe. stripeStatus null = không cần hỏi Stripe
// (booking đã Completed/Cancelled...).
@Getter
@Setter
@AllArgsConstructor
public class ResPaymentSyncDTO {
    private Long bookingId;
    private PaymentStatus paymentStatus;
    private CaptureStatus captureStatus;
    private String stripeStatus;
}
