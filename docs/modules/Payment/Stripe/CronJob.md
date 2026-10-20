# Stripe Cron Jobs - Summary

Summary of the scheduled jobs that keep Stripe payments and bookings consistent.

Related docs:
- [Webhook.md](Webhook.md) — webhook flow (manual capture), section 11 = reconcile.
- [AuthenticationPayment.md](AuthenticationPayment.md)
- [../../scheduler/Cronbookingremake.md](../../scheduler/Cronbookingremake.md) — original spec of the expiration cron.

---

## 1. Files

| File | Role |
|---|---|
| `scheduler/BookingScheduler.java` | Entry point — 2 `@Scheduled` jobs, loops over bookings |
| `service/BookingExpirationService.java` | Per-booking logic: ask Stripe, decide what to do |
| `service/CaptureTransactionService.java` | All DB state transitions (short `@Transactional`, `PESSIMISTIC_WRITE` lock) |
| `service/StripePaymentService.java` | Stripe calls: `retrieve`, `cancel`, `findByBookingId`, `verify` |
| `service/StripeWebhookService.java` | `onCapturable`, `captureClaimed` — reused by reconcile |
| `repository/BookingRepository.java` | `findByPaymentStatusAndExpirationTimeBefore`, `findForPaymentReconcile`, `findByIdForUpdate` |

Scheduling is enabled by `@EnableScheduling` in `RebuildApplication.java`.

---

## 2. Jobs

| Job | Schedule | Picks up |
|---|---|---|
| `cancelExpiredBookings` | `fixedDelay = 30s` | `paymentStatus = Pending` AND `expirationTime < now` |
| `reconcilePayments` | `fixedDelay = 5 min` | `stripePaymentId != null` AND (`PROCESSING` OR `Pending` OR capture `IN_PROGRESS` started > 5 min ago) |

Common rules for both jobs:
- `fixedDelay` → a run never overlaps with the previous run of the same job.
- Each booking is wrapped in `try/catch` — one failing booking does not stop the batch; the next run retries it.
- `StripeException` → log only, booking unchanged, retried next run.
- **No DB lock / transaction is held while calling Stripe.** Stripe is called first, then `CaptureTransactionService` locks the row (`SELECT ... FOR UPDATE`), re-checks the *current* DB state, writes, and commits.
- Scheduler thread has no JWT — these services do not check permissions.

---

## 3. Job 1 — `cancelExpiredBookings` (`BookingExpirationService.process`)

Goal: cancel expired Pending bookings, **but only after asking Stripe** — the customer may have just paid.

### 3.1 Find the PaymentIntent

- `stripePaymentId != null` → `stripePaymentService.retrieve(id)`.
- `stripePaymentId == null` → the intent may exist but the backend died before saving its id:
  - `findByBookingId` (Stripe Search on `metadata['bookingId']`, prefers a non-canceled intent; Search has ~1 min delay).
  - Not found → `cancelIfEligible(bookingId, null)` (cancel directly).
  - Found → `adoptPaymentIntentId` (save the id only if booking still has none; conflict → skip), then evaluate.

### 3.2 Decide by PaymentIntent status (`evaluate`)

| Stripe status | Action |
|---|---|
| `requires_payment_method` / `requires_action` / `requires_confirmation` | If capture `IN_PROGRESS`/`SUCCEEDED` in DB → skip. Else cancel intent on Stripe (idempotency key `cancel:booking:{id}:intent:{pi}`, reason `ABANDONED`). If result is `canceled` → `cancelIfEligible`. If Stripe rejects the cancel (`InvalidRequestException`, usually status just changed) → retrieve again and re-evaluate **once**. |
| `processing` / `requires_capture` | `markProcessing` (Pending → PROCESSING). Do **not** cancel, do **not** capture here (webhook / reconcile captures). |
| `succeeded` | `verify` (intent id, `metadata.bookingId`, amount, currency) → `finalizePaid`. Mismatch → log `INCONSISTENCY`, no change. |
| `canceled` | `cancelIfEligible` |
| other | log, no change |

---

