package com.Mini_OTA.rebuild.controller.Payment;

import com.Mini_OTA.rebuild.domain.response.Payment.ResPaymentSyncDTO;
import com.Mini_OTA.rebuild.service.PaymentSyncService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Path public ở SecurityConfig (khách vãng lai không có JWT) — quyền được
// kiểm tra trong PaymentSyncService: JWT chủ booking/ADMIN, hoặc header
// X-Booking-Token (token cấp lúc tạo booking khách vãng lai).
@RestController
@RequestMapping("/api/v1/payments")
public class PaymentSyncController {
    private final PaymentSyncService paymentSyncService;

    public PaymentSyncController(PaymentSyncService paymentSyncService) {
        this.paymentSyncService = paymentSyncService;
    }

    @PostMapping("/{bookingId}/sync")
    @ApiMessage("Sync Stripe payment status")
    public ResponseEntity<ResPaymentSyncDTO> sync(
            @PathVariable Long bookingId,
            @RequestHeader(value = "X-Booking-Token", required = false) String guestAccessToken) {
        return ResponseEntity.ok(paymentSyncService.sync(bookingId, guestAccessToken));
    }
}
