package com.Mini_OTA.rebuild.controller.Payment;
import com.stripe.Stripe;
import com.stripe.param.checkout.SessionCreateParams;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.Customer;
import com.stripe.model.PaymentLink;
import com.stripe.model.checkout.Session;
import com.stripe.param.CustomerCreateParams;
import com.stripe.param.CustomerRetrieveParams;
import com.stripe.param.PaymentLinkCreateParams;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;


@RestController
@RequestMapping("/api/v1/payment")
public class StripeController {
    StripeClient client = new StripeClient("sk_test_51UI1vPRl5sHlVvuQomHBedVgR0urZZA1Eg5UprSJUfW4z5DqPT6yM8zMAqdw5jjqRpvH1HBgFbjhDMkTu1ak8azq00GA95h3M4");
    @Value("${stripe.secret-key}")
    private String secretKey;
    @GetMapping("/create-checkout-session")
    public Map<String, String> create() throws StripeException {
        Stripe.apiKey = "sk_test_51UI1vPRl5sHlVvuQomHBedVgR0urZZA1Eg5UprSJUfW4z5DqPT6yM8zMAqdw5jjqRpvH1HBgFbjhDMkTu1ak8azq00GA95h3M4";
        SessionCreateParams params =
                SessionCreateParams.builder()
                        .addLineItem(
                                SessionCreateParams.LineItem.builder()
                                        .setPriceData(
                                                SessionCreateParams.LineItem.PriceData.builder()
                                                        .setCurrency("usd")
                                                        .setUnitAmount(3000L)
                                                        .setProductData(
                                                                SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                                                        .setName("Hotel Booking")
                                                                        .build()
                                                        )
                                                        .build()
                                        )
                                        .setQuantity(1L)
                                        .build()
                        )
                        .setMode(SessionCreateParams.Mode.PAYMENT)
                        .setUiMode(SessionCreateParams.UiMode.FORM)
                        .setReturnUrl("http://localhost:5173/payment/return")
                        .setIntegrationIdentifier("embedded_web_0001")
                        .build();

        Session session = Session.create(params);
        return Map.of(
                "client_secret", session.getClientSecret()
        );
    }
    @PostMapping("/webhook")
    public ResponseEntity<String> webhook(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String signature) {

        System.out.println("STRIPE WEBHOOK:");

        System.out.println(payload);

        return ResponseEntity.ok("received");
    }
    @GetMapping(value = "/test", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter test() {

        SseEmitter emitter = new SseEmitter(60_000L);

        new Thread(() -> {
            try {
                emitter.send("Hello 1");
                Thread.sleep(2000);
                emitter.send("Hello 2");
                Thread.sleep(2000);
                emitter.send("Hello 3");
                //emitter.complete();
            } catch (Exception e) {
                emitter.completeWithError(e);
            }

        }).start();

        return emitter;

    }
}
