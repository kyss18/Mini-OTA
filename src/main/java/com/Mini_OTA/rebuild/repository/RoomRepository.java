package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long>, JpaSpecificationExecutor<Room> {
    @Query("select distinct r from Room r left " +
            "join fetch r.amenities where r.id=:id")
    Optional<Room> findAmenities(Long id);

}
