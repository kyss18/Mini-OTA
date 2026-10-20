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

// docs/modules/Payment/Stripe/AuthenticationPayment.md mục 13 (concurrency
// #20-27, #32-33) — chạy trên MySQL thật (application.properties / .env),
// mỗi worker 1 thread + 1 transaction commit thật, nên SELECT ... FOR UPDATE
// thật sự tranh lock. KHÔNG @Transactional (rollback sẽ không cho thread
// khác thấy dữ liệu) — tự xoá row trong @AfterEach. Stripe được mock.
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
        // Hạn ở tương lai để cron 30s đang chạy nền không đụng vào row test.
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

    // Chạy các task cùng lúc (cùng chờ 1 latch) và trả về kết quả từng task.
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

    // #23: nhiều worker cùng claimCapture -> đúng 1 thắng.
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

    // #20 / #21 / #22 / #24: webhook + cron 30s + cron 5 phút + /sync cùng
    // thấy requires_capture và cùng đi luồng chung -> Stripe capture đúng 1
    // lần, booking Completed/SUCCEEDED.
    @Test
    void sharedCaptureFlow_allEntryPointsTogether_capturesOnce() throws Exception {
        Booking booking = newBooking(PaymentStatus.Pending, CaptureStatus.NOT_STARTED);
        String pi = booking.getStripePaymentId();
        PaymentIntent authorized = intent(booking, "requires_capture");
        when(stripePaymentService.verify(any(), any())).thenReturn(true);
        when(stripePaymentService.capture(pi, booking.getId())).thenAnswer(inv -> {
            Thread.sleep(200); // capture chậm -> các worker khác chắc chắn chạy chồng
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

    // #25 / #26: claim huỷ và claim capture cùng lúc -> đúng 1 bên thắng.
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

    // Capture đã claim -> huỷ booking không được chen vào; Completed không bị ghi đè.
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

    // #27 / #32: succeeded tới nhiều lần cùng lúc -> Completed đúng 1 lần.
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

    // #33: booking đã huỷ mà Stripe succeeded -> REFUND_PENDING, không mở lại.
    @Test
    void finalizePaid_cancelledBooking_becomesRefundPending() {
        Booking booking = newBooking(PaymentStatus.Cancelled, CaptureStatus.NOT_STARTED);

        captureTransactionService.finalizePaid(booking.getId(), booking.getStripePaymentId());

        assertEquals(PaymentStatus.REFUND_PENDING, reload(booking).getPaymentStatus());
    }

    // CANCELLING được ghi/đọc thật trên cột ENUM MySQL (cần ALTER TABLE).
    @Test
    void cancellingValue_persistsInMysqlEnumColumn() {
        Booking booking = newBooking(PaymentStatus.Pending, CaptureStatus.NOT_STARTED);

        captureTransactionService.claimCancel(booking.getId(), booking.getStripePaymentId());

        assertEquals(CaptureStatus.CANCELLING, reload(booking).getCaptureStatus());
    }
}
