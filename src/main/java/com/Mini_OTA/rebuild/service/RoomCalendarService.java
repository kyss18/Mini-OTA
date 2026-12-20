package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.BookingRoom;
import com.Mini_OTA.rebuild.domain.RoomCalendar;
import com.Mini_OTA.rebuild.domain.RoomCalendarId;
import com.Mini_OTA.rebuild.repository.RoomCalendarRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

// Room calendar (docs/modules/Booking/RoomCalendar.md section 2). Write methods
// join the caller's transaction (REQUIRED).
//
// Lock order (MySQL REPEATABLE READ, avoids deadlocks): booking row (when the
// caller already holds it) -> rooms (RoomRepository.findAllByIdForUpdate, ordered
// by id, same as BookingService.createLocked) -> room_calendar rows. confirm /
// reopen / release lock the booking's rooms themselves, so every caller follows it.
// No DML here uses a subquery: those would be locking reads on booking_rooms /
// bookings taken outside that order.
@Service
public class RoomCalendarService {
    private final RoomCalendarRepository roomCalendarRepository;
    private final RoomRepository roomRepository;

    public RoomCalendarService(RoomCalendarRepository roomCalendarRepository, RoomRepository roomRepository) {
        this.roomCalendarRepository = roomCalendarRepository;
        this.roomRepository = roomRepository;
    }

    // One row per room x night in [checkIn, checkOut), in (room_id, night_date)
    // order. Pending holds until expirationTime; any other status holds firmly.
    // Caller (createLocked) already holds the room locks.
    @Transactional
    public void hold(Booking booking) {
        LocalDateTime expiresAt = booking.getPaymentStatus() == PaymentStatus.Pending
                ? booking.getExpirationTime()
                : null;
        List<BookingRoom> bookingRooms = new ArrayList<>(booking.getBookingRooms());
        bookingRooms.sort(Comparator.comparing(br -> br.getRoom().getId()));
        List<RoomCalendar> rows = new ArrayList<>();
        for (BookingRoom bookingRoom : bookingRooms) {
            for (LocalDate night = booking.getCheckIn(); night.isBefore(booking.getCheckOut()); night = night.plusDays(1)) {
                RoomCalendar row = new RoomCalendar();
                row.setId(new RoomCalendarId(bookingRoom.getRoom().getId(), night));
                row.setRoom(bookingRoom.getRoom());
                row.setBookingRoom(bookingRoom);
                row.setExpiresAt(expiresAt);
                rows.add(row);
            }
        }
        this.roomCalendarRepository.saveAllAndFlush(rows);
    }

    @Transactional
    public void release(Booking booking) {
        List<Long> bookingRoomIds = lockRoomsOf(booking);
        if (!bookingRoomIds.isEmpty()) {
            this.roomCalendarRepository.deleteByBookingRoomIds(bookingRoomIds);
        }
    }

    // true = every night of every room is still there (now held firmly);
    // false = some night was reclaimed by another booking.
    @Transactional
    public boolean confirm(Booking booking) {
        List<Long> bookingRoomIds = lockRoomsOf(booking);
        int updated = bookingRoomIds.isEmpty() ? 0 : this.roomCalendarRepository.confirmByBookingRoomIds(bookingRoomIds);
        return updated == expectedRows(booking);
    }

    @Transactional
    public void reopen(Booking booking) {
        List<Long> bookingRoomIds = lockRoomsOf(booking);
        if (!bookingRoomIds.isEmpty()) {
            this.roomCalendarRepository.reopenByBookingRoomIds(bookingRoomIds, booking.getExpirationTime());
        }
    }

    // Two steps, no locking subquery: a plain SELECT finds the expired rows, then
    // each one is deleted by primary key. Safe because the caller (createLocked)
    // already holds the locks of these rooms. Returns the number of rows deleted.
    @Transactional
    public int reclaimExpired(Collection<Long> roomIds, LocalDate checkIn, LocalDate checkOut, LocalDateTime now) {
        if (roomIds == null || roomIds.isEmpty()) {
            return 0;
        }
        int deleted = 0;
        for (RoomCalendarId id : this.roomCalendarRepository.findExpiredIds(roomIds, checkIn, checkOut, now)) {
            deleted += this.roomCalendarRepository.deleteExpiredById(id.getRoomId(), id.getNightDate(), now);
        }
        return deleted;
    }

    public List<RoomCalendar> findActive(Collection<Long> roomIds, LocalDate from, LocalDate to, LocalDateTime now) {
        if (roomIds == null || roomIds.isEmpty()) {
            return new ArrayList<>();
        }
        return this.roomCalendarRepository.findActive(roomIds, from, to, now);
    }

    // Locks the booking's rooms (ordered by id, like createLocked) and returns
    // its booking_room ids, collected in Java.
    private List<Long> lockRoomsOf(Booking booking) {
        List<Long> bookingRoomIds = new ArrayList<>();
        TreeSet<Long> roomIds = new TreeSet<>();
        if (booking.getBookingRooms() != null) {
            for (BookingRoom bookingRoom : booking.getBookingRooms()) {
                bookingRoomIds.add(bookingRoom.getId());
                roomIds.add(bookingRoom.getRoom().getId());
            }
        }
        if (!roomIds.isEmpty()) {
            this.roomRepository.findAllByIdForUpdate(new ArrayList<>(roomIds));
        }
        return bookingRoomIds;
    }

    private long expectedRows(Booking booking) {
        if (booking.getBookingRooms() == null || booking.getCheckIn() == null || booking.getCheckOut() == null) {
            return 0;
        }
        return booking.getBookingRooms().size() * ChronoUnit.DAYS.between(booking.getCheckIn(), booking.getCheckOut());
    }
}
