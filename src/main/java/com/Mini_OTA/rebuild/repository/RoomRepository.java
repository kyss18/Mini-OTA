package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long>, JpaSpecificationExecutor<Room> {

    List<Room> findByHotel_Id(Long hotelId);

    // Khoá các room (SELECT ... FOR UPDATE) khi tạo booking — 2 request đặt
    // chung room phải xếp hàng, check overlap + insert không bị chen ngang.
    // order by id: mọi request khoá theo cùng thứ tự -> không deadlock.
    // Chỉ gọi trong transaction (BookingService.create).
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.id in :ids order by r.id")
    List<Room> findAllByIdForUpdate(@Param("ids") List<Long> ids);

    @Query("select distinct r from Room r left " +
            "join fetch r.amenities ra join fetch r.hotel hotel where r.id=:id")
    Optional<Room> findDetail(Long id);
    @Query("select distinct r from Room r left join fetch r.discountDetails room_discount left join fetch room_discount.discounts where r.id=:id")
    Optional<Room> findDetailWithDiscount(Long id);

    @Query("select r from Room r join fetch r.hotel hotel where hotel.id = (select u.hotel.id from User u where u.id = :id)")
    List<Room> findAllRoomByUser(Long id);

    @Query("select r from Room r join fetch r.hotel hotel where r.id = :room_id and hotel.id = (select u.hotel.id from User u where u.id = :user_id)")
    Optional<Room> findRoomByUser_Authorize(Long user_id,Long room_id);


    // Trang phòng của 1 hotel — dùng cho GET /api/v1/hotel/{id_hotel}/rooms.
    // Lọc thẳng theo khoá ngoại hotel_id, không join/load entity Hotel.
    @Query("select r from Room r where r.hotel.id = :hotelId")
    Page<Room> findRoomsByHotelId(@Param("hotelId") Long hotelId, Pageable pageable);

    // Đổ sẵn các quan hệ của Room theo lô id để tránh N+1 khi map cả trang.
    // Mỗi query fetch tối đa 1 collection -> không dính MultipleBagFetchException;
    // các query chạy chung 1 persistence context (@Transactional ở service) nên
    // cùng khởi tạo collection trên đúng các Room instance đang managed.
    @Query("select distinct r from Room r left join fetch r.amenities left join fetch r.roomType where r.id in :ids")
    List<Room> fetchAmenitiesAndType(@Param("ids") List<Long> ids);

    @Query("select distinct r from Room r left join fetch r.discountDetails where r.id in :ids")
    List<Room> fetchDiscountDetails(@Param("ids") List<Long> ids);

    @Query("select distinct r from Room r left join fetch r.images where r.id in :ids")
    List<Room> fetchImages(@Param("ids") List<Long> ids);
    @Query("select distinct r from Room r left join fetch r.views where r.id in :ids")
    List<Room> fetchViews(@Param("ids") List<Long> ids);
  // Dùng cho RoomService.recalculateAveragePrice (Hotel.averagePrice) —
    // JPQL AVG() luôn trả Double bất kể kiểu cột gốc (BigDecimal), null nếu
    // hotel này chưa có room nào.
    @Query("select avg(r.price) from Room r where r.hotel.id = :hotelId")
    Double findAveragePriceByHotelId(@Param("hotelId") Long hotelId);
}
