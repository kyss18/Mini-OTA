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
}
