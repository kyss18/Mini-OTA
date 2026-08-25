package com.Mini_OTA.rebuild.controller.Booking;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.ExceptionMessageArrayList;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqCreateBookingDTO;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqREADHOTELDTO;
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
    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }
    @PostMapping("/bookings")
    //@PreAuthorize("hasAuthority('BOOKING_CREATE')")
    @ResponseBody
    @ApiMessage("Create a booking")
    public ResponseEntity<Booking> create(@Valid @RequestBody ReqCreateBookingDTO reqCreateBookingDTO) throws ExceptionMessageArrayList,Exception {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.bookingService.create(reqCreateBookingDTO));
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
    public List<Booking> getAllByUser() throws Exception{
        return this.bookingService.user_booking();
    }
    @GetMapping("/owner/bookings")
    @PreAuthorize("hasAuthority('BOOKING_READ_HOTEL')")
    @ApiMessage("Get bookings of owner's hotel")
    public List<Booking> getAllByOwner(@Valid @RequestBody ReqREADHOTELDTO readhoteldto) throws Exception {
        return this.bookingService.getAllByOwner(readhoteldto.getRoomId());
    }

    @PatchMapping("/bookings/{id}/cancel")
    @PreAuthorize("hasAnyAuthority(\n" +
            "\n" +
            "        'BOOKING_CANCEL_OWN',\n" +
            "\n" +
            "        'BOOKING_CANCEL_ROOM'\n" +
            "\n" +
            "    )")
    @ResponseBody
    @ApiMessage("User cancel a booking")
    public ResponseEntity<Void> cancelBooking(@PathVariable("id") Long bookingId) throws Exception {
        this.bookingService.cancel(bookingId);
        return ResponseEntity.ok().build();
    }
    @GetMapping("/bookings/{id}")
    @PreAuthorize("hasAnyAuthority('BOOKING_READ_ALL','BOOKING_READ_OWN','BOOKING_READ_HOTEL')")
    @ResponseBody
    @ApiMessage("Get a booking")
    public ResponseEntity<Booking> getBookingById(@PathVariable("id") Long bookingId) throws Exception {
        return ResponseEntity.ok(this.bookingService.fetch_id(bookingId));
    }

}
