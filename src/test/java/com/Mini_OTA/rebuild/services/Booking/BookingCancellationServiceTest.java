package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.BookingRoom;
import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.ServiceUnavailable;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.BookingCancellationService;
import com.Mini_OTA.rebuild.service.CaptureTransactionService;
import com.Mini_OTA.rebuild.service.StripePaymentService;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.CurrentUserHotel;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.stripe.exception.ApiConnectionException;
import com.stripe.exception.InvalidRequestException;
import com.stripe.model.PaymentIntent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// docs/modules/Booking/cancelbooking.md — đã huỷ / hết hạn thì không huỷ được,
// còn lại huỷ (kèm huỷ PaymentIntent Stripe an toàn với capture).
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class BookingCancellationServiceTest {
    private static final String PI = "pi_123";
    private static final String EMAIL = "owner@x.com";

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuthorizeUtil authorizeUtil;
    @Mock
    private StripePaymentService stripePaymentService;
    @Mock
    private CaptureTransactionService captureTransactionService;
    @Mock
    private CurrentUserHotel currentUserHotel;
    @InjectMocks
    private BookingCancellationService bookingCancellationService;

    private MockedStatic<JwtUtils> jwt;
    private User owner;

    @BeforeEach
    void setUp() {
        jwt = Mockito.mockStatic(JwtUtils.class);
        jwt.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.of(EMAIL));
        owner = user(7L, null);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
        when(authorizeUtil.check_role_all("BOOKING_CANCEL_OWN")).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        jwt.close();
    }

    private User user(Long id, Hotel hotel) {
        User user = new User();
        user.setId(id);
        user.setHotel(hotel);
        return user;
    }

    private Hotel hotel(Long id) {
        Hotel hotel = new Hotel();
        hotel.setId(id);
        return hotel;
    }

    private Booking booking(PaymentStatus status, String paymentIntentId) {
        Room room = new Room();
        room.setId(1L);
        room.setHotel(hotel(1L));
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setUser(owner);
        booking.setPaymentStatus(status);
        booking.setStripePaymentId(paymentIntentId);
        booking.setAmount(new BigDecimal("100"));
        booking.setExpirationTime(LocalDateTime.now().plusMinutes(10));
        BookingRoom bookingRoom = new BookingRoom();
        bookingRoom.setRoom(room);
        bookingRoom.setBooking(booking);
        booking.setBookingRooms(List.of(bookingRoom));
        when(bookingRepository.findBookingByUser_Authorize(1L)).thenReturn(Optional.of(booking));
        return booking;
    }

    private PaymentIntent intent(String status) {
        PaymentIntent intent = new PaymentIntent();
        intent.setId(PI);
        intent.setStatus(status);
        return intent;
    }

    // ---------- Spec: đã huỷ / hết hạn -> không huỷ được ----------

    @Test
    void alreadyCancelled_409() {
        booking(PaymentStatus.Cancelled, null);

        assertThrows(Confict.class, () -> bookingCancellationService.cancel(1L));
        verifyNoInteractions(captureTransactionService, stripePaymentService);
    }

    @Test
    void expiredPending_409() {
        booking(PaymentStatus.Pending, PI).setExpirationTime(LocalDateTime.now().minusMinutes(1));

        assertThrows(Confict.class, () -> bookingCancellationService.cancel(1L));
        verifyNoInteractions(captureTransactionService, stripePaymentService);
    }

    // Đã trả / đang xử lý tiền -> không huỷ (không có refund tự động).
    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = {"Completed", "PROCESSING", "REFUND_PENDING", "REFUNDED"})
    void paidOrProcessing_409(PaymentStatus status) {
        booking(status, PI);

        assertThrows(Confict.class, () -> bookingCancellationService.cancel(1L));
        verifyNoInteractions(captureTransactionService, stripePaymentService);
    }

    // ---------- Còn lại -> huỷ ----------

    @Test
    void pendingWithoutIntent_cancelsUnderLock() {
        booking(PaymentStatus.Pending, null);
        when(captureTransactionService.cancelIfEligible(1L, null)).thenReturn(true);

        assertDoesNotThrow(() -> bookingCancellationService.cancel(1L));
        verifyNoInteractions(stripePaymentService);
    }

    @Test
    void pendingWithoutIntent_stateChangedUnderLock_409() {
        booking(PaymentStatus.Pending, null);
        when(captureTransactionService.cancelIfEligible(1L, null)).thenReturn(false);

        assertThrows(Confict.class, () -> bookingCancellationService.cancel(1L));
    }

    @Test
    void pendingWithIntent_claimsCancelsStripeThenBooking() throws Exception {
        booking(PaymentStatus.Pending, PI);
        when(captureTransactionService.claimCancel(1L, PI)).thenReturn(true);
        when(stripePaymentService.cancel(PI, 1L)).thenReturn(intent("canceled"));
        when(captureTransactionService.cancelIfEligible(1L, PI)).thenReturn(true);

        assertDoesNotThrow(() -> bookingCancellationService.cancel(1L));
        verify(captureTransactionService).cancelIfEligible(1L, PI);
        verify(captureTransactionService, never()).releaseCancelClaim(anyLong(), anyString(), any());
    }

    // Capture đang chạy -> không gọi Stripe cancel.
    @Test
    void captureInProgress_409WithoutStripeCall() throws Exception {
        booking(PaymentStatus.Pending, PI);
        when(captureTransactionService.claimCancel(1L, PI)).thenReturn(false);

        assertThrows(Confict.class, () -> bookingCancellationService.cancel(1L));
        verify(stripePaymentService, never()).cancel(anyString(), anyLong());
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    // Khách vừa trả xong -> Stripe từ chối huỷ -> nhả claim, không huỷ booking.
    @Test
    void stripeRefusesCancel_releasesClaim409() throws Exception {
        booking(PaymentStatus.Pending, PI);
        when(captureTransactionService.claimCancel(1L, PI)).thenReturn(true);
        when(stripePaymentService.cancel(PI, 1L)).thenThrow(
                new InvalidRequestException("cannot cancel", null, null, "payment_intent_unexpected_state", 400, null));

        assertThrows(Confict.class, () -> bookingCancellationService.cancel(1L));
        verify(captureTransactionService).releaseCancelClaim(1L, PI, null);
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    @Test
    void stripeTimeout_releasesClaim503() throws Exception {
        booking(PaymentStatus.Pending, PI);
        when(captureTransactionService.claimCancel(1L, PI)).thenReturn(true);
        when(stripePaymentService.cancel(PI, 1L)).thenThrow(new ApiConnectionException("timeout"));

        assertThrows(ServiceUnavailable.class, () -> bookingCancellationService.cancel(1L));
        verify(captureTransactionService).releaseCancelClaim(1L, PI, null);
        verify(captureTransactionService, never()).cancelIfEligible(anyLong(), any());
    }

    @Test
    void stripeReturnsNonCanceled_releasesClaim409() throws Exception {
        booking(PaymentStatus.Pending, PI);
        when(captureTransactionService.claimCancel(1L, PI)).thenReturn(true);
        when(stripePaymentService.cancel(PI, 1L)).thenReturn(intent("requires_capture"));

        assertThrows(Confict.class, () -> bookingCancellationService.cancel(1L));
        verify(captureTransactionService).releaseCancelClaim(1L, PI, null);
    }

    // ---------- Quyền ----------

    @Test
    void notFound_404() {
        when(bookingRepository.findBookingByUser_Authorize(1L)).thenReturn(Optional.empty());

        assertThrows(NotFound.class, () -> bookingCancellationService.cancel(1L));
    }

    @Test
    void ownPermissionOtherUsersBooking_403() {
        booking(PaymentStatus.Pending, null).setUser(user(8L, null));

        assertThrows(Forbidden.class, () -> bookingCancellationService.cancel(1L));
        verifyNoInteractions(captureTransactionService);
    }

    @Test
    void ownPermissionGuestBooking_403() {
        booking(PaymentStatus.Pending, null).setUser(null);

        assertThrows(Forbidden.class, () -> bookingCancellationService.cancel(1L));
    }

    @Test
    void cancelAllPermission_canCancelAnyBooking() {
        booking(PaymentStatus.Pending, null).setUser(user(8L, null));
        when(authorizeUtil.check_role_all("BOOKING_CANCEL_ALL")).thenReturn(true);
        when(captureTransactionService.cancelIfEligible(1L, null)).thenReturn(true);

        assertDoesNotThrow(() -> bookingCancellationService.cancel(1L));
    }

    @Test
    void cancelRoomPermission_sameHotel_allowed() {
        booking(PaymentStatus.Pending, null).setUser(null);
        owner.setHotel(hotel(1L));
        when(authorizeUtil.check_role_all("BOOKING_CANCEL_ROOM")).thenReturn(true);
        when(captureTransactionService.cancelIfEligible(1L, null)).thenReturn(true);

        assertDoesNotThrow(() -> bookingCancellationService.cancel(1L));
    }

    @Test
    void cancelRoomPermission_otherHotel_403() {
        booking(PaymentStatus.Pending, null).setUser(null);
        owner.setHotel(hotel(2L));
        when(authorizeUtil.check_role_all("BOOKING_CANCEL_ROOM")).thenReturn(true);

        assertThrows(Forbidden.class, () -> bookingCancellationService.cancel(1L));
    }

    // ---------- PATCH /api/v1/manager/bookings/{id}/cancel ----------

    @Test
    void managerCancel_ownHotelViaBookingHotel_cancels() {
        Booking booking = booking(PaymentStatus.Pending, null);
        booking.setHotel(hotel(5L));
        when(currentUserHotel.currentUserHotelId()).thenReturn(5L);
        when(captureTransactionService.cancelIfEligible(1L, null)).thenReturn(true);

        assertDoesNotThrow(() -> bookingCancellationService.cancelForManagedHotel(1L));
        verify(captureTransactionService).cancelIfEligible(1L, null);
    }

    @Test
    void managerCancel_legacyBookingWithoutHotel_usesRoomHotel() {
        booking(PaymentStatus.Pending, null); // room hotel = 1, Booking.hotel null
        when(currentUserHotel.currentUserHotelId()).thenReturn(1L);
        when(captureTransactionService.cancelIfEligible(1L, null)).thenReturn(true);

        assertDoesNotThrow(() -> bookingCancellationService.cancelForManagedHotel(1L));
    }

    @Test
    void managerCancel_otherHotel_404WithoutCancelling() {
        Booking booking = booking(PaymentStatus.Pending, null);
        booking.setHotel(hotel(5L));
        when(currentUserHotel.currentUserHotelId()).thenReturn(9L);

        assertThrows(NotFound.class, () -> bookingCancellationService.cancelForManagedHotel(1L));
        verifyNoInteractions(captureTransactionService, stripePaymentService);
    }

    @Test
    void managerCancel_noHotel_403() {
        booking(PaymentStatus.Pending, null);
        when(currentUserHotel.currentUserHotelId()).thenThrow(new Forbidden("You do not manage any hotel"));

        assertThrows(Forbidden.class, () -> bookingCancellationService.cancelForManagedHotel(1L));
        verifyNoInteractions(captureTransactionService, stripePaymentService);
    }

    @Test
    void managerCancel_alreadyPaid_409() {
        Booking booking = booking(PaymentStatus.Completed, null);
        booking.setHotel(hotel(5L));
        when(currentUserHotel.currentUserHotelId()).thenReturn(5L);

        assertThrows(Confict.class, () -> bookingCancellationService.cancelForManagedHotel(1L));
        verifyNoInteractions(captureTransactionService, stripePaymentService);
    }

    @Test
    void managerCancel_withIntent_cancelsStripeThenBooking() throws Exception {
        Booking booking = booking(PaymentStatus.Pending, PI);
        booking.setHotel(hotel(5L));
        when(currentUserHotel.currentUserHotelId()).thenReturn(5L);
        when(captureTransactionService.claimCancel(1L, PI)).thenReturn(true);
        when(stripePaymentService.cancel(PI, 1L)).thenReturn(intent("canceled"));
        when(captureTransactionService.cancelIfEligible(1L, PI)).thenReturn(true);

        assertDoesNotThrow(() -> bookingCancellationService.cancelForManagedHotel(1L));
        verify(stripePaymentService).cancel(PI, 1L);
        verify(captureTransactionService).cancelIfEligible(1L, PI);
    }
}
