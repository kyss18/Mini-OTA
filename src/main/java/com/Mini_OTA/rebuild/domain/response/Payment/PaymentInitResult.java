package com.Mini_OTA.rebuild.domain.response.Payment;

import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class PaymentInitResult {
    PaymentProvider paymentProvider;
    String clientSecret;
    String redirectUrl;


}
