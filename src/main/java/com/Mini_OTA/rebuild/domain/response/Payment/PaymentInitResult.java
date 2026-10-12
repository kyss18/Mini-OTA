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

    // Chỉ SePay dùng 5 field dưới — chuyển khoản ngân hàng không có
    // clientSecret/redirectUrl như Stripe, FE cần đủ thông tin để tự vẽ QR +
    // hiện cho khách gõ tay nếu không quét được (xem SePayPayment).
    String qrImageUrl;
    String transferContent;
    String bankAccountNumber;
    String bankName;
    BigDecimal amount;
}
