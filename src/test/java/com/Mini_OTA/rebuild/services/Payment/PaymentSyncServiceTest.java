package com.Mini_OTA.rebuild.services.Payment;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.ServiceUnavailable;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.response.Payment.ResPaymentSyncDTO;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.CaptureTransactionService;
import com.Mini_OTA.rebuild.service.PaymentSyncService;
import com.Mini_OTA.rebuild.service.StripePaymentService;
import com.Mini_OTA.rebuild.service.StripeWebhookService;
import com.Mini_OTA.rebuild.util.HashUtils;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.stripe.exception.ApiConnectionException;
import com.stripe.model.PaymentIntent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// docs/modules/Payment/Stripe/Sync.md mục 7 — quyền + từng trạng thái Stripe.
// Luồng capture thật nằm ở StripeWebhookService (mock ở đây).
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class PaymentSyncServiceTest {
    private static final String PI = "pi_123";
    private static final String TOKEN = "guest-token-abc";

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private StripePaymentService stripePaymentService;
    @Mock
    private StripeWebhookService stripeWebhookService;
    @Mock
    private CaptureTransactionService captureTransactionService;
    @InjectMocks
    private PaymentSyncService paymentSyncService;

    private MockedStatic<JwtUtils> jwt;

    @BeforeEach
    void setUp() {
        jwt = Mockito.mockStatic(JwtUtils.class);
        jwt.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());
    }

    @AfterEach
    void tearDown() {
        jwt.close();
    }

    private User user(long id, String roleName) {
        Role role = new Role();
        role.setRoleName(roleName);
        User user = new User();
        user.setId(id);
        user.setRoleEntity(role);
        return user;
    }

    private Booking guestBooking(PaymentStatus status) {
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setPaymentStatus(status);
        booking.setStripePaymentId(PI);
        booking.setAmount(new BigDecimal("100.00"));
        booking.setGuestAccessTokenHash(HashUtils.sha256Hex(TOKEN));
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        return booking;
    }

    private Booking ownedBooking(User owner) {
        Booking booking = guestBooking(PaymentStatus.Pending);
        booking.setGuestAccessTokenHash(null);
        booking.setUser(owner);
        return booking;
    }

    private void loginAs(User user) {
        jwt.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.of("u@x.com"));
        when(userRepository.findByEmail("u@x.com")).thenReturn(Optional.of(user));
    }

    private PaymentIntent intent(String status) throws Exception {
        PaymentIntent intent = new PaymentIntent();
        intent.setId(PI);
        intent.setStatus(status);
        intent.setMetadata(Map.of("bookingId", "1"));
        when(stripePaymentService.retrieve(PI)).thenReturn(intent);
        return intent;
    }

    // #1-3: khách chưa trả xong -> không đổi gì.
    @ParameterizedTest(name = "status = {0}")
    @ValueSource(strings = {"requires_payment_method", "requires_confirmation", "requires_action"})
    void sync_customerNotDone_noChange(String status) throws Exception {
        guestBooking(PaymentStatus.Pending);
        intent(status);

        ResPaymentSyncDTO res = paymentSyncService.sync(1L, TOKEN);

        assertEquals(PaymentStatus.Pending, res.getPaymentStatus());
        assertEquals(CaptureStatus.NOT_STARTED, res.getCaptureStatus());
        assertEquals(status, res.getStripeStatus());
        verifyNoInteractions(captureTransactionService);
        verifyNoInteractions(stripeWebhookService);
    }

    // #4
    @Test
    void sync_processing_marksProcessing() throws Exception {
        Booking booking = guestBooking(PaymentStatus.Pending);
        intent("processing");
        doAnswer(inv -> {
            booking.setPaymentStatus(PaymentStatus.PROCESSING);
            return true;
        }).when(captureTransactionService).markProcessing(1L, PI);

        ResPaymentSyncDTO res = paymentSyncService.sync(1L, TOKEN);

        assertEquals(PaymentStatus.PROCESSING, res.getPaymentStatus());
        assertEquals("processing", res.getStripeStatus());
        verify(stripeWebhookService, never()).captureIfAuthorized(any(), any());
    }

    // #5
    @Test
    void sync_requiresCapture_usesSharedCapture() throws Exception {
        Booking booking = guestBooking(PaymentStatus.Pending);
        PaymentIntent intent = intent("requires_capture");
        doAnswer(inv -> {
            booking.setPaymentStatus(PaymentStatus.Completed);
            booking.setCaptureStatus(CaptureStatus.SUCCEEDED);
            return null;
        }).when(stripeWebhookService).captureIfAuthorized(booking, intent);

        ResPaymentSyncDTO res = paymentSyncService.sync(1L, TOKEN);

        assertEquals(PaymentStatus.Completed, res.getPaymentStatus());
        assertEquals(CaptureStatus.SUCCEEDED, res.getCaptureStatus());
    }

    // #8 / #9 / #10: lượt khác đang capture -> trả trạng thái chưa chốt, không capture lại.
    @Test
    void sync_captureAlreadyClaimedElsewhere_returnsUnresolved() throws Exception {
        Booking booking = guestBooking(PaymentStatus.Pending);
        booking.setCaptureStatus(CaptureStatus.IN_PROGRESS);
        intent("requires_capture");

        ResPaymentSyncDTO res = paymentSyncService.sync(1L, TOKEN);

        assertEquals(PaymentStatus.Pending, res.getPaymentStatus());
        assertEquals(CaptureStatus.IN_PROGRESS, res.getCaptureStatus());
        verify(stripePaymentService, never()).capture(anyString(), anyLong());
    }

    // #6
    @Test
    void sync_succeeded_finalizes() throws Exception {
        Booking booking = guestBooking(PaymentStatus.PROCESSING);
        PaymentIntent intent = intent("succeeded");

        paymentSyncService.sync(1L, TOKEN);

        verify(stripeWebhookService).finalizeIfSucceeded(booking, intent);
    }

    // #7
    @Test
    void sync_canceled_cancelsIfEligible() throws Exception {
        guestBooking(PaymentStatus.Pending);
        intent("canceled");

        paymentSyncService.sync(1L, TOKEN);

        verify(captureTransactionService).markCaptureFailed(1L, PI);
        verify(captureTransactionService).cancelIfEligible(1L, PI);
    }

    // #11 / Stripe unavailable -> 503, booking không đổi.
    @Test
    void sync_stripeUnavailable_throws503() throws Exception {
        guestBooking(PaymentStatus.Pending);
        when(stripePaymentService.retrieve(PI)).thenThrow(new ApiConnectionException("timeout"));

        assertThrows(ServiceUnavailable.class, () -> paymentSyncService.sync(1L, TOKEN));
        verifyNoInteractions(captureTransactionService);
    }

    // #16
    @Test
    void sync_alreadyCompleted_returnsWithoutStripe() throws Exception {
        Booking booking = guestBooking(PaymentStatus.Completed);
        booking.setCaptureStatus(CaptureStatus.SUCCEEDED);

        ResPaymentSyncDTO res = paymentSyncService.sync(1L, TOKEN);

        assertEquals(PaymentStatus.Completed, res.getPaymentStatus());
        assertNull(res.getStripeStatus());
        verify(stripePaymentService, never()).retrieve(anyString());
    }

    // #17
    @Test
    void sync_alreadyCancelled_doesNotReactivate() throws Exception {
        guestBooking(PaymentStatus.Cancelled);

        ResPaymentSyncDTO res = paymentSyncService.sync(1L, TOKEN);

        assertEquals(PaymentStatus.Cancelled, res.getPaymentStatus());
        verify(stripePaymentService, never()).retrieve(anyString());
        verifyNoInteractions(captureTransactionService);
    }

    @Test
    void sync_notFound_404() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFound.class, () -> paymentSyncService.sync(1L, TOKEN));
    }

    @Test
    void sync_noPaymentIntent_409() {
        Booking booking = guestBooking(PaymentStatus.Pending);
        booking.setStripePaymentId(null);

        assertThrows(Confict.class, () -> paymentSyncService.sync(1L, TOKEN));
    }

    // #18: quyền
    @Test
    void sync_guestWrongToken_403() {
        guestBooking(PaymentStatus.Pending);

        assertThrows(Forbidden.class, () -> paymentSyncService.sync(1L, "wrong"));
    }

    @Test
    void sync_guestMissingToken_403() {
        guestBooking(PaymentStatus.Pending);

        assertThrows(Forbidden.class, () -> paymentSyncService.sync(1L, null));
    }

    @Test
    void sync_legacyGuestBookingWithoutToken_403() {
        Booking booking = guestBooking(PaymentStatus.Pending);
        booking.setGuestAccessTokenHash(null);

        assertThrows(Forbidden.class, () -> paymentSyncService.sync(1L, TOKEN));
    }

    // Token khách KHÔNG mở được booking của user có tài khoản.
    @Test
    void sync_tokenOnUserBooking_403() {
        Booking booking = ownedBooking(user(5L, "CUSTOMER"));
        booking.setGuestAccessTokenHash(HashUtils.sha256Hex(TOKEN));

        assertThrows(Forbidden.class, () -> paymentSyncService.sync(1L, TOKEN));
    }

    @Test
    void sync_otherUser_403() {
        ownedBooking(user(5L, "CUSTOMER"));
        loginAs(user(6L, "CUSTOMER"));

        assertThrows(Forbidden.class, () -> paymentSyncService.sync(1L, null));
    }

    @Test
    void sync_owner_allowed() throws Exception {
        ownedBooking(user(5L, "CUSTOMER"));
        loginAs(user(5L, "CUSTOMER"));
        intent("requires_action");

        ResPaymentSyncDTO res = paymentSyncService.sync(1L, null);

        assertEquals(1L, res.getBookingId());
    }

    @Test
    void sync_owner_role_forbidden() {
        ownedBooking(user(5L, "CUSTOMER"));
        loginAs(user(9L, "ROLE_OWNER"));

        assertThrows(Forbidden.class, () -> paymentSyncService.sync(1L, null));
    }

    @Test
    void sync_admin_allowed() throws Exception {
        ownedBooking(user(5L, "CUSTOMER"));
        loginAs(user(9L, "ROLE_ADMIN"));
        intent("requires_action");

        ResPaymentSyncDTO res = paymentSyncService.sync(1L, null);

        assertEquals(1L, res.getBookingId());
    }
}
