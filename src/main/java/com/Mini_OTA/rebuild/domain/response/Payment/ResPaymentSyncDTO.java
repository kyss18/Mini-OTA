package com.Mini_OTA.rebuild.domain.response.Payment;

import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class ResPaymentSyncDTO {
    private Long bookingId;
    private PaymentStatus paymentStatus;
    private CaptureStatus captureStatus;
    private String stripeStatus;
}
