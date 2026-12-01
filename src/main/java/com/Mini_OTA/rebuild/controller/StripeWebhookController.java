package com.Mini_OTA.rebuild.controller.Payment;

import com.Mini_OTA.rebuild.service.StripeWebhookService;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.PaymentIntent;
import com.stripe.model.StripeObject;
import com.stripe.net.Webhook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Webhook Stripe (manual capture) — xem docs/modules/Payment/Stripe/Webhook.md.
// Chỉ verify chữ ký + điều phối, logic nằm ở StripeWebhookService. Trả String
// để FormatResponse không bọc lại body. Path public nhờ "/api/v1/payment/**"
// trong SecurityConfig.
@RestController
@RequestMapping("/api/v1/payment/stripe")
public class StripeWebhookController {
    private static final Logger log = LoggerFactory.getLogger(StripeWebhookController.class);

    private final StripeWebhookService stripeWebhookService;
    @Value("${stripe.webhook-secret}")
    private String webhookSecret;

    public StripeWebhookController(StripeWebhookService stripeWebhookService) {
        this.stripeWebhookService = stripeWebhookService;
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> webhook(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String signature) {
        Event event;
        try {
            event = Webhook.constructEvent(payload, signature, webhookSecret);
        } catch (SignatureVerificationException e) {
            return ResponseEntity.badRequest().body("Invalid Stripe signature");
        }
        String paymentIntentId = extractPaymentIntentId(event);
        if (paymentIntentId == null) {
            return ResponseEntity.ok("Ignored");
        }
        log.info("Stripe event {} {} intent {}", event.getId(), event.getType(), paymentIntentId);
        try {
            switch (event.getType()) {
                case "payment_intent.amount_capturable_updated" -> stripeWebhookService.onCapturable(paymentIntentId);
                case "payment_intent.succeeded" -> stripeWebhookService.onSucceeded(paymentIntentId);
                case "payment_intent.payment_failed" -> stripeWebhookService.onFailed(paymentIntentId);
                case "payment_intent.canceled" -> stripeWebhookService.onCanceled(paymentIntentId);
                default -> {
                    return ResponseEntity.ok("Ignored");
                }
            }
        } catch (StripeException e) {
            // Không retrieve được intent -> 500 để Stripe gửi lại event sau.
            log.error("Stripe event {} intent {} failed: {}", event.getId(), paymentIntentId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Retry later");
        }
        return ResponseEntity.ok("OK");
    }

    // getObject() rỗng khi API version của event khác version của SDK ->
    // deserializeUnsafe() (chỉ cần id, service tự retrieve lại intent).
    private String extractPaymentIntentId(Event event) {
        if (!event.getType().startsWith("payment_intent.")) {
            return null;
        }
        StripeObject object = event.getDataObjectDeserializer().getObject().orElse(null);
        if (object == null) {
            try {
                object = event.getDataObjectDeserializer().deserializeUnsafe();
            } catch (Exception e) {
                log.error("Cannot deserialize Stripe event {}: {}", event.getId(), e.getMessage());
                return null;
            }
        }
        return object instanceof PaymentIntent paymentIntent ? paymentIntent.getId() : null;
    }
}
