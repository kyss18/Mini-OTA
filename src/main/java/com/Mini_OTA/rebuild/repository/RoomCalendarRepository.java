package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.RoomCalendar;
import com.Mini_OTA.rebuild.domain.RoomCalendarId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

// docs/modules/Booking/RoomCalendar.md section 2. @Modifying methods run in the
// caller's transaction (RoomCalendarService). No clearAutomatically, so the
// booking the caller is modifying is not detached.
@Repository
public interface RoomCalendarRepository extends JpaRepository<RoomCalendar, RoomCalendarId> {

    // Active nights of the rooms in [from, to).
    @Query("""
            select rc from RoomCalendar rc
            where rc.id.roomId in :roomIds
              and rc.id.nightDate >= :from
              and rc.id.nightDate < :to
              and (rc.expiresAt is null or rc.expiresAt > :now)
            order by rc.id.roomId, rc.id.nightDate
            """)
    List<RoomCalendar> findActive(@Param("roomIds") Collection<Long> roomIds,
                                  @Param("from") LocalDate from,
                                  @Param("to") LocalDate to,
                                  @Param("now") LocalDateTime now);

    // The DML below never uses a subquery or a range predicate on another table:
    // inside an UPDATE/DELETE a subquery is a LOCKING read (shared locks across
    // booking_rooms / bookings) and deadlocks with concurrent booking inserts.
    // Callers pass the booking's booking_room ids collected in Java.

    // Release every night of the given booking rooms.
    @Modifying(flushAutomatically = true)
    @Query("delete from RoomCalendar rc where rc.bookingRoom.id in :bookingRoomIds")
    int deleteByBookingRoomIds(@Param("bookingRoomIds") Collection<Long> bookingRoomIds);

    // Firm hold (expires_at = NULL). Returns the matched row count (a current
    // read): rows already reclaimed by another booking are not counted.
    @Modifying(flushAutomatically = true)
    @Query("update RoomCalendar rc set rc.expiresAt = null where rc.bookingRoom.id in :bookingRoomIds")
    int confirmByBookingRoomIds(@Param("bookingRoomIds") Collection<Long> bookingRoomIds);

    // Back to a temporary hold until expiresAt.
    @Modifying(flushAutomatically = true)
    @Query("update RoomCalendar rc set rc.expiresAt = :expiresAt where rc.bookingRoom.id in :bookingRoomIds")
    int reopenByBookingRoomIds(@Param("bookingRoomIds") Collection<Long> bookingRoomIds,
                               @Param("expiresAt") LocalDateTime expiresAt);

    // Reclaim step 1 (plain, non-locking SELECT): expired temporary holds in
    // [checkIn, checkOut) of the rooms whose booking has no Stripe intent
    // (bookings with an intent are left to BookingExpirationService).
    @Query("""
            select rc.id from RoomCalendar rc join rc.bookingRoom br join br.booking b
            where rc.id.roomId in :roomIds
              and rc.id.nightDate >= :checkIn
              and rc.id.nightDate < :checkOut
              and rc.expiresAt is not null
              and rc.expiresAt <= :now
              and b.stripePaymentId is null
            """)
    List<RoomCalendarId> findExpiredIds(@Param("roomIds") Collection<Long> roomIds,
                                        @Param("checkIn") LocalDate checkIn,
                                        @Param("checkOut") LocalDate checkOut,
                                        @Param("now") LocalDateTime now);

    // Reclaim step 2: delete one row by primary key. The expiry check is repeated
    // as a guard on that single row (no range scan, only the PK record is locked).
    @Modifying(flushAutomatically = true)
    @Query("""
            delete from RoomCalendar rc
            where rc.id.roomId = :roomId
              and rc.id.nightDate = :nightDate
              and rc.expiresAt is not null
              and rc.expiresAt <= :now
            """)
    int deleteExpiredById(@Param("roomId") Long roomId,
                          @Param("nightDate") LocalDate nightDate,
                          @Param("now") LocalDateTime now);
}