## 4. Job 2 — `reconcilePayments` (`BookingExpirationService.reconcile`)

Goal: recover from missed webhooks and captures stuck because the server died / timed out mid-capture. Not a second cancel cron.

| Stripe status | Action |
|---|---|
| `succeeded` | `verify` → `finalizePaid` (mismatch → log `INCONSISTENCY`) |
| `requires_capture` + capture `IN_PROGRESS` | `reclaimStuckCapture` (only if `captureStartedAt < now - 5min`; resets `captureStartedAt` so only one retry wins) → `captureClaimed` (same idempotency key → never captures twice) |
| `requires_capture` + capture not started | Missed `amount_capturable_updated` → `stripeWebhookService.onCapturable` |
| `canceled` | `markCaptureFailed` (IN_PROGRESS → FAILED) then `cancelIfEligible` |
| `requires_payment_method` | `revertToPending` (PROCESSING → Pending); expiration cron handles it later |
| other | log, nothing to do |

---

## 5. DB transitions (`CaptureTransactionService`)

Every method: lock booking with `findByIdForUpdate`, check intent id matches stored `stripePaymentId`, re-check state, write.

| Method | Transition | Guard |
|---|---|---|
| `cancelIfEligible` | Pending/PROCESSING → `Cancelled` | intent id matches (null allowed); capture not `IN_PROGRESS`/`SUCCEEDED` |
| `markProcessing` | Pending → `PROCESSING` | only from Pending |
| `finalizePaid` | Pending/PROCESSING → `Completed` + capture `SUCCEEDED` | Completed → idempotent; **Cancelled → `REFUND_PENDING`** (paid after cancel, manual refund, no auto refund) |
| `revertToPending` | PROCESSING → `Pending` | capture not `IN_PROGRESS`/`SUCCEEDED` |
| `claimCapture` | capture NOT_STARTED → `IN_PROGRESS` (+ `captureStartedAt`) | payment Pending/PROCESSING |
| `reclaimStuckCapture` | refresh `captureStartedAt` | capture `IN_PROGRESS` older than cutoff |
| `markCaptureFailed` | capture IN_PROGRESS → `FAILED` | — |
| `adoptPaymentIntentId` | set `stripePaymentId` | only if currently null; never overwrites |

---

## 6. Race conditions covered

| Race | How it's handled |
|---|---|
| Cron cancels while customer is paying | Stripe status checked first; cancel rejected → re-retrieve and re-evaluate once |
| Cron vs webhook capture | Re-read DB capture status before cancelling the intent; `cancelIfEligible` refuses when capture `IN_PROGRESS`/`SUCCEEDED` |
| Payment succeeds after booking cancelled | `finalizePaid` → `REFUND_PENDING` + `INCONSISTENCY` log |
| Intent created but id never saved | Stripe Search by `metadata.bookingId` + `adoptPaymentIntentId` |
| Webhook missed | Reconcile job re-queries PROCESSING / Pending bookings |
| Server dies mid-capture | Reconcile retries capture stuck > 5 min, same idempotency key |
| Two runs overlapping | `fixedDelay` + row lock + state re-check |

---

## 7. Notes / caveats

- `reconcilePayments` also selects **all `Pending` bookings with an intent**, not only expired ones → one Stripe `retrieve` per Pending booking every 5 min. Fine at small volume; watch Stripe rate limits as volume grows.
- Spring's default scheduler pool has 1 thread (no `spring.task.scheduling.pool.size` configured), so the two jobs run sequentially on the same thread — a slow reconcile run delays the 30s expiration job.
- `@Scheduled` is per-instance: running multiple app instances runs the jobs on each. Correctness is kept by row locks + idempotency keys, but Stripe calls are duplicated.
- `BookingScheduler` logs with `System.out.println`; the services use SLF4J.

---

## 8. Tests

- `src/test/java/.../scheduler/BookingSchedulerTest.java`
- `src/test/java/.../services/Payment/BookingExpirationServiceTest.java`
- `src/test/java/.../services/Payment/CaptureTransactionServiceTest.java`
