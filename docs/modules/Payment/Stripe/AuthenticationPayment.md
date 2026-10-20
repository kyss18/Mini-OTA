TASK: REMAKE STRIPE MANUAL-CAPTURE PAYMENT FLOW

Project: Mini-OTA
Backend: Java Spring Boot
Database: MySQL
Payment Provider: Stripe
Capture Method: MANUAL

IMPORTANT:
Before implementing, inspect my existing code, including controllers, services, repositories, entities, webhooks, and schedulers.

Reuse existing methods and architecture.
Do not duplicate payment logic.
Do not modify SePay or other payment providers.
Explain your implementation plan and wait for my approval before coding.


==================================================
1. PAYMENT STATUSES
==================================================

Stripe PaymentIntent statuses:

1. requires_payment_method
2. requires_confirmation
3. requires_action
4. processing
5. requires_capture
6. succeeded
7. canceled

Booking payment statuses:

1. Pending
2. PROCESSING
3. Completed
4. Cancelled

Use the exact enum names already defined in my project.

Existing Booking fields:

- captureStatus
- captureStartedAt
- stripePaymentId
- expirationTime

Preserve existing functionality.


==================================================
2. MAIN BUSINESS RULE
==================================================

A booking may expire while Stripe is processing payment.

Do not automatically cancel an expired booking if Stripe has already authorized payment.

Example:

10:00 - Booking created, status Pending
10:14 - Customer confirms payment
10:15 - Booking expires
10:15:30 - Cron checks Stripe

If Stripe = requires_capture:

1. Verify PaymentIntent.
2. Claim capture.
3. Capture money.
4. Confirm Stripe = succeeded.
5. Update Booking = Completed.

Important:

requires_capture does not mean payment is completed.

Only Stripe succeeded can finalize the booking.

Never automatically reactivate a Cancelled booking.

If Stripe succeeds after cancellation, preserve existing refund/inconsistency handling.


==================================================
3. CRON JOB 1: EVERY 30 SECONDS
==================================================

Method: cancelExpiredBookings()

PURPOSE:

Handle expired Pending bookings.

Query:

paymentStatus = Pending
AND expirationTime < NOW()

For each booking:

1. Find the Stripe PaymentIntent.
2. Retrieve its latest status.
3. Perform the correct action.

STATUS HANDLING:

requires_payment_method:
- Cancel Stripe PaymentIntent.
- Confirm cancellation.
- Cancel booking if eligible.

requires_confirmation:
- Cancel Stripe PaymentIntent.
- Confirm cancellation.
- Cancel booking if eligible.

requires_action:
- Cancel Stripe PaymentIntent.
- Confirm cancellation.
- Cancel booking if eligible.

processing:
- Lock booking.
- Change Pending to PROCESSING.
- Do not capture.
- Do not cancel.
- Wait for Stripe.

requires_capture:
- Verify PaymentIntent ID.
- Verify booking ID.
- Verify amount.
- Verify currency.
- Lock booking.
- Check captureStatus.
- Claim capture if eligible.
- Set captureStatus = IN_PROGRESS.
- Commit and release lock.
- Call Stripe capture().
- Confirm Stripe = succeeded.
- Finalize payment.
- Update Booking = Completed.
- Set captureStatus = SUCCEEDED.

succeeded:
- Verify PaymentIntent.
- Call finalizePaid().
- Update Booking = Completed.

canceled:
- Call cancelIfEligible().
- Update Booking = Cancelled if eligible.

IMPORTANT:

Do not mark Completed before Stripe confirms succeeded.

Do not hold database locks during Stripe API calls.

If Stripe API fails or times out, do not assume payment failed.

Preserve existing recovery logic for bookings without a saved PaymentIntent ID.


==================================================
4. CRON JOB 2: EVERY 5 MINUTES
==================================================

Method: reconcilePayments()

PURPOSE:

Recover unfinished payments when:

- Webhook fails.
- Webhook is delayed.
- Backend crashes.
- Stripe succeeds but MySQL is not updated.
- Capture is stuck in IN_PROGRESS.
- Booking remains PROCESSING.

