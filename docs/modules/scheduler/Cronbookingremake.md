# CronJobCancelBooking

## Objective

Refactor the existing `CronJobCancelBooking.md` to handle expired bookings based on their Stripe PaymentIntent status.

This task focuses ONLY on the cron job. Do not modify or implement Stripe webhooks.

## 1. Update PaymentStatus Enum

Before modifying the cron job, add the following status to the existing `PaymentStatus` enum:

```java
PROCESSING
```

Do not remove or rename existing statuses.

If the booking status uses a separate enum, make sure it also supports the required processing state.

## 2. Keep Existing Cron Configuration

Keep the existing cron schedule and booking expiration logic.

The cron job should continue querying expired bookings that are eligible for cancellation.

After retrieving the expired bookings, add the following Stripe PaymentIntent verification logic.

## 3. Check Stripe PaymentIntent ID

For each expired booking:

### Case 1: PaymentIntent ID Is Null

If the booking does not have a Stripe PaymentIntent ID:

- Update booking status to `CANCELLED`.
- Save the booking.
- Continue processing the next booking.

### Case 2: PaymentIntent ID Is Not Null

If the booking has a Stripe PaymentIntent ID:

1. Retrieve the PaymentIntent from Stripe using its ID.
2. Check the current PaymentIntent status.
3. Execute the appropriate action based on that status.

## 4. Handle Stripe PaymentIntent Status

### Case A: requires_payment_method

If the PaymentIntent status is `requires_payment_method`:

1. Call Stripe API to cancel the PaymentIntent.
2. If cancellation succeeds, update booking status to `CANCELLED`.
3. Save the booking.

### Case B: requires_action (3D Secure)

If the PaymentIntent status is `requires_action`:

1. Call Stripe API to cancel the PaymentIntent.
2. If cancellation succeeds, update booking status to `CANCELLED`.
3. Save the booking.

### Case C: requires_confirmation

If the PaymentIntent status is `requires_confirmation`:

1. Call Stripe API to cancel the PaymentIntent.
2. If cancellation succeeds, update booking status to `CANCELLED`.
3. Save the booking.

### Case D: processing

If the PaymentIntent status is `processing`:

1. Do NOT cancel the PaymentIntent.
2. Update the booking status to `PROCESSING`.
3. Save the booking.

The payment has not necessarily succeeded yet.

### Case E: requires_capture

If the PaymentIntent status is `requires_capture`:

1. Do NOT cancel the PaymentIntent.
2. Update the booking status to `PROCESSING`.
3. Save the booking.

The payment has been authorized but has not been captured.

Do not automatically capture the payment in this cron job.

### Case F: succeeded

If the PaymentIntent status is `succeeded`:

1. Verify that the PaymentIntent belongs to the booking.
2. Verify the payment amount and currency.
3. Update the booking status to `COMPLETED`.
4. Save the booking.

### Case G: canceled

If the PaymentIntent status is `canceled`:

1. Update the booking status to `CANCELLED`.
2. Save the booking.

## 5. Stripe API Error Handling

If Stripe API returns an error:

- Log the error with the booking ID and PaymentIntent ID.
- Do not automatically cancel the booking.
- Continue processing other expired bookings.

If cancellation fails because the PaymentIntent status changed:

1. Retrieve the latest PaymentIntent status.
2. Reevaluate the booking using the current status.
3. Never mark a booking as `CANCELLED` if its payment has succeeded.

## 6. Prevent Race Conditions

The cron job must not overwrite a booking that has already been updated by another process.

Before saving a booking status change:

1. Recheck the booking's current database status.
2. Only update bookings that are still eligible for the transition.
3. Use appropriate database concurrency protection, such as optimistic locking or conditional updates.

Do not hold a database transaction or pessimistic lock while calling Stripe APIs.

## 7. Cron Job Flow

```text
Cron starts
    |
    v
Query expired bookings
    |
    v
For each expired booking
    |
    v
Check Stripe PaymentIntent ID
    |
    +---- NULL
    |       |
    |       v
    |   Booking = CANCELLED
    |
    +---- NOT NULL
            |
            v
    Retrieve PaymentIntent from Stripe
            |
            v
    Check PaymentIntent status
            |
            +---- requires_payment_method
            |          |
            |          v
            |     Cancel PaymentIntent
            |          |
            |          v
            |     Booking = CANCELLED
            |
            +---- requires_action
            |          |
            |          v
            |     Cancel PaymentIntent
            |          |
            |          v
            |     Booking = CANCELLED
            |
            +---- requires_confirmation
            |          |
            |          v
            |     Cancel PaymentIntent
            |          |
            |          v
            |     Booking = CANCELLED
            |
            +---- processing
            |          |
            |          v
            |     Booking = PROCESSING
            |
            +---- requires_capture
            |          |
            |          v
            |     Booking = PROCESSING
            |
            +---- succeeded
            |          |
            |          v
            |     Verify payment details
            |          |
            |          v
            |     Booking = COMPLETED
            |
            +---- canceled
                       |
                       v
                  Booking = CANCELLED
```

## 8. Important Requirements

- Reuse the existing cron job instead of creating a duplicate.
- Keep the existing booking expiration logic.
- Do not change the cron schedule.
- Do not implement or modify Stripe webhooks.
- Do not automatically refund successful payments.
- Do not automatically capture authorized payments.
- Do not cancel PaymentIntents that are processing or succeeded.
- Do not mark a booking as cancelled before Stripe confirms cancellation.
- Do not let one failed Stripe API request stop the entire cron job.
- Prevent concurrent processes from overwriting newer booking states.
- Handle unknown Stripe statuses safely without changing the booking.
- Add useful logging for payment status checks and booking updates.

## 9. Important Edge Cases

### PaymentIntent Created but ID Not Saved

A null PaymentIntent ID does not always guarantee that no payment exists.

If Stripe created a PaymentIntent but the backend failed before saving its ID, the booking could still have an active payment.

Preserve or introduce a reliable way to recover PaymentIntents created for bookings.

### Processing Bookings

When a booking changes from `PENDING` to `PROCESSING`, it may no longer be returned by the existing expired-booking query.

Do not cancel these bookings simply because their expiration time has passed.

The system will eventually need a reconciliation mechanism for payments that remain processing or whose webhooks are missed.

### Concurrent Cron Execution

If multiple cron executions process the same booking:

- Prevent duplicate status transitions.
- Make cancellation and database updates safe to retry.
- Do not overwrite a successful payment with a cancelled booking.

## 10. Expected Result

After implementation:

1. Expired bookings without a PaymentIntent are cancelled.
2. Expired bookings with unpaid, cancelable PaymentIntents are cancelled only after Stripe confirms cancellation.
3. Bookings with processing payments move to `PROCESSING`.
4. Bookings with authorized but uncaptured payments move to `PROCESSING`.
5. Bookings with successfully completed payments move to `COMPLETED`.
6. Already-cancelled PaymentIntents result in cancelled bookings.
7. Stripe API failures do not incorrectly cancel bookings.
8. The cron job remains safe against concurrent database updates.

## Scope

ONLY modify:

- The existing `PaymentStatus` enum.
- The existing `CronJobCancelBooking` implementation.
- Related repository/service methods if necessary for safe status updates.

Do not implement webhook logic in this task.