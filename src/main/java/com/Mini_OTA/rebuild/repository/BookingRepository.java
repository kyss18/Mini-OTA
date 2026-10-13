package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    // "hotel của user X" giờ tra qua User.hotel (1 user chỉ thuộc đúng 1
    // hotel), không còn Hotel.user (đã xoá, sai bản chất 1-nhiều thật).
    // 1 booking có thể có nhiều BookingRoom -> distinct để khỏi trùng dòng.
    @Query("""
select distinct b from Booking b join b.bookingRooms br
where br.room.hotel.id = (select u.hotel.id from User u where u.id = :ownerId)
""")
    List<Booking> findAllByOwnerId(@Param("ownerId") Long ownerId);

    @Query("""
select distinct b from Booking b
join fetch b.bookingRooms br
join fetch br.room room
join fetch room.hotel hotel
where b.id = :id
""")
    Optional<Booking> findBookingByUser_Authorize(Long id);

    @Query("""
select distinct b from Booking b join b.bookingRooms br
where br.room.hotel.id = (select u.hotel.id from User u where u.id = :ownerId)
  and br.room.id = :roomId
""")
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
select distinct b from Booking b join b.bookingRooms br
where br.room.id = :roomId
  and b.checkIn < :maxDate
  and b.checkOut > :minDate
order by b.checkIn
""")
    List<Booking> findOverlappingByRoom(@Param("roomId") Long roomId,
                                        @Param("minDate") LocalDate minDate,
                                        @Param("maxDate") LocalDate maxDate);
    // Cho cron huỷ booking hết hạn — dùng đúng index idx_payment_status_expires.
    List<Booking> findByPaymentStatusAndExpirationTimeBefore(PaymentStatus paymentStatus, LocalDateTime now);
}
