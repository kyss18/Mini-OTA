# Stripe Webhook Implementation - Manual Capture

## Objective

Implement a Stripe webhook for the existing Mini-OTA Spring Boot project.

The project uses Stripe PaymentIntent with:

```java
capture_method = manual
```

The webhook must handle payment authorization, capture money, and update booking/payment statuses safely.

Use pessimistic database locking to prevent race conditions between:
- Multiple Stripe webhook requests.
- Stripe webhook and CronJobCancelBooking.
- Concurrent payment operations.

IMPORTANT:
- Follow the existing project architecture.
- Reuse existing services, repositories, entities, and enums where possible.
- Do not create duplicate business logic.
- Do not modify the existing cron schedule.
- Do not implement automatic refunds.
- Do not hold a database lock while calling Stripe APIs.

---

## 1. Webhook Event

Handle the following Stripe event:

```text
payment_intent.amount_capturable_updated
```

This event indicates that the PaymentIntent's capturable amount has changed.

For this manual-capture flow, process the event when the PaymentIntent status is:

```text
requires_capture
```

Also handle:

```text
payment_intent.succeeded
payment_intent.payment_failed
payment_intent.canceled
```

The `payment_intent.succeeded` event must be able to finalize a captured payment even if the original capture request failed to update the database.

---

## 2. Webhook Controller

Endpoint:

```http
POST /api/v1/payment/stripe/webhook
```

Responsibilities:

1. Receive the raw request body.
2. Read the `Stripe-Signature` header.
3. Verify the webhook signature using the Stripe webhook secret.
4. Reject invalid signatures.
5. Identify the Stripe event type.
6. Extract the PaymentIntent ID.
7. Delegate processing to the appropriate service.

Never trust an unverified webhook payload.

Do not put payment business logic directly inside the controller.

---

## 3. Main Webhook Flow

```text
Stripe sends webhook
(payment_intent.amount_capturable_updated)
              |
              v
Verify Stripe signature
              |
              v
Extract PaymentIntent ID
              |
              v
Retrieve and verify PaymentIntent
              |
              v
BEGIN TRANSACTION
              |
              v
Find Booking and LOCK
(PESSIMISTIC_WRITE)
              |
              v
Validate Booking and PaymentIntent
              |
              v
Check CaptureStatus
              |
              v
Set CaptureStatus = IN_PROGRESS
              |
              v
COMMIT
Release database LOCK
              |
              v
Call Stripe capture()
(No database lock)
              |
              v
Stripe returns succeeded
              |
              v
BEGIN TRANSACTION
              |
              v
Find Booking and LOCK again
(PESSIMISTIC_WRITE)
              |
              v
Verify captured payment
              |
              v
Update:
PaymentStatus = PAID
BookingStatus = COMPLETED
CaptureStatus = SUCCEEDED
              |
              v
COMMIT
Release database LOCK
              |
              v
Return HTTP 200
```

---

## 4. Transaction 1 - Lock and Validate Booking

Create a separate transactional service method.

Use:

```java
@Transactional
```

Retrieve the booking using:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
```

Example repository method:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT b FROM Booking b WHERE b.id = :id")
Optional<Booking> findByIdForUpdate(@Param("id") Long id);
```

The database row must be locked when the booking is retrieved.

Do not retrieve the booking normally and lock it later.

### Validation

After locking the booking, verify:

1. Booking exists.
2. Booking status is `PENDING` or `PROCESSING`.
3. Booking Stripe PaymentIntent ID matches the webhook PaymentIntent ID.
4. Stripe PaymentIntent status is `requires_capture`.
5. PaymentIntent amount matches the expected booking amount.
6. PaymentIntent currency matches the booking currency.
7. The payment belongs to the correct booking.
8. Booking is still valid and can be honored.
9. Payment has not already been captured.
10. No other process has already claimed capture.

Do not capture money if any validation fails.

### Capture State

Introduce a persistent capture state if the project does not already have an equivalent mechanism.

Example:

```java
public enum CaptureStatus {
    NOT_STARTED,
    IN_PROGRESS,
    SUCCEEDED,
    FAILED
}
```

Before capture:

```text
NOT_STARTED -> IN_PROGRESS
```

If the capture state is already `IN_PROGRESS`, do not start another capture request.

