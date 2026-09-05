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
}
