package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long>, JpaSpecificationExecutor<Room> {

    @Query("select distinct r from Room r left " +
            "join fetch r.amenities ra join fetch r.hotel hotel where r.id=:id")
    Optional<Room> findDetail(Long id);
    @Query("select distinct r from Room r left join fetch r.discountDetails room_discount left join fetch room_discount.discounts where r.id=:id")
    Optional<Room> findDetailWithDiscount(Long id);

    @Query("select r from Room r join fetch r.hotel hotel where hotel.id = (select u.hotel.id from User u where u.id = :id)")
    List<Room> findAllRoomByUser(Long id);

    @Query("select r from Room r join fetch r.hotel hotel where r.id = :room_id and hotel.id = (select u.hotel.id from User u where u.id = :user_id)")
    Optional<Room> findRoomByUser_Authorize(Long user_id,Long room_id);

    // Dùng cho RoomService.recalculateAveragePrice (Hotel.averagePrice) —
    // JPQL AVG() luôn trả Double bất kể kiểu cột gốc (BigDecimal), null nếu
    // hotel này chưa có room nào.
    @Query("select avg(r.price) from Room r where r.hotel.id = :hotelId")
    Double findAveragePriceByHotelId(@Param("hotelId") Long hotelId);
}
