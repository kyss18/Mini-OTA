package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Booking;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    @Query("""
SELECT b FROM Booking b WHERE b.room.hotel.user.id = :ownerId
""")
    List<Booking> findAllByOwnerId(@Param("ownerId") Long ownerId);
    @Query("select b from Booking b join fetch b.room room join fetch room.hotel hotel join fetch hotel.user user where b.id=:id")
    Optional<Booking> findBookingByUser_Authorize(Long id);
    @Query(" SELECT b FROM Booking b WHERE b.room.hotel.user.id = :ownerId AND b.room.id = :roomId")
    List<Booking> findAllByOwnerIdAndRoomId(@Param("ownerId") Long ownerId,
            @Param("roomId") Long roomId
    );

    // Tra cứu công khai không cần đăng nhập (booking id + email) — khớp cả
    // booking khách vãng lai (guestEmail) lẫn booking của tài khoản thật
    // (user.email), đúng mô hình "quản lý chủ yếu bằng email + booking id".
    // PHẢI dùng "left join b.user u" tường minh — "b.user.email" (implicit
    // join) bị Hibernate dịch thành INNER JOIN, loại thẳng mọi booking khách
    // vãng lai (user null) ra khỏi kết quả dù OR guestEmail khớp, kể cả khi
    // chỉ tham chiếu bên trong nhánh OR (đã tự tay dính bug này, xác nhận
    // qua test thật: tra đúng id+email vẫn báo "không tìm thấy").
    @Query("select b from Booking b left join b.user u where b.id = :id and (b.guestEmail = :email or u.email = :email)")
    Optional<Booking> findByIdAndEmail(@Param("id") Long id, @Param("email") String email);
}
