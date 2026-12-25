package com.Mini_OTA.rebuild.domain.response.Booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class ResBookingRoomNightDTO {
    private LocalDate date;
    private BigDecimal price;
    private BigDecimal discount;
    @JsonProperty("final")
    private BigDecimal finalPrice;
    private Long discountId;
}