QUERY:

stripePaymentId IS NOT NULL

AND

(
    paymentStatus IN (Pending, PROCESSING)

    OR

    (
        captureStatus = IN_PROGRESS
        AND captureStartedAt older than 5 minutes
    )
)

Do not filter by expirationTime.

STATUS HANDLING:

requires_payment_method:
- If booking is PROCESSING and capture has not started,
  revert booking to Pending.
- Let the expiration cron handle cancellation.

requires_confirmation:
- Wait.

requires_action:
- Wait.

processing:
- Wait.
- Retry during the next reconciliation.

requires_capture:
- Verify PaymentIntent.
- If captureStatus = NOT_STARTED, claim capture.
- If captureStatus = IN_PROGRESS for less than 5 minutes, skip.
- If captureStatus = IN_PROGRESS for more than 5 minutes,
  recover using the existing idempotency key.
- Capture payment if eligible.
- If Stripe = succeeded, finalize payment.
- Update Booking = Completed.

succeeded:
- Verify PaymentIntent.
- Call finalizePaid().
- Update Booking = Completed.

canceled:
- Mark capture failed if necessary.
- Cancel booking if eligible.

IMPORTANT:

Both cron jobs must use the same capture logic.

Do not implement separate capture methods for each cron.


==================================================
5. SHARED PAYMENT PROCESSING
==================================================

These components must share payment-processing logic:

1. Stripe webhook.
2. 30-second cron.
3. 5-minute cron.
4. Payment /sync endpoint.

Reuse existing services:

- CaptureTransactionService
- StripePaymentService
- StripeWebhookService
- BookingExpirationService

Inspect actual methods before making changes.

SHARED CAPTURE FLOW:

Retrieve PaymentIntent
        |
        v
Verify PaymentIntent
        |
        v
claimCapture()
        |
        v
Lock booking
        |
        v
captureStatus = IN_PROGRESS
        |
        v
Commit transaction
        |
        v
Release database lock
        |
        v
Stripe capture()
        |
        v
Stripe = succeeded
        |
        v
finalizePaid()
        |
        v
Lock booking
        |
        v
Booking = Completed
captureStatus = SUCCEEDED
        |
        v
Commit transaction

Only one worker should successfully claim capture.

Use the same Stripe idempotency key when retrying the same capture operation.


==================================================
6. DATABASE LOCKING
==================================================

Both cron jobs must use database locking.

Do not lock the entire cron job.

Lock only the booking row during database state transitions.

Operations requiring locks:

- claimCapture()
- reclaimStuckCapture()
- markProcessing()
- finalizePaid()
- cancelIfEligible()
- revertToPending()
- Update captureStatus
- Claim cancellation if necessary

Operations that should not hold database locks:

- Retrieve PaymentIntent from Stripe.
- Verify Stripe response.
- Call Stripe capture().
- Call Stripe cancel().

Use the existing PESSIMISTIC_WRITE locking mechanism.

Example:

@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT b FROM Booking b WHERE b.id = :id")
Optional<Booking> findByIdForUpdate(@Param("id") Long id);

Use @Transactional for short database state transitions.

Always recheck booking status after acquiring the lock.


==================================================
7. RACE CONDITION PROTECTION
==================================================

Handle these concurrent situations:

1. Webhook + 30-second cron.
2. Webhook + 5-minute cron.
3. 30-second cron + 5-minute cron.
4. /sync + webhook.
5. Two backend instances.
6. Customer confirmation + expiration cron.
7. Stripe cancellation + capture.

CAPTURE RACE:

Webhook and cron both see requires_capture.

Both call claimCapture().

Only one worker can successfully claim capture.

The other worker must skip.

CANCELLATION RACE:

Cron sees requires_action.

Customer confirms payment at the same time.

Stripe may change to requires_capture.

The cron must not blindly cancel or overwrite a successful payment.

IMPORTANT:

Database locks alone cannot make external Stripe API operations atomic.

Design a safe cancellation-versus-capture strategy.

Requirements:

