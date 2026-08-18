package com.Mini_OTA.rebuild.controller.Booking;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.ExceptionMessageArrayList;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqCreateBookingDTO;
import com.Mini_OTA.rebuild.service.BookingService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class BookingController {
    private final BookingService bookingService;
    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }
    @PostMapping("/bookings")
    @ResponseBody
    @ApiMessage("Create a booking")
    public ResponseEntity<Booking> create(@Valid @RequestBody ReqCreateBookingDTO reqCreateBookingDTO) throws ExceptionMessageArrayList,Exception {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.bookingService.create(reqCreateBookingDTO));
    }
    @GetMapping("/bookings")
    @ResponseBody
    @ApiMessage("Get all bookings")
    public List<Booking> getAll(){

        return this.bookingService.fetch_all();
    }
    @GetMapping("bookings/me")
    @ResponseBody
    @ApiMessage("Get all bookings of user")
    public List<Booking> getAllByUser() throws Exception{
        return this.bookingService.user_booking();
    }
    @PatchMapping("/bookings/{id}/cancel")
    @ResponseBody
    @ApiMessage("User cancel a booking")
    public ResponseEntity<Void> cancelBooking(@PathVariable("id") Long bookingId) throws Exception {
        this.bookingService.cancel(bookingId);
        return ResponseEntity.ok().build();
    }
    @GetMapping("/bookings/{id}")
    @ResponseBody
    @ApiMessage("Get a booking")
    public ResponseEntity<Booking> getBookingById(@PathVariable("id") Long bookingId) throws Exception {
        return ResponseEntity.ok(this.bookingService.fetch_id(bookingId));
    }

}
