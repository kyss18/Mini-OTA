package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoomTypeRepository extends JpaRepository<RoomType, Long>, JpaSpecificationExecutor<RoomType> {

    List<RoomType> findByHotelIdOrderByIdAsc(Long hotelId);

    Optional<RoomType> findByIdAndHotelId(Long id, Long hotelId);

    boolean existsByHotelIdAndNameIgnoreCase(Long hotelId, String name);

    boolean existsByHotelIdAndNameIgnoreCaseAndIdNot(Long hotelId, String name, Long id);

    @Query("select distinct rt from RoomType rt left join fetch rt.amenities where rt.id in :ids")
    List<RoomType> fetchAmenities(@Param("ids") Collection<Long> ids);

    @Query("select avg(rt.price) from RoomType rt where rt.hotel.id = :hotelId")
    Double avgPriceByHotel(@Param("hotelId") Long hotelId);

    @Query("select count(br) from BookingRoom br where br.room.roomType.id = :roomTypeId")
    long countBookingsByRoomTypeId(@Param("roomTypeId") Long roomTypeId);

    @Query(value = "SELECT COUNT(*) FROM discount_room_types WHERE room_type_id = :roomTypeId FOR UPDATE", nativeQuery = true)
    long countDiscountsByRoomTypeIdForUpdate(@Param("roomTypeId") Long roomTypeId);
}