- Prevent capture claims while cancellation is being processed.
- Prevent cancellation claims while capture is in progress.
- Recheck the latest booking state.
- Confirm Stripe's final status.
- Recover uncertain results.
- Never assume requires_capture cannot be cancelled.
- Never overwrite Completed with Cancelled.

If existing database fields cannot safely coordinate cancellation and capture,
explain the limitation and propose the smallest necessary change.


==================================================
8. PAYMENT VERIFICATION
==================================================

Before capturing or finalizing payment, verify:

1. PaymentIntent ID matches booking.stripePaymentId.
2. Stripe metadata.bookingId matches booking.id.
3. Stripe amount matches expected booking total.
4. Stripe currency matches expected currency.
5. Stripe status is correct for the operation.

Capture requires:

Stripe = requires_capture

Finalization requires:

Stripe = succeeded

Expected amount must include:

- Number of nights.
- Room price.
- Applicable discounts.
- Existing pricing rules.

Use the same amount calculation as payment creation.

If verification fails:

- Do not capture.
- Do not mark Completed.
- Log INCONSISTENCY.
- Preserve information for investigation.


==================================================
9. STRIPE WEBHOOK
==================================================

Keep webhook as the primary payment handler.

Handle:

payment_intent.amount_capturable_updated
payment_intent.succeeded
payment_intent.payment_failed
payment_intent.canceled

Verify webhook signature.

For amount_capturable_updated:

1. Retrieve PaymentIntent.
2. Verify booking.
3. Claim capture.
4. Capture money.
5. Confirm succeeded.
6. Finalize booking.

For payment_intent.succeeded:

1. Verify PaymentIntent.
2. Call finalizePaid().
3. Update Booking = Completed.

Webhook events may arrive late, out of order, or multiple times.

All webhook handlers must be idempotent.

Use shared payment-processing logic.


==================================================
10. PAYMENT SYNC ENDPOINT
==================================================

Preserve the existing /sync endpoint if implemented.

PURPOSE:

Allow frontend to request reconciliation when webhook is delayed.

FLOW:

Customer confirms payment
        |
        v
Webhook delayed
        |
        v
Frontend calls /sync
        |
        v
Backend retrieves PaymentIntent
        |
        v
Verify payment
        |
        v
Capture if required
        |
        v
Finalize if succeeded
        |
        v
Return updated booking status

Requirements:

- Frontend must not directly change payment status.
- Backend retrieves actual status from Stripe.
- Use shared capture logic.
- Prevent duplicate capture.
- Authenticate and authorize the request.


==================================================
11. DATABASE STATUS TRANSITIONS
==================================================

Allowed:

Pending -> PROCESSING
Pending -> Completed
Pending -> Cancelled

PROCESSING -> Completed
PROCESSING -> Pending
PROCESSING -> Cancelled (only when safe)

Rules:

- Completed must not become Pending.
- Completed must not become Cancelled through normal payment processing.
- Cancelled must not automatically become Completed.
- Check captureStatus before transitions.
- Do not overwrite newer database states.
- Preserve existing refund/inconsistency handling.


==================================================
12. FAILURE RECOVERY
==================================================

CASE 1: No PaymentIntent ID

Booking = Pending
stripePaymentId = NULL
Booking expired

Check existing PaymentIntent recovery logic.

Stripe metadata search may be delayed.

Do not cancel a booking while payment creation may still be in progress.


CASE 2: Stripe API timeout

Do not assume payment failed.

Log the error and retry.


CASE 3: Backend crashes after Stripe capture

Stripe = succeeded
MySQL = Pending or PROCESSING

The 5-minute cron must retrieve Stripe status
and finalize the booking.


CASE 4: Cancelled booking but Stripe succeeded

Do not automatically reactivate booking.

Record inconsistency.

Use existing refund workflow.

Ensure this situation can be detected even when
the normal reconciliation query excludes Cancelled bookings.


CASE 5: Booking stuck in PROCESSING

Continue checking Stripe.

Add monitoring for unusually long processing times.

Do not blindly cancel a payment that Stripe is still processing.


==================================================
13. TESTING
==================================================

Create or update unit and integration tests.

