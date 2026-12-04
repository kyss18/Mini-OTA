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

    // Loại phòng của 1 hotel, cũ trước mới sau.
    List<RoomType> findByHotelIdOrderByIdAsc(Long hotelId);

    // Chặn truy cập chéo hotel: RoomType của hotel khác -> rỗng -> 404.
    Optional<RoomType> findByIdAndHotelId(Long id, Long hotelId);

    // Tên loại phòng duy nhất trong 1 hotel (không phân biệt hoa thường).
    boolean existsByHotelIdAndNameIgnoreCase(Long hotelId, String name);

    boolean existsByHotelIdAndNameIgnoreCaseAndIdNot(Long hotelId, String name, Long id);

    // Hotel.averagePrice = AVG(RoomType.price). JPQL AVG() luôn trả Double,
    // null nếu hotel chưa có RoomType nào.
    @Query("select avg(rt.price) from RoomType rt where rt.hotel.id = :hotelId")
    Double avgPriceByHotel(@Param("hotelId") Long hotelId);

    // Đổ sẵn amenities/images theo lô id (mỗi query 1 collection) để map DTO
    // không N+1. Gọi trong @Transactional để init đúng instance đang managed.
    @Query("select distinct rt from RoomType rt left join fetch rt.amenities where rt.id in :ids")
    List<RoomType> fetchAmenities(@Param("ids") Collection<Long> ids);

    @Query("select distinct rt from RoomType rt left join fetch rt.images where rt.id in :ids")
    List<RoomType> fetchImages(@Param("ids") Collection<Long> ids);

    // Số booking (mọi trạng thái) đang tham chiếu tới phòng của loại phòng này
    // — RoomTypeService.delete chặn 409 nếu > 0.
    @Query("select count(br) from BookingRoom br where br.room.roomType.id = :roomTypeId")
    long countBookingsByRoomTypeId(@Param("roomTypeId") Long roomTypeId);
}
