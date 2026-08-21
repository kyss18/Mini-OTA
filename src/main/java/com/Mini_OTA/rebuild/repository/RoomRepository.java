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
            "join fetch r.amenities ra where r.id=:id")
    Optional<Room> findDetail(Long id);
    @Query("select distinct r from Room r left join fetch r.discountDetails room_discount left join fetch room_discount.discounts where r.id=:id")
    Optional<Room> findDetailWithDiscount(Long id);
}
