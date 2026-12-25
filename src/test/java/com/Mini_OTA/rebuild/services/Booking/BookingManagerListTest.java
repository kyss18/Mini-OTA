package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.BookingRoom;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.response.Booking.ResManagerBookingDTO;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.BookingRoomRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.BookingService;
import com.Mini_OTA.rebuild.service.RoomCalendarService;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.CurrentUserHotel;
import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// GET /api/v1/manager/bookings — hotel luôn lấy từ người gọi (CurrentUserHotel),
// filter truyền thẳng xuống repository, trả DTO (không trả entity).
@ExtendWith(MockitoExtension.class)
public class BookingManagerListTest {
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BookingRoomRepository bookingRoomRepository;
    @Mock
    private AuthorizeUtil authorizeUtil;
    @Mock
    private TransactionTemplate transactionTemplate;
    @Mock
    private RoomCalendarService roomCalendarService;
    @Mock
    private CurrentUserHotel currentUserHotel;
    @InjectMocks
    private BookingService bookingService;

    private Booking booking(Long id, Hotel hotel) {
        RoomType type = new RoomType();
        type.setId(3L);
        type.setName("Deluxe");
        type.setPrice(new BigDecimal("999"));
        Room room = new Room();
        room.setId(10L);
        room.setRoomNumber("101");
        room.setHotel(hotel);
        room.setRoomType(type);
        Booking booking = new Booking();
        booking.setId(id);
        booking.setHotel(hotel);
        booking.setCheckIn(LocalDate.now().plusDays(1));
        booking.setCheckOut(LocalDate.now().plusDays(3));
        booking.setAmount(new BigDecimal("200"));
        booking.setPaymentStatus(PaymentStatus.Pending);
        booking.setBookingDate(LocalDateTime.now());
        booking.setExpirationTime(LocalDateTime.now().plusMinutes(15));
        booking.setGuestFullName("Guest");
        BookingRoom bookingRoom = new BookingRoom();
        bookingRoom.setId(77L);
        bookingRoom.setRoom(room);
        bookingRoom.setBooking(booking);
        bookingRoom.setPricePerNight(new BigDecimal("100"));
        booking.setBookingRooms(List.of(bookingRoom));
        return booking;
    }

    @Test
    void listsBookingsOfCallersHotelAsSlimDto() {
        Hotel hotel = new Hotel();
        hotel.setId(5L);
        Booking guestBooking = booking(1L, hotel);
        guestBooking.setGuestEmail("guest@x.com");
        guestBooking.setGuestPhone("0900");
        Booking accountBooking = booking(2L, hotel);
        User customer = new User();
        customer.setFullName("Alice");
        customer.setEmail("alice@x.com");
        customer.setPhone("0911");
        accountBooking.setUser(customer);
        accountBooking.setPayableAmount(new BigDecimal("150"));
        accountBooking.setStripePaymentId("pi_test");
        when(currentUserHotel.currentUserHotelId()).thenReturn(5L);
        when(bookingRepository.findAllByHotelForManager(5L, null, null))
                .thenReturn(List.of(guestBooking, accountBooking));

        List<ResManagerBookingDTO> result = bookingService.getManagerBookings(null, null);

        assertEquals(2, result.size());
        ResManagerBookingDTO guest = result.get(0);
        assertEquals(1L, guest.getBookingId());
        assertEquals("Guest", guest.getCustomerName());
        assertEquals("guest@x.com", guest.getCustomerEmail());
        assertEquals("0900", guest.getCustomerPhone());
        assertEquals(2L, guest.getNights());
        assertEquals(PaymentStatus.Pending, guest.getPaymentStatus());
        assertEquals(1, guest.getRooms().size());
        assertEquals(77L, guest.getRooms().get(0).getBookingRoomId());
        assertEquals(10L, guest.getRooms().get(0).getRoomId());
        assertEquals("101", guest.getRooms().get(0).getRoomNumber());
        assertEquals(3L, guest.getRooms().get(0).getRoomTypeId());
        assertEquals("Deluxe", guest.getRooms().get(0).getRoomTypeName());
        // Giá chốt lúc đặt (100), không phải giá hiện tại của loại phòng (999).
        assertEquals(new BigDecimal("100"), guest.getRooms().get(0).getPricePerNight());
        assertEquals(guestBooking.getExpirationTime(), guest.getExpirationTime());
        // Booking cũ không có snapshot payable: 100 x 2 đêm.
        assertEquals(new BigDecimal("200"), guest.getPayableAmount());
        assertNull(guest.getPaymentProvider());
        ResManagerBookingDTO account = result.get(1);
        assertEquals(new BigDecimal("150"), account.getPayableAmount());
        assertEquals(PaymentProvider.STRIPE, account.getPaymentProvider());
        assertEquals("Alice", account.getCustomerName());
        assertEquals("alice@x.com", account.getCustomerEmail());
        assertEquals("0911", account.getCustomerPhone());
    }

    @Test
    void passesFiltersThrough() {
        when(currentUserHotel.currentUserHotelId()).thenReturn(5L);
        when(bookingRepository.findAllByHotelForManager(5L, 10L, PaymentStatus.Completed)).thenReturn(List.of());

        assertEquals(0, bookingService.getManagerBookings(10L, PaymentStatus.Completed).size());
        verify(bookingRepository).findAllByHotelForManager(5L, 10L, PaymentStatus.Completed);
    }

    @Test
    void callerWithoutHotel_403AndNoQuery() {
        when(currentUserHotel.currentUserHotelId()).thenThrow(new Forbidden("You do not manage any hotel"));

        assertThrows(Forbidden.class, () -> bookingService.getManagerBookings(null, null));
        verify(bookingRepository, never()).findAllByHotelForManager(any(), any(), any());
    }
}
