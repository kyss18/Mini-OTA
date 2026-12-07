package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.service.BookingCancellationService;
import com.Mini_OTA.rebuild.service.BookingExpirationService;
import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.SePayWebhookResult;
import com.stripe.exception.InvalidRequestException;
import com.stripe.model.PaymentIntent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

// docs/modules/Booking/RoomCalendarTest.md — D (LIFE) and E (LATE), real MySQL.
// Stripe calls are mocked; the state transitions run through the real
// CaptureTransactionService / BookingService / BookingCancellationService /
// BookingExpirationService.
class RoomCalendarLifecycleIntegrationTest extends RoomCalendarFixture {

    @Autowired
    private BookingCancellationService bookingCancellationService;
    @Autowired
    private BookingExpirationService bookingExpirationService;

    private String pi() {
        return "pi_rcalit_" + tag;
    }

    private Long bookWithIntent() throws Exception {
        Long id = book(D, D.plusDays(3), a);
        setStripeIntent(id, pi());
        return id;
    }

    private void assertFirm(Long id, int expectedRows) {
        List<Cal> rows = calOfBooking(id);
        assertEquals(expectedRows, rows.size(), rows.toString());
        rows.forEach(r -> assertNull(r.expiresAt(), "expected firm hold: " + r));
    }

    private PaymentIntent intent(String status) {
        PaymentIntent intent = new PaymentIntent();
        intent.setId(pi());
        intent.setStatus(status);
        return intent;
    }

