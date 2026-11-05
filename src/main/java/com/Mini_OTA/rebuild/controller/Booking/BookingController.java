package com.Mini_OTA.rebuild.controller.Booking;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqCreateBookingDTO;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqREADHOTELDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResBookingDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResMyBookingDTO;
import com.Mini_OTA.rebuild.service.BookingCancellationService;
import com.Mini_OTA.rebuild.service.BookingService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class BookingController {
    private final BookingService bookingService;
    private final BookingCancellationService bookingCancellationService;
    public BookingController(BookingService bookingService, BookingCancellationService bookingCancellationService) {
        this.bookingService = bookingService;
        this.bookingCancellationService = bookingCancellationService;
    }
    // Public — đặt phòng không cần tài khoản (xem BookingService.create:
    // có JWT thì gắn user, không thì bắt buộc guestFullName/guestEmail/
    // guestPhone). Filter chain cho POST path này qua ở
    // SecurityConfig (permitAll riêng cho POST, không phải path chung).
    @PostMapping("/bookings")
    @ResponseBody
    @ApiMessage("Create a booking")
    // Header Idempotency-Key bắt buộc (FE sinh UUID mỗi lần bấm "Đặt phòng",
    // retry thì gửi lại đúng key): 201 = booking mới, 200 = trả lại booking
    // cũ của key đó (xem BookingService.create).
    public ResponseEntity<ResBookingDTO> create(@RequestHeader("Idempotency-Key") String idempotencyKey,
                                                @Valid @RequestBody ReqCreateBookingDTO reqCreateBookingDTO) {
        BookingService.CreateResult result = this.bookingService.create(idempotencyKey, reqCreateBookingDTO);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result.booking());
    }
    // Public — tra cứu booking bằng chính booking id + email đã đặt (không
    // cần đăng nhập), đúng model "quản lý bằng email, sđt, booking id".
    @GetMapping("/bookings/lookup")
    @ResponseBody
    @ApiMessage("Look up a booking by id and email")
    public ResponseEntity<ResBookingDTO> lookup(@RequestParam("id") Long id, @RequestParam("email") String email) throws Exception {
        return ResponseEntity.ok(this.bookingService.lookup(id, email));
    }
    @GetMapping("/bookings")
    @PreAuthorize("hasAuthority('BOOKING_READ_ALL')")
    @ResponseBody
    @ApiMessage("Get all bookings")
    public List<Booking> getAll(){

        return this.bookingService.fetch_all();
    }
    //customers see booking themselves
    @GetMapping("bookings/me")
    @PreAuthorize("hasAuthority('BOOKING_READ_OWN')")
    @ResponseBody
    @ApiMessage("Get all bookings of user")
    public List<ResMyBookingDTO> getAllByUser() throws Exception{
        return this.bookingService.user_booking().stream().map(ResMyBookingDTO::from).toList();
    }
    @GetMapping("/owner/bookings")
    @PreAuthorize("hasAuthority('BOOKING_READ_HOTEL')")
    @ApiMessage("Get bookings of owner's hotel")
    public List<Booking> getAllByOwner(@Valid @RequestBody ReqREADHOTELDTO readhoteldto) throws Exception {
        return this.bookingService.getAllByOwner(readhoteldto.getRoomId());
    }

    @PatchMapping("/bookings/{id}/cancel")
    @PreAuthorize("hasAnyAuthority('BOOKING_CANCEL_OWN', 'BOOKING_CANCEL_ROOM', 'BOOKING_CANCEL_ALL')")
    @ResponseBody
    @ApiMessage("User cancel a booking")
    public ResponseEntity<Void> cancelBooking(@PathVariable("id") Long bookingId) {
        this.bookingCancellationService.cancel(bookingId);
        return ResponseEntity.ok().build();
    }
    @GetMapping("/bookings/{id}")
    @PreAuthorize("hasAnyAuthority('BOOKING_READ_ALL','BOOKING_READ_OWN','BOOKING_READ_HOTEL')")
    @ResponseBody
    @ApiMessage("Get a booking")
    public ResponseEntity<ResBookingDTO> getBookingById(@PathVariable("id") Long bookingId) throws Exception {
        return ResponseEntity.ok(this.bookingService.fetchDetail(bookingId));
    }

}
