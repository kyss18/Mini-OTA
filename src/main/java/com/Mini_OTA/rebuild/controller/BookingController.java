package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqCreateBookingDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResBookingDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResManagerBookingDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResMyBookingDTO;
import com.Mini_OTA.rebuild.service.BookingCancellationService;
import com.Mini_OTA.rebuild.service.BookingService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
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
    @PostMapping("/bookings")
    @ResponseBody
    @ApiMessage("Create a booking")
    public ResponseEntity<ResBookingDTO> create(@RequestHeader("Idempotency-Key") String idempotencyKey,
                                                @Valid @RequestBody ReqCreateBookingDTO reqCreateBookingDTO) {
        BookingService.CreateResult result = this.bookingService.create(idempotencyKey, reqCreateBookingDTO);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result.booking());
    }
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
    @GetMapping("bookings/me")
    @PreAuthorize("hasAuthority('BOOKING_READ_OWN')")
    @ResponseBody
    @ApiMessage("Get all bookings of user")
    public List<ResMyBookingDTO> getAllByUser() throws Exception{
        return this.bookingService.user_booking().stream().map(ResMyBookingDTO::from).toList();
    }

    @GetMapping("/manager/bookings")
    @PreAuthorize("hasAuthority('BOOKING_READ_HOTEL')")
    @ApiMessage("Get bookings of my hotel")
    public ResponseEntity<List<ResManagerBookingDTO>> getManagerBookings(
            @RequestParam(value = "roomId", required = false) Long roomId,
            @RequestParam(value = "paymentStatus", required = false) PaymentStatus paymentStatus) {
        return ResponseEntity.ok(this.bookingService.getManagerBookings(roomId, paymentStatus));
    }

    @PatchMapping("/manager/bookings/{id}/cancel")
    @PreAuthorize("hasAuthority('BOOKING_CANCEL_ROOM')")
    @ApiMessage("Cancel a booking of my hotel")
    public ResponseEntity<Void> cancelManagerBooking(@PathVariable("id") Long bookingId) {
        this.bookingCancellationService.cancelForManagedHotel(bookingId);
        return ResponseEntity.ok().build();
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
