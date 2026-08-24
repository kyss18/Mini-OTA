package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long>, JpaSpecificationExecutor<Room> {
    @Query("select distinct r from Room r left " +
            "join fetch r.amenities ra join fetch r.hotel hotel join fetch hotel.user user  where r.id=:id")
    Optional<Room> findDetail(Long id);
    @Query("select distinct r from Room r left join fetch r.discountDetails room_discount left join fetch room_discount.discounts where r.id=:id")
    Optional<Room> findDetailWithDiscount(Long id);

    @Query("select r from Room r join fetch r.hotel hotel join fetch hotel.user user where user.id=:id ")
    List<Room> findAllRoomByUser(Long id);

    @Query("select r from Room r join fetch r.hotel hotel join fetch hotel.user user where user.id=:user_id and r.id=:room_id ")
    Optional<Room> findRoomByUser_Authorize(Long user_id,Long room_id);
}
