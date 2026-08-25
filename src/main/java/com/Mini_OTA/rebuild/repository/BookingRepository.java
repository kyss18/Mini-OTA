package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Booking;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    @Query("""
SELECT b FROM Booking b WHERE b.room.hotel.user.id = :ownerId
""")
    List<Booking> findAllByOwnerId(@Param("ownerId") Long ownerId);

    @Query(" SELECT b FROM Booking b WHERE b.room.hotel.user.id = :ownerId AND b.room.id = :roomId")
    List<Booking> findAllByOwnerIdAndRoomId(@Param("ownerId") Long ownerId,
            @Param("roomId") Long roomId
    );
}
