package com.Mini_OTA.rebuild;

import org.junit.jupiter.api.Tag;
import com.Mini_OTA.rebuild.service.StripePaymentService;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

// Boots the whole app (MySQL, Redis, env secrets) — skipped in CI (-PunitOnly).
@Tag("mysql")
@SpringBootTest
public class PaymentRecoveryTest {
    @Autowired

    private StripePaymentService stripePaymentService;

    @Test
    void checkStripePayment() throws StripeException {

        PaymentIntent intent = stripePaymentService.retrieve(
                "pi_3USOzdRl5sHlVvuQ0lWtMWBP"
        );

        System.out.println("========== STRIPE PAYMENT ==========");

// Basic information
        System.out.println("ID: " + intent.getId());
        System.out.println("Status: " + intent.getStatus());
        System.out.println("Amount: " + intent.getAmount());
        System.out.println("Currency: " + intent.getCurrency());

// Booking information
        System.out.println("Booking ID: " +
                intent.getMetadata().get("bookingId"));

// Payment configuration
        System.out.println("Capture method: " +
                intent.getCaptureMethod());

        System.out.println("Customer ID: " +
                intent.getCustomer());

        System.out.println("Payment Method ID: " +
                intent.getPaymentMethod());

        System.out.println("Setup Future Usage: " +
                intent.getSetupFutureUsage());

// Other information
        System.out.println("Automatic Payment Methods: " +
                intent.getAutomaticPaymentMethods());

        System.out.println("Amount Capturable: " +
                intent.getAmountCapturable());

        System.out.println("Amount Received: " +
                intent.getAmountReceived());

        System.out.println("Created: " +
                intent.getCreated());

        System.out.println("====================================");

    }
}