30-SECOND CRON:

1. Expired Pending + requires_payment_method.
2. Expired Pending + requires_confirmation.
3. Expired Pending + requires_action.
4. Expired Pending + processing.
5. Expired Pending + requires_capture.
6. Expired Pending + succeeded.
7. Expired Pending + canceled.
8. Expired Pending + no PaymentIntent ID.
9. Stripe API timeout.
10. Payment authorized just before expiration.

5-MINUTE CRON:

11. Pending + requires_capture.
12. PROCESSING + requires_capture.
13. PROCESSING + succeeded.
14. PROCESSING + processing.
15. PROCESSING + requires_payment_method.
16. Capture IN_PROGRESS less than 5 minutes.
17. Capture IN_PROGRESS longer than 5 minutes.
18. Stripe succeeded but MySQL not updated.
19. Stripe canceled during recovery.

CONCURRENCY:

20. Webhook and 30-second cron run together.
21. Webhook and 5-minute cron run together.
22. Both cron jobs run together.
23. Two workers attempt capture.
24. /sync and webhook run together.
25. Cancellation races with authorization.
26. Cancellation races with capture.
27. Duplicate webhook events.

VERIFICATION:

28. Incorrect PaymentIntent ID.
29. Incorrect metadata.bookingId.
30. Incorrect amount.
31. Incorrect currency.
32. Completed booking receives succeeded again.
33. Cancelled booking receives succeeded.

CRASH RECOVERY:

34. Backend crashes after claimCapture().
35. Backend crashes after Stripe capture succeeds.
36. Stripe capture request times out.
37. Retry uses the same idempotency key.

Use mocked Stripe responses for unit tests.

Use real MySQL transactions for concurrency integration tests.

Do not treat H2 tests as proof of MySQL row-lock correctness.


==================================================
14. FINAL ARCHITECTURE
==================================================

                    Stripe
                      |
                      v
                    Webhook
                    Primary
                      |
          +-----------+-----------+
          |           |           |
          v           v           v
       Webhook     30s Cron    5min Cron
                   Expiration   Recovery
          |           |           |
          +-----------+-----------+
                      |
                      v
             Shared Payment Service
                      |
                      v
             Verify PaymentIntent
                      |
                      v
             CaptureTransactionService
                      |
                      v
                Claim Capture
                      |
                      v
                Stripe Capture
                      |
                      v
                finalizePaid()
                      |
                      v
              Booking = Completed

The /sync endpoint must also use this shared logic.


==================================================
15. IMPLEMENTATION INSTRUCTIONS
==================================================

BEFORE CODING:

1. Inspect current payment architecture.
2. Identify reusable methods.
3. Identify files requiring modification.
4. Analyze race conditions.
5. Check database enum values.
6. Check existing Stripe idempotency keys.
7. Review cancellation-versus-capture safety.
8. Propose the smallest safe implementation.
9. Explain the plan in simple English.
10. Wait for my approval.

AFTER IMPLEMENTATION:

1. Explain changes file by file.
2. Show the 30-second cron decision table.
3. Show the 5-minute cron decision table.
4. Explain database state transitions.
5. Explain locking behavior.
6. Explain duplicate capture prevention.
7. Run unit tests.
8. Run integration tests.
9. Report test results.
10. Identify remaining risks.

FINAL REQUIREMENTS:

- Do not modify SePay.
- Do not modify unrelated features.
- Do not duplicate capture logic.
- Do not hold database locks during Stripe API calls.
- Do not add database columns unless necessary.
- Preserve existing idempotency handling.
- Preserve existing refund handling.
- Prioritize correctness over complexity.

FINAL GOAL:

1. Webhook handles normal payments.
2. 30-second cron handles expired bookings.
3. 5-minute cron recovers unfinished payments.
4. All three share the same payment logic.
5. Database locks protect state transitions.
6. Stripe idempotency prevents duplicate capture operations.
7. Expired bookings with authorized payments can complete.
8. Unpaid bookings are cancelled safely.
9. Successful payments are not silently lost.
10. Backend crashes and missed webhooks can be recovered.