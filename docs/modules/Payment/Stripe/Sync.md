TASK: Implement Stripe Payment Sync Endpoint

Project: Mini-OTA
Backend: Java Spring Boot
Payment Provider: Stripe
Capture Method: MANUAL

ENDPOINT:

POST /api/v1/payments/{bookingId}/sync

PURPOSE:

After the frontend confirms a Stripe payment, it should
immediately call this endpoint.

The backend must retrieve the latest PaymentIntent
from Stripe, verify it, and update the booking if needed.

The frontend should not need to wait for the webhook,
30-second cron, or 5-minute cron.

IMPORTANT:

Before coding, inspect the existing payment services,
controllers, repositories, and capture logic.

Reuse existing methods.

Do not duplicate capture logic.

Do not modify SePay or other payment providers.

Explain the implementation plan before coding.


==================================================
1. FRONTEND FLOW
==================================================

1. Customer creates a booking.

2. Backend creates or reuses Stripe PaymentIntent.

3. Frontend receives clientSecret.

4. Customer confirms payment using Stripe.js.

5. If Stripe confirmation succeeds or returns a
   state that requires backend reconciliation,
   frontend calls:

   POST /api/v1/payments/{bookingId}/sync

6. Backend checks Stripe and returns the latest
   booking payment status.

7. Frontend updates the UI using the backend response.

Do not trust payment status sent by the frontend.


==================================================
2. BACKEND FLOW
==================================================

POST /api/v1/payments/{bookingId}/sync

Step 1:
Authenticate the user.

Step 2:
Find booking by bookingId.

Step 3:
Verify that the authenticated user owns the booking
or has permission to access it.

Step 4:
Read booking.stripePaymentId.

Step 5:
Retrieve PaymentIntent directly from Stripe.

Step 6:
Verify:

- PaymentIntent ID
- metadata.bookingId
- Amount
- Currency

Step 7:
Check Stripe PaymentIntent status.

Step 8:
Execute the appropriate shared payment logic.

Step 9:
Return the current booking payment status.


==================================================
3. STRIPE STATUS HANDLING
==================================================

requires_payment_method:

- Payment has not succeeded.
- Do not capture.
- Do not mark Completed.
- Return the current booking status.

requires_confirmation:

- Payment still requires confirmation.
- Do not capture.
- Return current status.

requires_action:

- Customer must complete additional authentication.
- Do not capture.
- Return current status.

processing:

- Mark booking PROCESSING if eligible.
- Do not capture.
- Return PROCESSING.

requires_capture:

- Verify PaymentIntent.
- Call the existing shared capture logic.
- Claim capture using database locking.
- If another worker already claimed capture, do not
  start another independent capture.
- Call Stripe capture outside the database transaction.
- If Stripe confirms succeeded, call finalizePaid().
- Return Completed if finalization succeeds.
- Otherwise return the current unresolved status.

succeeded:

- Verify PaymentIntent.
- Call finalizePaid().
- Return Completed if finalization succeeds.

canceled:

- Cancel booking if eligible.
- Do not overwrite Completed.
- Return current booking status.


==================================================
4. DATABASE LOCKING
==================================================

Reuse CaptureTransactionService.

Use PESSIMISTIC_WRITE for state transitions.

Do not hold database locks during Stripe API calls.

The endpoint must be safe when running concurrently with:

- Stripe webhook.
- 30-second cron.
- 5-minute cron.
- Another /sync request.

Use the existing capture claim mechanism.

Use Stripe idempotency keys.

Never capture the same payment independently twice.


==================================================
5. RESPONSE
==================================================

Return a DTO containing:

- bookingId
- paymentStatus
- captureStatus
- stripeStatus

Example:

{
  "bookingId": 123,
  "paymentStatus": "Completed",
  "captureStatus": "SUCCEEDED",
  "stripeStatus": "succeeded"
}

Do not expose Stripe secret keys or client secrets.

If Stripe is still processing, return:

{
  "bookingId": 123,
  "paymentStatus": "PROCESSING",
  "captureStatus": "NOT_STARTED",
  "stripeStatus": "processing"
}

Use the actual enum names from the project.


==================================================
6. ERROR HANDLING
==================================================

Booking not found:
Return 404.

User does not own booking:
Return 403, or 404 if required by existing security policy.

Booking has no PaymentIntent:
Return an appropriate conflict response.

Stripe API unavailable:
Return a temporary error.
Do not cancel booking.

Payment verification mismatch:
Do not capture or finalize.
Log inconsistency.

Capture already in progress:
Do not capture again.
Return current status.

Booking already Completed:
Return Completed.
Do not capture again.

Booking already Cancelled:
Do not reactivate.
Preserve existing refund/inconsistency handling.


==================================================
7. TESTING
==================================================

Test:

1. requires_payment_method.
2. requires_confirmation.
3. requires_action.
4. processing.
5. requires_capture.
6. succeeded.
7. canceled.
8. Duplicate /sync requests.
9. Webhook and /sync run concurrently.
10. Cron and /sync run concurrently.
11. Stripe capture timeout.
12. Incorrect PaymentIntent ID.
13. Incorrect booking metadata.
14. Incorrect amount.
15. Incorrect currency.
16. Already Completed booking.
17. Already Cancelled booking.
18. Unauthorized booking access.
19. Stripe succeeds but database update fails.

Use existing test architecture.


==================================================
8. IMPLEMENTATION REQUIREMENTS
==================================================

Before coding:

1. Inspect existing Stripe payment code.
2. Identify reusable services.
3. Explain which files need modification.
4. Explain the request flow.
5. Wait for my approval.

After implementation:

1. Show controller endpoint.
2. Show service flow.
3. Show response DTO.
4. Explain database locking.
5. Explain how duplicate capture is prevented.
6. Run relevant tests.
7. Report test results.

FINAL GOAL:

Frontend confirms payment.
        |
        v
POST /api/v1/payments/{bookingId}/sync
        |
        v
Backend retrieves PaymentIntent
        |
        v
Verify payment
        |
        v
Capture if requires_capture
        |
        v
Finalize if succeeded
        |
        v
Return booking status to frontend

The frontend should not need to wait for cron jobs
to discover a payment that Stripe has already completed.