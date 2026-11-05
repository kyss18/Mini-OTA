package com.Mini_OTA.rebuild.domain.response.Payment;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class StripeBalanceDTO {
    Long available;
    Long pending;
    Long total;
    String currency;
}