If capture is already `SUCCEEDED`, do not capture again.

Do not use `BookingStatus.PROCESSING` alone to determine whether a capture operation is already running.

### Release Lock

After validation:

1. Persist `CaptureStatus.IN_PROGRESS`.
2. Commit the transaction.
3. Release the database lock.

Do not call Stripe inside this transaction.

---

## 5. Capture Payment

After Transaction 1 commits successfully, call Stripe:

```java
PaymentIntent intent = PaymentIntent.retrieve(paymentIntentId);

PaymentIntent capturedIntent = intent.capture();
```

Expected successful result:

```text
PaymentIntent status = succeeded
```

Use a stable Stripe idempotency key for the capture operation.

Example:

```text
capture:booking:{bookingId}:intent:{paymentIntentId}
```

Use the same idempotency key when retrying the same capture operation.

Do not generate a new random idempotency key for every retry.

Do not hold any database transaction or pessimistic lock during this Stripe API call.

---

## 6. Transaction 2 - Finalize Booking

After Stripe confirms successful capture:

1. Start a new database transaction.
2. Find the booking using `PESSIMISTIC_WRITE`.
3. Verify that the PaymentIntent ID still matches.
4. Verify that the payment was captured successfully.
5. Verify the booking transition is allowed.
6. Update the payment and booking statuses.

Expected updates:

```text
PaymentStatus = PAID
BookingStatus = COMPLETED
CaptureStatus = SUCCEEDED
```

Commit the transaction and release the lock.

If the booking is already completed and the payment is already paid, treat the operation as successful without repeating side effects.

Do not blindly overwrite a booking that has entered an incompatible state.

If money was captured but the booking cannot be completed, record the inconsistency for recovery or manual resolution.

---

## 7. Handle Duplicate Webhooks

Stripe may deliver the same webhook event multiple times.

Example:

```text
Webhook A                    Webhook B
    |                            |
    v                            v
Lock Booking                Wait for Lock
    |
    v
CaptureStatus = NOT_STARTED
    |
    v
Set IN_PROGRESS
    |
    v
COMMIT
Release Lock
                                 |
                                 v
                            Lock Booking
                                 |
                                 v
                            IN_PROGRESS
                                 |
                                 v
                            Skip Capture
    |
    v
Stripe.capture()
    |
    v
Lock Booking again
    |
    v
Set PAID / COMPLETED
    |
    v
COMMIT
```

Requirements:

- Duplicate webhooks must not start duplicate capture operations.
- Capture must be idempotent.
- Repeated success events must not create duplicate side effects.
- Use database state and Stripe idempotency together.

---

## 8. Handle payment_intent.succeeded

This event indicates the PaymentIntent has succeeded.

Flow:

1. Verify webhook signature.
2. Extract PaymentIntent ID.
3. Find the associated booking.
4. Verify payment ownership, amount, and currency.
5. Start a database transaction.
6. Lock the booking using `PESSIMISTIC_WRITE`.
7. Check the current booking/payment status.
8. If the payment is already recorded as paid, do nothing.
9. Otherwise, finalize the successful payment if the booking transition is valid.

Expected result:

```text
PaymentStatus = PAID
BookingStatus = COMPLETED
CaptureStatus = SUCCEEDED
```

If the booking has already been cancelled, do not blindly change it to COMPLETED.

Record the inconsistency for recovery or manual resolution.

This event must also support recovery when Stripe capture succeeded but the backend crashed before updating MySQL.

---

## 9. Handle payment_intent.payment_failed

When Stripe reports payment failure:

1. Verify the webhook signature.
2. Find the associated booking.
3. Lock the booking before updating its state.
4. Check the current payment status.
5. Do not overwrite an already successful payment.
6. Allow payment retry if the booking has not expired and the payment flow permits retry.
7. If the booking has expired, coordinate with the existing cancellation logic.

Do not automatically cancel every booking that receives a payment_failed event.

---

## 10. Handle payment_intent.canceled

When Stripe reports that the PaymentIntent was cancelled:

1. Verify the webhook signature.
2. Find the associated booking.
3. Start a database transaction.
4. Lock the booking.
5. Verify the PaymentIntent ID.
6. Check the current booking/payment status.
7. If the booking is still eligible for cancellation, update its status.

