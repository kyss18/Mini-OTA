package com.Mini_OTA.rebuild.domain.response.Booking;

import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ResBookingDTO {
    private Long bookingId;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private PaymentStatus status;
    private PaymentStatus paymentStatus;
    private PaymentProvider paymentProvider;
    private String stripePaymentIntentId;
    private LocalDateTime expirationTime;
    private LocalDateTime serverTime;
    private Long nights;
    private BigDecimal totalAmount;
    private BigDecimal subtotalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payableAmount;
    private List<ResBookingRoomDTO> rooms;
    private String hotelName;
    private String hotelAddress;
    private String guestFullName;
    private String guestEmail;
    private String guestPhone;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String guestAccessToken;
}
