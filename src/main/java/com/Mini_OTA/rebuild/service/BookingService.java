package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.config.CustomUserDetailloading;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqCreateBookingDTO;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.DiscountRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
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

    public BookingService(BookingRepository bookingRepository,
                          RoomRepository roomRepository, UserRepository userRepository,DiscountRepository discountRepository) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.discountRepository = discountRepository;
    }
    public Booking create(ReqCreateBookingDTO reqCreateBookingDTO) throws ExceptionMessageArrayList,ExceptMessage{
        Optional<Room> optionalRoom=this.roomRepository.findById(reqCreateBookingDTO.getRoomId());
        List<String> error=new ArrayList<>();
        Discounts discount=null;
        if (optionalRoom.isEmpty()){
            error.add("Room not found");
        }
        else {
            if (reqCreateBookingDTO.getDiscountId() != null) {
                Optional<Discounts> optionalDiscounts = this.discountRepository.findById(reqCreateBookingDTO.getDiscountId());
                if (optionalDiscounts.isEmpty()) {
                    error.add("Discount not found");
                } else {
                    Discounts discountDTO = optionalDiscounts.get();
//                    List<Discounts> discounts = optionalRoom.get().getDiscounts();
//                    if (!discounts.contains(discountDTO)) {
//                        error.add("Discount not found in this room");
//                    } else {
//                        discount = discountDTO;
//                    }
                }
            }
        }

        if (!error.isEmpty()){
            throw new ExceptionMessageArrayList(error);
        }
        Room room=optionalRoom.get();
        Booking booking=new Booking();
        booking.setCheckIn(reqCreateBookingDTO.getCheckIn());
        booking.setCheckOut(reqCreateBookingDTO.getCheckOut());
        booking.setRoom(room);
        //security context
        Optional<User> optionalUser = this.userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse(""));
        booking.setUser(optionalUser.get());
        //logic discount


        booking.setBookingDate(LocalDateTime.now());
        if (discount != null) {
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

        Optional<Booking> optionalBooking = this.bookingRepository.findById(id);
        Optional<User> optionalUser = this.userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse(""));
        if (optionalBooking.isPresent()) {
            Booking booking = optionalBooking.get();
            User user = optionalUser.get();
            if (booking.getUser().getId() == user.getId() || user.getRole() == RoleEnum.ADMIN) {
                return optionalBooking.get();
            }
        }
        throw new ExceptMessage("This booking is not exist");
    }
    public List<Booking> fetch_all(){
        return this.bookingRepository.findAll();
    }
    public Booking cancel(Long id) throws ExceptMessage{
        Optional<Booking> optionalBooking=this.bookingRepository.findById(id);
        Optional<User> optionalUser = this.userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse(""));
        if (optionalBooking.isPresent()){
            Booking booking=optionalBooking.get();
            User user=optionalUser.get();
            if (user.getRole()== RoleEnum.ADMIN|| booking.getUser().getId()==user.getId()){
                if (booking.getPaymentStatus()==PaymentStatus.Cancelled){
                    throw new ExceptMessage("This booking is already cancelled");
                }
                if(booking.getPaymentStatus()==PaymentStatus.Completed){
                    throw new ExceptMessage("You can't cancel this booking");
                }
                booking.setPaymentStatus(PaymentStatus.Cancelled);
                return this.bookingRepository.save(booking);
            }
        }
        throw new ExceptMessage("This booking is not exist");
    }
    public List<Booking> user_booking() throws ExceptMessage{
        User user=this.userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse("")).get();
        List<Booking> bookingList=user.getBookings();
        return bookingList;

    }
}