Expected result:

```text
BookingStatus = CANCELLED
PaymentStatus = CANCELLED
```

Do not overwrite an already completed booking without checking for a payment-state inconsistency.

---

## 11. Stripe API Failure Handling

Stripe API calls may fail because of:

- Network timeout.
- Connection failure.
- Stripe API error.
- PaymentIntent status changing.
- Backend crash.

Example:

```text
Backend calls Stripe.capture()
            |
            v
Stripe captures money successfully
            |
            v
Network timeout
            |
            v
Backend does not receive response
```

IMPORTANT:

A timeout does not mean capture failed.

Do not immediately mark the booking as FAILED or CANCELLED.

Do not blindly reset `CaptureStatus.IN_PROGRESS`.

Instead:

1. Record the error.
2. Keep enough information to recover the operation.
3. Retrieve the latest PaymentIntent status from Stripe.
4. If Stripe reports `succeeded`, finalize the booking.
5. If Stripe reports `requires_capture`, determine whether retrying capture is safe.
6. Retry with the same idempotency key when appropriate.
7. If Stripe reports `canceled`, apply the appropriate cancellation transition.

Implement recovery for capture operations stuck in `IN_PROGRESS`.

---

## 12. Cron Job and Webhook Concurrency

The existing `CronJobCancelBooking` and Stripe webhook may run simultaneously.

Both must follow compatible database status-transition rules.

Example:

```text
Webhook                      Cron
   |                           |
   v                           v
Lock Booking              Wait for Lock
   |
   v
Validate Booking
   |
   v
CaptureStatus = IN_PROGRESS
   |
   v
COMMIT
                               |
                               v
                          Lock Booking
                               |
                               v
                          Check CaptureStatus
                               |
                               v
                          IN_PROGRESS
                               |
                               v
                          Do not cancel
```

Requirements:

1. Both cron and webhook must respect `CaptureStatus`.
2. Cron must not cancel a PaymentIntent with an active capture claim.
3. Webhook must not capture a booking that has already been cancelled.
4. Both must recheck the booking state while holding the database lock.
5. Do not hold database locks while communicating with Stripe.
6. Do not overwrite newer booking states.
7. Reconcile uncertain Stripe outcomes before making final cancellation decisions.

If necessary, update the existing cron job to respect the new capture state.

Do not create a second cancellation cron job.

---

## 13. Spring Boot Architecture

Use the existing project architecture where possible.

Recommended responsibilities:

### StripeWebhookController

Responsibilities:

- Receive Stripe webhook requests.
- Verify Stripe signatures.
- Identify event types.
- Delegate processing to services.
- Return appropriate HTTP responses.

### StripeWebhookService

Responsibilities:

- Handle Stripe event types.
- Coordinate payment capture.
- Handle duplicate events.
- Handle Stripe API failures.

### CaptureTransactionService

Responsibilities:

- Lock booking rows.
- Validate booking states.
- Claim capture operations.
- Finalize successful payments.
- Apply safe database status transitions.

### StripePaymentService

Responsibilities:

- Retrieve PaymentIntents.
- Capture authorized payments.
- Handle Stripe API operations.
- Apply Stripe idempotency keys.

### BookingRepository

Responsibilities:

- Retrieve bookings.
- Support pessimistic locking.
- Perform database operations.

---

## 14. Important Spring Transaction Rules

Use `@Transactional` for database operations requiring atomicity.

Use `PESSIMISTIC_WRITE` when retrieving bookings that need exclusive updates.

Example:

```java
@Transactional
public boolean claimCapture(Long bookingId, String paymentIntentId) {

    Booking booking = bookingRepository
        .findByIdForUpdate(bookingId)
        .orElseThrow();

    // Validate booking.
    // Check payment information.
    // Check capture status.
    // Set capture status to IN_PROGRESS.

    return true;
}
```

The lock is released when the transaction commits or rolls back.

Do not call Stripe APIs inside this method.

IMPORTANT:

Spring's `@Transactional` is normally applied through a Spring proxy.

Calling a transactional method directly from another method in the same class may bypass transaction management.

Use a separate Spring-managed transactional service where appropriate.

---

## 15. Testing Requirements

Implement unit tests using JUnit 5 and Mockito.

Test at least