    private void loginAsCancelAll() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "rcalit-admin", null, List.of(new SimpleGrantedAuthority("BOOKING_CANCEL_ALL"))));
    }

    // =============================== D. Lifecycle

    @Test
    @DisplayName("LIFE-01 markProcessing -> expires_at = NULL")
    void life01_markProcessing() throws Exception {
        Long id = bookWithIntent();

        assertTrue(captureTransactionService.markProcessing(id, pi()));

        assertEquals(PaymentStatus.PROCESSING, statusOf(id));
        assertFirm(id, 3);
    }

    @Test
    @DisplayName("LIFE-02 revertToPending -> expires_at = expirationTime")
    void life02_revertToPending() throws Exception {
        Long id = bookWithIntent();
        assertTrue(captureTransactionService.markProcessing(id, pi()));

        assertTrue(captureTransactionService.revertToPending(id, pi()));

        assertEquals(PaymentStatus.Pending, statusOf(id));
        LocalDateTime expiration = expirationOf(id);
        List<Cal> rows = calOfBooking(id);
        assertEquals(3, rows.size());
        rows.forEach(r -> assertEquals(expiration, r.expiresAt(), r.toString()));
    }

    @Test
    @DisplayName("LIFE-03 finalizePaid Pending -> Completed: NULL, every row kept")
    void life03_finalizePaid() throws Exception {
        Long id = bookWithIntent();

        assertTrue(captureTransactionService.finalizePaid(id, pi()));

        assertEquals(PaymentStatus.Completed, statusOf(id));
        assertEquals(CaptureStatus.SUCCEEDED, reload(id).getCaptureStatus());
        assertFirm(id, 3);
    }

    @Test
    @DisplayName("LIFE-04 SePay right amount -> NULL, MARKED_PAID")
    void life04_sepayPaid() throws Exception {
        Long id = book(D, D.plusDays(3), a);

        assertEquals(SePayWebhookResult.MARKED_PAID, bookingService.markPaidIfAmountMatches(id, payableOf(id)));

        assertEquals(PaymentStatus.Completed, statusOf(id));
        assertFirm(id, 3);
    }

    @Test
    @DisplayName("LIFE-05 SePay wrong amount -> calendar unchanged, AMOUNT_MISMATCH")
    void life05_sepayWrongAmount() throws Exception {
        Long id = book(D, D.plusDays(3), a);
        List<Cal> before = calOfBooking(id);

        assertEquals(SePayWebhookResult.AMOUNT_MISMATCH,
                bookingService.markPaidIfAmountMatches(id, payableOf(id).subtract(BigDecimal.ONE)));

        assertEquals(PaymentStatus.Pending, statusOf(id));
        assertEquals(before, calOfBooking(id));
    }

    @Test
    @DisplayName("LIFE-06 cancel without intent -> every row deleted")
    void life06_cancelWithoutIntent() throws Exception {
        Long id = book(D, D.plusDays(3), a);
        loginAsCancelAll();

        bookingCancellationService.cancel(id);

        assertEquals(PaymentStatus.Cancelled, statusOf(id));
        assertTrue(calOfBooking(id).isEmpty());
        assertEquals(201, postBooking(D, D.plusDays(3), a).status(), "room is free again");
    }

    @Test
    @DisplayName("LIFE-07 cancel with intent (Stripe cancel ok) -> every row deleted")
    void life07_cancelWithIntent() throws Exception {
        Long id = bookWithIntent();
        when(stripePaymentService.cancel(eq(pi()), anyLong())).thenReturn(intent("canceled"));
        loginAsCancelAll();

        bookingCancellationService.cancel(id);

        assertEquals(PaymentStatus.Cancelled, statusOf(id));
        assertTrue(calOfBooking(id).isEmpty());
    }

    @Test
    @DisplayName("LIFE-08 Stripe refuses to cancel -> calendar unchanged")
    void life08_stripeRefusesCancel() throws Exception {
        Long id = bookWithIntent();
        List<Cal> before = calOfBooking(id);
        when(stripePaymentService.cancel(eq(pi()), anyLong()))
                .thenThrow(new InvalidRequestException("cannot cancel", null, null, "payment_intent_unexpected_state", 400, null));
        loginAsCancelAll();

        assertThrows(Confict.class, () -> bookingCancellationService.cancel(id));

        assertEquals(PaymentStatus.Pending, statusOf(id));
        assertEquals(before, calOfBooking(id));
    }

    @Test
    @DisplayName("LIFE-09 scheduler cancelExpired -> every row deleted")
    void life09_schedulerCancelExpired() throws Exception {
        // (a) BookingService.cancelExpired (ensurePayable / cron for bookings without intent).
        Long first = book(D, D.plusDays(3), a);
        expire(first);
        bookingService.cancelExpired(reload(first));
        assertEquals(PaymentStatus.Cancelled, statusOf(first));
        assertTrue(calOfBooking(first).isEmpty());

        // (b) The cron's per-booking step (BookingScheduler -> BookingExpirationService.process):
        //     no intent at Stripe, expired past the 2-minute grace -> cancelIfEligible -> release.
        Long second = book(D, D.plusDays(3), b);
        Timestamp longAgo = Timestamp.valueOf(LocalDateTime.now().minusMinutes(10));
        jdbc.update("UPDATE bookings SET expiration_time = ? WHERE id = ?", longAgo, second);
        jdbc.update("UPDATE room_calendar SET expires_at = ? WHERE booking_room_id = ?", longAgo, bookingRoomId(second, b));
        when(stripePaymentService.findByBookingId(second)).thenReturn(Optional.empty());
        bookingExpirationService.process(reload(second));
        assertEquals(PaymentStatus.Cancelled, statusOf(second));
        assertTrue(calOfBooking(second).isEmpty());
    }

    @Test
    @DisplayName("LIFE-10 cancelIfEligible from webhook canceled -> every row deleted")
    void life10_webhookCanceled() throws Exception {
        Long id = bookWithIntent();

        assertTrue(captureTransactionService.cancelIfEligible(id, pi()));

        assertEquals(PaymentStatus.Cancelled, statusOf(id));
        assertTrue(calOfBooking(id).isEmpty());
    }

    @Test
    @DisplayName("LIFE-11 Cancelled + money arrives -> REFUND_PENDING, no error, still no rows")
    void life11_cancelledThenMoney() throws Exception {
        Long sepay = book(D, D.plusDays(3), a);
        assertTrue(captureTransactionService.cancelIfEligible(sepay, null));
        assertEquals(SePayWebhookResult.REFUND_PENDING, bookingService.markPaidIfAmountMatches(sepay, payableOf(sepay)));
        assertEquals(PaymentStatus.REFUND_PENDING, statusOf(sepay));
        assertTrue(calOfBooking(sepay).isEmpty());

        Long stripe = book(D, D.plusDays(3), b);
        setStripeIntent(stripe, pi());
        assertTrue(captureTransactionService.cancelIfEligible(stripe, pi()));
        assertTrue(captureTransactionService.finalizePaid(stripe, pi()));
        assertEquals(PaymentStatus.REFUND_PENDING, statusOf(stripe));
        assertTrue(calOfBooking(stripe).isEmpty());
    }

    @Test
    @DisplayName("LIFE-12 finalizePaid again when already Completed -> unchanged")
    void life12_finalizeTwice() throws Exception {
        Long id = bookWithIntent();
        assertTrue(captureTransactionService.finalizePaid(id, pi()));
        List<Cal> before = calOfBooking(id);

        assertFalse(captureTransactionService.finalizePaid(id, pi()));

        assertEquals(PaymentStatus.Completed, statusOf(id));
        assertEquals(before, calOfBooking(id));
        assertFirm(id, 3);
    }

    // =============================== E. Late payment

    @Test
    @DisplayName("LATE-01 A (SePay) expired, B reclaims, A's money arrives -> A REFUND_PENDING, webhook REFUND_PENDING, B's rows kept")
    void late01_sepayAfterReclaim() throws Exception {
        Long first = book(D, D.plusDays(3), a);
        expire(first);
        Long second = book(D, D.plusDays(3), a);

        SePayWebhookResult result = bookingService.markPaidIfAmountMatches(first, payableOf(first));

        assertEquals(SePayWebhookResult.REFUND_PENDING, result);
        assertEquals(PaymentStatus.REFUND_PENDING, statusOf(first));
        assertTrue(calOfBooking(first).isEmpty());
        assertEquals(range(D, D.plusDays(3)), nights(calOfBooking(second)));
        assertEquals(PaymentStatus.Pending, statusOf(second));
    }

    @Test
    @DisplayName("LATE-02 A has 2 rooms, B takes 1, A's money arrives -> A REFUND_PENDING, A's remaining rows deleted")
    void late02_partialReclaim() throws Exception {
        Long first = book(D, D.plusDays(3), a, b);
        expire(first);
        Long second = book(D, D.plusDays(3), a);
        assertEquals(3, calOfBookingRoom(first, b).size(), "room b is still held by A before the payment");

        assertEquals(SePayWebhookResult.REFUND_PENDING, bookingService.markPaidIfAmountMatches(first, payableOf(first)));

        assertEquals(PaymentStatus.REFUND_PENDING, statusOf(first));
        assertTrue(calOfBooking(first).isEmpty(), "A's rows of room b must be released: " + calOfBooking(first));
        assertEquals(3, calOfBooking(second).size());
    }

    @Test
    @DisplayName("LATE-03 A expired, nobody took the room, money arrives -> Completed, expires_at = NULL")
    void late03_lateButStillFree() throws Exception {
        Long id = book(D, D.plusDays(3), a);
        expire(id);

        assertEquals(SePayWebhookResult.MARKED_PAID, bookingService.markPaidIfAmountMatches(id, payableOf(id)));

        assertEquals(PaymentStatus.Completed, statusOf(id));
        assertFirm(id, 3);
    }

    @Test
    @DisplayName("LATE-04 as LATE-01 but through finalizePaid (Stripe) -> REFUND_PENDING, captureStatus SUCCEEDED")
    void late04_stripeAfterReclaim() throws Exception {
        Long first = book(D, D.plusDays(3), a);
        expire(first);
        Long second = book(D, D.plusDays(3), a);
        // The intent id is recorded only now (e.g. recovered by the cron after
        // the reclaim); a booking that already had it would not be reclaimed (RCL-02).
        setStripeIntent(first, pi());

        assertTrue(captureTransactionService.finalizePaid(first, pi()));

        assertEquals(PaymentStatus.REFUND_PENDING, statusOf(first));
        assertEquals(CaptureStatus.SUCCEEDED, reload(first).getCaptureStatus());
        assertTrue(calOfBooking(first).isEmpty());
        assertEquals(3, calOfBooking(second).size());
    }
}
