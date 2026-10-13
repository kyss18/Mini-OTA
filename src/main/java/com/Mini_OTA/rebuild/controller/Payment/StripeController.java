package com.Mini_OTA.rebuild.controller.Payment;
import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.request.Payment.ReqCreatePaymentIntentDTO;
import com.Mini_OTA.rebuild.domain.response.Payment.PaymentInitResult;
import com.Mini_OTA.rebuild.domain.response.Payment.StripeBalanceDTO;
import com.Mini_OTA.rebuild.interFace.PaymentGateWay;
import com.Mini_OTA.rebuild.interFace.implement.Payment.SePayPayment;
import com.Mini_OTA.rebuild.interFace.implement.Payment.StripePayment;
import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.Mini_OTA.rebuild.service.BookingService;
import com.Mini_OTA.rebuild.service.StripeService;
import com.stripe.Stripe;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.*;
import com.stripe.net.Webhook;
import com.stripe.param.*;
import com.stripe.param.checkout.SessionCreateParams;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


@RestController
@RequestMapping("/api/v1/payment")
public class StripeController {
    private final BookingService bookingService;
    private final StripePayment stripePayment;
    private final SePayPayment sePayPayment;
    private final StripeService stripeService;
    public StripeController(BookingService bookingService, StripePayment stripePayment, SePayPayment sePayPayment, StripeService stripeService) {
        this.bookingService = bookingService;
        this.stripePayment = stripePayment;
        this.sePayPayment = sePayPayment;
        this.stripeService = stripeService;
    }
    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();
    StripeClient client = new StripeClient("sk_test_51UI1vPRl5sHlVvuQomHBedVgR0urZZA1Eg5UprSJUfW4z5DqPT6yM8zMAqdw5jjqRpvH1HBgFbjhDMkTu1ak8azq00GA95h3M4");
    @Value("${stripe.secret-key}")
    private String secretKey;
    @Value("${stripe.webhook-secret}")
    private String webhookSecret;
    @PostConstruct
    public void init() {
        Stripe.apiKey = secretKey;
    }

    @PostMapping("/payment-methods/setup")
    public ResponseEntity<Map<String, String>> createSetupIntent()
            throws StripeException {
        String customerId = stripeService.getOrCreateCustomer();
        SetupIntent setupIntent = SetupIntent.create(
                Map.of("customer", customerId)
        );
        return ResponseEntity.ok(
                Map.of("clientSecret", setupIntent.getClientSecret())
        );
    }
    @DeleteMapping("/payment-methods/{paymentMethodId}")
    public ResponseEntity<?> removePaymentMethod(
            @PathVariable String paymentMethodId
    ) throws StripeException {
        stripeService.removePaymentMethod(paymentMethodId);
        return ResponseEntity.ok(
                Map.of("message", "Payment method removed successfully")
        );

    }
    @GetMapping("/balance")

    public ResponseEntity<StripeBalanceDTO> getBalance()
            throws StripeException {
        return ResponseEntity.ok(
                stripeService.getPlatformBalance()
        );

    }

    @GetMapping("/payment-methods")
    public ResponseEntity<List<Map<String, Object>>> getPaymentMethods() throws StripeException {
        return ResponseEntity.ok(stripeService.getPaymentMethods());
    }

    // provider="SEPAY" -> chuyển khoản ngân hàng (SePayPayment, không gọi
    // SDK nào, chỉ dựng URL QR). Mặc định (null/khác) -> Stripe như cũ, FE
    // Stripe hiện tại không gửi field "provider" nên không đổi hành vi cũ.
    @PostMapping("/create-payment-intent")
        public ResponseEntity<PaymentInitResult> createPaymentIntent(@RequestBody ReqCreatePaymentIntentDTO reqCreatePaymentIntentDTO) throws Exception {
        Booking booking = this.bookingService.fetch_id(reqCreatePaymentIntentDTO.getBookingId());
        this.bookingService.ensurePayable(booking);
        PaymentGateWay gateway = PaymentProvider.SEPAY.name().equalsIgnoreCase(reqCreatePaymentIntentDTO.getProvider())
                ? sePayPayment
                : stripePayment;
        return ResponseEntity.ok(gateway.createPayment(booking, reqCreatePaymentIntentDTO.getPaymentMethodId()));
    }
        @PostMapping("/stripe/webhook")
        public ResponseEntity<String> webhook(
                @RequestBody String payload,
                @RequestHeader("Stripe-Signature") String signature) {
            System.out.println("===== STRIPE WEBHOOK =====");
            System.out.println(payload);
            System.out.println("==========================");
            Event event;
            try {
                event = Webhook.constructEvent(
                        payload,
                        signature,
                        webhookSecret
                );
            } catch (SignatureVerificationException e) {
                // ❌ Signature giả / secret sai
                return ResponseEntity
                        .badRequest()
                        .body("Invalid Stripe signature");
            }
            // tới được đây = signature hợp lệ ✅
            System.out.println("Webhook verified!");
            System.out.println("Event type: " + event.getType());
            if ("payment_intent.succeeded".equals(event.getType())) {
                PaymentIntent paymentIntent =
                        (PaymentIntent) event
                                .getDataObjectDeserializer()
                                .getObject()
                                .orElse(null);
                if (paymentIntent != null) {
                    String bookingId =
                            paymentIntent.getMetadata().get("bookingId");
                    System.out.println("Booking ID = " + bookingId);
                    if (bookingId != null) {
                        try {
                            bookingService.markPaid(Long.parseLong(bookingId));
                        } catch (NumberFormatException e) {
                            return ResponseEntity.badRequest().body("Invalid bookingId metadata");
                        }
                    }
                }
            }
            return ResponseEntity.ok("OK");
        }

    @GetMapping(value = "/session")
    @PostMapping("/session")
    public String createSession() {
        String sessionId = UUID.randomUUID().toString();
        System.out.println("Created session: " + sessionId);
        return sessionId;
    }

}
