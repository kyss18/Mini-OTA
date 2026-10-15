package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.BookingRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface BookingRoomRepository extends JpaRepository<BookingRoom, Long> {

    // Đang có booking Pending/PROCESSING/Completed nào của các room này giao với
    // [checkIn, checkOut) không — dùng khi tạo booking mới để chặn double-book.
    // Booking đã Cancelled không chặn (không nằm trong danh sách status lọc).
    @Query("""
select br from BookingRoom br
join fetch br.booking b
where br.room.id in :roomIds
  and b.paymentStatus in (com.Mini_OTA.rebuild.util.constant.PaymentStatus.Pending, com.Mini_OTA.rebuild.util.constant.PaymentStatus.PROCESSING, com.Mini_OTA.rebuild.util.constant.PaymentStatus.Completed)
  and b.checkIn < :checkOut
  and b.checkOut > :checkIn
""")
    List<BookingRoom> findOverlappingActiveByRoomIds(@Param("roomIds") List<Long> roomIds,
                                                       @Param("checkIn") LocalDate checkIn,
                                                       @Param("checkOut") LocalDate checkOut);

    // POST /api/v1/rooms/unavailable-ranges — booking đang hiệu lực (chưa
    // cancel, chưa kết thúc) của nhiều room cùng lúc, theo từng BookingRoom
    // để giữ đúng roomId khi 1 booking có nhiều room.
    @Query("""
select br from BookingRoom br
join fetch br.booking b
where br.room.id in :roomIds
  and b.paymentStatus <> com.Mini_OTA.rebuild.util.constant.PaymentStatus.Cancelled
  and b.checkOut >= :today
order by br.room.id, b.checkIn
""")
    List<BookingRoom> findActiveByRoomIdsFromDate(@Param("roomIds") List<Long> roomIds,
                                                   @Param("today") LocalDate today);
}
