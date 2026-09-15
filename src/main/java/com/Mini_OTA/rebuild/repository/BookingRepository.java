package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Booking;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    // "hotel của user X" giờ tra qua User.hotel (1 user chỉ thuộc đúng 1
    // hotel), không còn Hotel.user (đã xoá, sai bản chất 1-nhiều thật).
    @Query("""
SELECT b FROM Booking b WHERE b.room.hotel.id = (select u.hotel.id from User u where u.id = :ownerId)
""")
    List<Booking> findAllByOwnerId(@Param("ownerId") Long ownerId);
    @Query("select b from Booking b join fetch b.room room join fetch room.hotel hotel where b.id=:id")
    Optional<Booking> findBookingByUser_Authorize(Long id);
    @Query(" SELECT b FROM Booking b WHERE b.room.hotel.id = (select u.hotel.id from User u where u.id = :ownerId) AND b.room.id = :roomId")
    List<Booking> findAllByOwnerIdAndRoomId(@Param("ownerId") Long ownerId,
            @Param("roomId") Long roomId
    );

    @Query("select b from Booking b left join b.user u where b.id = :id and (b.guestEmail = :email or u.email = :email)")
    Optional<Booking> findByIdAndEmail(@Param("id") Long id, @Param("email") String email);

    // Chỉ lấy các booking của room này có GIAO với booking window
    // [minDate, maxDate) — đúng 1 query. Booking nằm hoàn toàn trước minDate
    // hoặc hoàn toàn sau maxDate bị loại ngay ở DB, không kéo về rồi lọc.
    // Điều kiện overlap: checkIn < maxDate AND checkOut > minDate.
    @Query("""
select b from Booking b
where b.room.id = :roomId
  and b.checkIn < :maxDate
  and b.checkOut > :minDate
order by b.checkIn
""")
    List<Booking> findOverlappingByRoom(@Param("roomId") Long roomId,
                                        @Param("minDate") LocalDate minDate,
                                        @Param("maxDate") LocalDate maxDate);

    // POST /api/v1/rooms/unavailable-ranges — 1 query cho nhiều room cùng lúc.
    // checkOut >= :today loại thẳng ở DB các booking đã kết thúc hoàn toàn
    // trong quá khứ (không cần lọc lại ở service).
    @Query("""
select b from Booking b
where b.room.id in :roomIds
  and b.paymentStatus <> com.Mini_OTA.rebuild.util.constant.PaymentStatus.Cancelled
  and b.checkOut >= :today
order by b.room.id, b.checkIn
""")
    List<Booking> findActiveByRoomIdsFromDate(@Param("roomIds") List<Long> roomIds,
                                              @Param("today") LocalDate today);
}
