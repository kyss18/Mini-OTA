package com.Mini_OTA.rebuild.domain.response.Payment;

import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PaymentInitResult {
    PaymentProvider paymentProvider;
    String clientSecret;
    String redirectUrl;

    String qrImageUrl;
    String transferContent;
    String bankAccountNumber;
    String bankName;
    BigDecimal amount;
}
