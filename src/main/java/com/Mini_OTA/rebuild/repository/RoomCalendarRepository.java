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

@Repository
public interface RoomCalendarRepository extends JpaRepository<RoomCalendar, RoomCalendarId> {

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

    @Modifying(flushAutomatically = true)
    @Query("delete from RoomCalendar rc where rc.bookingRoom.id in :bookingRoomIds")
    int deleteByBookingRoomIds(@Param("bookingRoomIds") Collection<Long> bookingRoomIds);

    @Modifying(flushAutomatically = true)
    @Query("update RoomCalendar rc set rc.expiresAt = null where rc.bookingRoom.id in :bookingRoomIds")
    int confirmByBookingRoomIds(@Param("bookingRoomIds") Collection<Long> bookingRoomIds);

    @Modifying(flushAutomatically = true)
    @Query("update RoomCalendar rc set rc.expiresAt = :expiresAt where rc.bookingRoom.id in :bookingRoomIds")
    int reopenByBookingRoomIds(@Param("bookingRoomIds") Collection<Long> bookingRoomIds,
                               @Param("expiresAt") LocalDateTime expiresAt);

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

    @Query("""
            select r.roomType.id, rc.id.nightDate, r.status, count(rc) from RoomCalendar rc join rc.room r
            where r.hotel.id = :hotelId
              and rc.id.nightDate between :from and :to
              and (rc.expiresAt is null or rc.expiresAt > :now)
            group by r.roomType.id, rc.id.nightDate, r.status
            """)
    List<Object[]> countHeldNightsByHotel(@Param("hotelId") Long hotelId,
                                          @Param("from") LocalDate from,
                                          @Param("to") LocalDate to,
                                          @Param("now") LocalDateTime now);
}
