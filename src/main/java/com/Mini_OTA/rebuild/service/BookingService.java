package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.config.CustomUserDetailloading;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqCreateBookingDTO;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.RoleEnum;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import javax.management.relation.Role;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class BookingService {
    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final DiscountRepository discountRepository;
    private final DisCountDetailRepository disCountDetailRepository;
    private final AuthorizeUtil authorizeUtil;

    public BookingService(BookingRepository bookingRepository,
                          RoomRepository roomRepository, UserRepository userRepository, DiscountRepository discountRepository, DisCountDetailRepository disCountDetailRepository, AuthorizeUtil authorizeUtil) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.discountRepository = discountRepository;
        this.disCountDetailRepository = disCountDetailRepository;
        this.authorizeUtil = authorizeUtil;
    }
    public Booking create(ReqCreateBookingDTO reqCreateBookingDTO) throws NotFound,ExceptMessage{
        Optional<Room> optionalRoom=this.roomRepository.findDetailWithDiscount(reqCreateBookingDTO.getRoomId());
        List<String> error=new ArrayList<>();
        DiscountDetail booking_discount=null;
        if (optionalRoom.isEmpty()){
            error.add("Room not found");
        }
        else {
            if (reqCreateBookingDTO.getDiscountDetailId() != null) {
                Optional<DiscountDetail> optionalDiscountDetail = disCountDetailRepository.findById(reqCreateBookingDTO.getDiscountDetailId());
                if (optionalDiscountDetail.isEmpty()) {
                    error.add("Discount not found");
                } else {
                    Room room=optionalRoom.get();
                    DiscountDetail discountDetailfromDTO=optionalDiscountDetail.get();
                    List<DiscountDetail> room_discount_detail=room.getDiscountDetails();
                    if (!room_discount_detail.contains(discountDetailfromDTO)){
                        error.add("This discount is not valid for this room");
                    }

                    else {
                        booking_discount=discountDetailfromDTO;
                    }
                }
            }
        }

        // Đặt phòng KHÔNG cần tài khoản: có JWT hợp lệ thì gắn vào user đó
        // (như cũ), không có JWT (khách vãng lai) thì bắt buộc đủ 3 field
        // guest* thay vì crash ở optionalUser.get() như code cũ (crash ngay
        // cả khi security filter chain đã permitAll cho POST /bookings, vì
        // .get() trên Optional rỗng ném NoSuchElementException — đã xác nhận
        // thật lúc test).
        String currentEmail = JwtUtils.getCurrentUserLogin().orElse("");
        Optional<User> optionalUser = currentEmail.isBlank()
                ? Optional.empty()
                : this.userRepository.findByEmail(currentEmail);
        boolean isGuest = optionalUser.isEmpty();
        if (isGuest) {
            if (reqCreateBookingDTO.getGuestFullName() == null || reqCreateBookingDTO.getGuestFullName().isBlank()) {
                error.add("Guest full name is required when booking without an account");
            }
            if (reqCreateBookingDTO.getGuestEmail() == null || reqCreateBookingDTO.getGuestEmail().isBlank()) {
                error.add("Guest email is required when booking without an account");
            }
            if (reqCreateBookingDTO.getGuestPhone() == null || reqCreateBookingDTO.getGuestPhone().isBlank()) {
                error.add("Guest phone is required when booking without an account");
            }
        }
        if (!error.isEmpty()){
            throw new NotFound(error);
        }
        Room room=optionalRoom.get();
        Booking booking=new Booking();
        booking.setCheckIn(reqCreateBookingDTO.getCheckIn());
        booking.setCheckOut(reqCreateBookingDTO.getCheckOut());
        booking.setRoom(room);
        if (isGuest) {
            booking.setGuestFullName(reqCreateBookingDTO.getGuestFullName());
            booking.setGuestEmail(reqCreateBookingDTO.getGuestEmail());
            booking.setGuestPhone(reqCreateBookingDTO.getGuestPhone());
        } else {
            booking.setUser(optionalUser.get());
        }
        //logic discount


        booking.setBookingDate(LocalDateTime.now());
        if (booking_discount != null) {
            Discounts discount = booking_discount.getDiscounts();
            BigDecimal amount = room.getPrice();
            BigDecimal discountValue = discount.getDiscountValue();
            BigDecimal discountAmount;
            if (discount.getUnit() == DiscountUnit.PERCENT) {
                discountAmount = amount
                        .multiply(discountValue)
                        .divide(BigDecimal.valueOf(100));
                amount = amount.subtract(discountAmount);

            } else {
                amount = amount.subtract(discountValue);
                discountAmount = discountValue;
                //discountAmountSet = discountValue;
            }
            discountAmount = discountAmount.setScale(2, RoundingMode.HALF_UP);
            amount = amount.setScale(2, RoundingMode.HALF_UP);
            booking.setDiscount(discountAmount);
            booking.setAmount(amount);
        }
        else {
            booking.setDiscount(null);
            booking.setAmount(room.getPrice());

        }
        booking.setExpirationTime(LocalDateTime.now().plusDays(30));
        booking.setPaymentStatus(PaymentStatus.Pending);
        return this.bookingRepository.save(booking);

    }
    public Booking fetch_id(Long id) throws ExceptMessage {
        //need to maintain
        //anyone have permission read booking all can see
        //user if don't have permission can see if id = booking.getuser.getid'
        Optional<Booking> optionalBooking = this.bookingRepository.findById(id);
        Optional<User> optionalUser = this.userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse(""));
        if (optionalBooking.isPresent()) {
            Booking booking = optionalBooking.get();
            User user = optionalUser.get();
            // booking.getUser() null = booking của khách vãng lai (không tài
            // khoản) — chỉ ADMIN xem được qua API này, khách tra bằng
            // GET /bookings/lookup (id + email) thay vì endpoint cần đăng nhập.
            boolean isOwner = booking.getUser() != null && booking.getUser().getId() == user.getId();
            if (isOwner || user.getRole() == RoleEnum.ADMIN) {
                return optionalBooking.get();
            }
        }
        throw new ExceptMessage("This booking is not exist");
    }
    public List<Booking> fetch_all(){
        return this.bookingRepository.findAll();
    }


    public Booking cancel(Long id) throws ExceptMessage{
        Optional<Booking> optionalBooking=this.bookingRepository.findBookingByUser_Authorize(id);

        if (optionalBooking.isPresent()){

            Booking booking=optionalBooking.get();
            if (booking.getPaymentStatus()==PaymentStatus.Cancelled){
                throw new ExceptMessage("This booking is already cancelled");
            }
            if(booking.getPaymentStatus()==PaymentStatus.Completed){
                throw new ExceptMessage("You can't cancel this booking");
            }


            if (this.authorizeUtil.check_role_all("BOOKING_CANCEL_ALL")) {
                booking.setPaymentStatus(PaymentStatus.Cancelled);
            }
            if (authorizeUtil.check_role_all("BOOKING_CANCEL_ROOM")) {
                // "user này có thuộc hotel của phòng đang đặt không" giờ tra
                // qua User.hotel (1 user chỉ thuộc đúng 1 hotel), không còn
                // Hotel.user.
                Long roomHotelId = booking.getRoom().getHotel().getId();
                User caller = this.userRepository.getReferenceById(JwtUtils.getIdUserLogin());
                if (caller.getHotel() != null && caller.getHotel().getId().equals(roomHotelId)) {
                    booking.setPaymentStatus(PaymentStatus.Cancelled);
                    return bookingRepository.save(booking);
                }
                throw new ExceptMessage("You are not authorized to cancel this booking");
            }
            if (this.authorizeUtil.check_role_all("BOOKING_CANCEL_OWN")) {
                User user=this.userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse("")).get();
                // booking.getUser() null = booking khách vãng lai — không thuộc
                // về ai đang đăng nhập được, chỉ ADMIN/chủ hotel huỷ được (2
                // nhánh phía trên), tránh NPE thay vì false dương.
                if (booking.getUser() != null && booking.getUser().getId().equals(user.getId())){
                    booking.setPaymentStatus(PaymentStatus.Cancelled);
                }
                else {
                    throw new ExceptMessage("You are not authorized to cancel this booking");
                }
            }
                return this.bookingRepository.save(booking);
        }
        throw new ExceptMessage("This booking is not exist");
    }
    // Tra cứu công khai — không cần đăng nhập, đúng model "quản lý bằng
    // email, sđt, booking id" (xem GET /bookings/lookup, public).
    public Booking lookup(Long id, String email) throws ExceptMessage {
        return this.bookingRepository.findByIdAndEmail(id, email)
                .orElseThrow(() -> new ExceptMessage("Không tìm thấy booking khớp với email đã nhập"));
    }
    public List<Booking> user_booking() throws ExceptMessage{
        User user=this.userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse("")).get();
        List<Booking> bookingList=user.getBookings();
        return bookingList;

    }
    public List<Booking> getAllByOwner(Long roomId){
        Long userId= JwtUtils.getIdUserLogin();
        if (roomId==null){
            return this.bookingRepository.findAllByOwnerId(userId);
        }
        return this.bookingRepository.findAllByOwnerIdAndRoomId(userId,roomId);
    }
}
