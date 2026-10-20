package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.BookingRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface BookingRoomRepository extends JpaRepository<BookingRoom, Long> {

    // Đang có booking PROCESSING/Completed, hoặc Pending CHƯA hết hạn, nào của
    // các room này giao với [checkIn, checkOut) không — dùng khi tạo booking
    // mới để chặn double-book. Cancelled và Pending đã hết hạn (cron chưa kịp
    // huỷ) không chặn (docs/modules/Booking/Idempotency.md).
    @Query("""
select br from BookingRoom br
join fetch br.booking b
where br.room.id in :roomIds
  and (
      b.paymentStatus in (com.Mini_OTA.rebuild.util.constant.PaymentStatus.PROCESSING, com.Mini_OTA.rebuild.util.constant.PaymentStatus.Completed)
      or (b.paymentStatus = com.Mini_OTA.rebuild.util.constant.PaymentStatus.Pending and b.expirationTime > :now)
  )
  and b.checkIn < :checkOut
  and b.checkOut > :checkIn
""")
    List<BookingRoom> findOverlappingActiveByRoomIds(@Param("roomIds") List<Long> roomIds,
                                                       @Param("checkIn") LocalDate checkIn,
                                                       @Param("checkOut") LocalDate checkOut,
                                                       @Param("now") LocalDateTime now);

    // POST /api/v1/rooms/unavailable-ranges — booking còn giữ phòng (cùng quy
    // tắc với findOverlappingActiveByRoomIds), chưa kết thúc, của nhiều room
    // cùng lúc, theo từng BookingRoom để giữ đúng roomId khi 1 booking có nhiều room.
    @Query("""
select br from BookingRoom br
join fetch br.booking b
where br.room.id in :roomIds
  and (
      b.paymentStatus in (com.Mini_OTA.rebuild.util.constant.PaymentStatus.PROCESSING, com.Mini_OTA.rebuild.util.constant.PaymentStatus.Completed)
      or (b.paymentStatus = com.Mini_OTA.rebuild.util.constant.PaymentStatus.Pending and b.expirationTime > :now)
  )
  and b.checkOut >= :today
order by br.room.id, b.checkIn
""")
    List<BookingRoom> findActiveByRoomIdsFromDate(@Param("roomIds") List<Long> roomIds,
                                                   @Param("today") LocalDate today,
                                                   @Param("now") LocalDateTime now);
}
