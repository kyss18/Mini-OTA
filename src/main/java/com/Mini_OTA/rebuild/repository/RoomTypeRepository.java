package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoomTypeRepository extends JpaRepository<RoomType, Long>, JpaSpecificationExecutor<RoomType> {
    List<RoomType> findByHotel_IdOrderByIdAsc(Long hotelId);

    boolean existsByHotel_IdAndRoomTypeNameIgnoreCase(Long hotelId, String roomTypeName);

    boolean existsByHotel_IdAndRoomTypeNameIgnoreCaseAndIdNot(Long hotelId, String roomTypeName, Long id);

    // Đổ sẵn tiện nghi / hướng nhìn theo lô id (mỗi query 1 collection -> không
    // MultipleBagFetchException). Phải chạy trong cùng transaction với nơi gọi.
    @Query("select distinct rt from RoomType rt left join fetch rt.amenities where rt.id in :ids")
    List<RoomType> fetchAmenities(@Param("ids") List<Long> ids);

    @Query("select distinct rt from RoomType rt left join fetch rt.views where rt.id in :ids")
    List<RoomType> fetchViews(@Param("ids") List<Long> ids);
}
