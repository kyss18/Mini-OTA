package com.Mini_OTA.rebuild.services.Payment;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.service.CaptureTransactionService;
import com.Mini_OTA.rebuild.service.StripePaymentService;
import com.Mini_OTA.rebuild.service.StripeWebhookService;
import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.stripe.model.PaymentIntent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@Tag("mysql")
public class PaymentConcurrencyIntegrationTest {
    private static final int WORKERS = 4;

    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private CaptureTransactionService captureTransactionService;
    @Autowired
    private StripeWebhookService stripeWebhookService;
    @MockitoBean
    private StripePaymentService stripePaymentService;

    private final List<Long> createdIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        bookingRepository.deleteAllById(createdIds);
        createdIds.clear();
    }

    private Booking newBooking(PaymentStatus status, CaptureStatus captureStatus) {
        Booking booking = new Booking();
        booking.setCheckIn(LocalDate.now().plusDays(30));
        booking.setCheckOut(LocalDate.now().plusDays(31));
        booking.setAmount(new BigDecimal("1000000"));
        booking.setBookingDate(LocalDateTime.now());
        booking.setExpirationTime(LocalDateTime.now().plusHours(1));
        booking.setPaymentStatus(status);
        booking.setCaptureStatus(captureStatus);
        booking.setStripePaymentId("pi_it_" + UUID.randomUUID());
        Booking saved = bookingRepository.save(booking);
        createdIds.add(saved.getId());
        return saved;
    }

    private Booking reload(Booking booking) {
        return bookingRepository.findById(booking.getId()).orElseThrow();
    }

    private PaymentIntent intent(Booking booking, String status) {
        PaymentIntent intent = new PaymentIntent();
        intent.setId(booking.getStripePaymentId());
        intent.setStatus(status);
        intent.setMetadata(Map.of("bookingId", String.valueOf(booking.getId())));
        return intent;
    }

    private <T> List<T> race(List<Callable<T>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<T>> futures = new ArrayList<>();
            for (Callable<T> task : tasks) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return task.call();
                }));
            }
            start.countDown();
            List<T> results = new ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    private long countTrue(List<Boolean> results) {
        return results.stream().filter(Boolean::booleanValue).count();
    }

    @Test
    void claimCapture_concurrentWorkers_exactlyOneWins() throws Exception {
        Booking booking = newBooking(PaymentStatus.Pending, CaptureStatus.NOT_STARTED);
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < WORKERS; i++) {
            tasks.add(() -> captureTransactionService.claimCapture(booking.getId(), booking.getStripePaymentId()));
        }

        assertEquals(1, countTrue(race(tasks)));
        assertEquals(CaptureStatus.IN_PROGRESS, reload(booking).getCaptureStatus());
    }

    @Test
    void sharedCaptureFlow_allEntryPointsTogether_capturesOnce() throws Exception {
        Booking booking = newBooking(PaymentStatus.Pending, CaptureStatus.NOT_STARTED);
        String pi = booking.getStripePaymentId();
        PaymentIntent authorized = intent(booking, "requires_capture");
        when(stripePaymentService.verify(any(), any())).thenReturn(true);
        when(stripePaymentService.capture(pi, booking.getId())).thenAnswer(inv -> {
            Thread.sleep(200);
            return intent(booking, "succeeded");
        });

        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < WORKERS; i++) {
            tasks.add(() -> {
                stripeWebhookService.captureIfAuthorized(reload(booking), authorized);
                return true;
            });
        }
        race(tasks);

        verify(stripePaymentService, times(1)).capture(anyString(), anyLong());
        Booking after = reload(booking);
        assertEquals(PaymentStatus.Completed, after.getPaymentStatus());
        assertEquals(CaptureStatus.SUCCEEDED, after.getCaptureStatus());
    }

    @Test
    void claimCancel_vsClaimCapture_exactlyOneWins() throws Exception {
        for (int round = 0; round < 5; round++) {
            Booking booking = newBooking(PaymentStatus.Pending, CaptureStatus.NOT_STARTED);
            Long id = booking.getId();
            String pi = booking.getStripePaymentId();

            List<Boolean> results = race(List.of(
                    () -> captureTransactionService.claimCancel(id, pi),
                    () -> captureTransactionService.claimCapture(id, pi)));

            assertEquals(1, countTrue(results), "round " + round);
            CaptureStatus after = reload(booking).getCaptureStatus();
            assertEquals(results.get(0) ? CaptureStatus.CANCELLING : CaptureStatus.IN_PROGRESS, after);
        }
    }

    @Test
    void cancelIfEligible_vsFinalize_neverOverwritesCompleted() throws Exception {
        Booking booking = newBooking(PaymentStatus.Pending, CaptureStatus.NOT_STARTED);
        Long id = booking.getId();
        String pi = booking.getStripePaymentId();
        captureTransactionService.claimCapture(id, pi);

        race(List.<Callable<Boolean>>of(
                () -> captureTransactionService.finalizePaid(id, pi),
                () -> captureTransactionService.cancelIfEligible(id, pi)));

        assertEquals(PaymentStatus.Completed, reload(booking).getPaymentStatus());
    }

    @Test
    void finalizePaid_duplicateEvents_completesOnce() throws Exception {
        Booking booking = newBooking(PaymentStatus.PROCESSING, CaptureStatus.IN_PROGRESS);
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < WORKERS; i++) {
            tasks.add(() -> captureTransactionService.finalizePaid(booking.getId(), booking.getStripePaymentId()));
        }

        assertEquals(1, countTrue(race(tasks)));
        Booking after = reload(booking);
        assertEquals(PaymentStatus.Completed, after.getPaymentStatus());
        assertEquals(CaptureStatus.SUCCEEDED, after.getCaptureStatus());
    }

    @Test
    void finalizePaid_cancelledBooking_becomesRefundPending() {
        Booking booking = newBooking(PaymentStatus.Cancelled, CaptureStatus.NOT_STARTED);

        captureTransactionService.finalizePaid(booking.getId(), booking.getStripePaymentId());

        assertEquals(PaymentStatus.REFUND_PENDING, reload(booking).getPaymentStatus());
    }

    @Test
    void cancellingValue_persistsInMysqlEnumColumn() {
        Booking booking = newBooking(PaymentStatus.Pending, CaptureStatus.NOT_STARTED);

        captureTransactionService.claimCancel(booking.getId(), booking.getStripePaymentId());

        assertEquals(CaptureStatus.CANCELLING, reload(booking).getCaptureStatus());
    }
}
