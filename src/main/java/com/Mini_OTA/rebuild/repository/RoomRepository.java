package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.View;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long>, JpaSpecificationExecutor<Room> {

    List<Room> findByHotel_Id(Long hotelId);

    List<Room> findByRoomTypeId(Long roomTypeId);

    // Chặn truy cập chéo hotel: phòng của hotel khác -> rỗng -> 404.
    Optional<Room> findByIdAndHotelId(Long id, Long hotelId);

    // Số phòng duy nhất trong 1 hotel.
    boolean existsByHotelIdAndRoomNumber(Long hotelId, String roomNumber);

    boolean existsByHotelIdAndRoomNumberAndIdNot(Long hotelId, String roomNumber, Long id);

    // Bulk create: các số phòng trong danh sách đã tồn tại ở hotel (1 query).
    @Query("select r.roomNumber from Room r where r.hotel.id = :hotelId and r.roomNumber in :numbers")
    List<String> findExistingRoomNumbers(@Param("hotelId") Long hotelId, @Param("numbers") Collection<String> numbers);

    long countByRoomTypeId(Long roomTypeId);

    // Khoá các room (SELECT ... FOR UPDATE) khi tạo booking — 2 request đặt
    // chung room phải xếp hàng, check overlap + insert không bị chen ngang.
    // order by id: mọi request khoá theo cùng thứ tự -> không deadlock.
    // Chỉ gọi trong transaction (BookingService.create). Không join fetch
    // roomType: FOR UPDATE sẽ khoá luôn dòng room_types, các booking khác loại
    // phòng đó phải chờ nhau vô ích — giá đọc lazy trong cùng transaction.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.id in :ids order by r.id")
    List<Room> findAllByIdForUpdate(@Param("ids") List<Long> ids);

    @Query("select r from Room r join fetch r.hotel hotel join fetch r.roomType where r.id=:id")
    Optional<Room> findDetail(@Param("id") Long id);

    @Query("select r from Room r join fetch r.hotel hotel join fetch r.roomType where hotel.id = (select u.hotel.id from User u where u.id = :id) order by r.id")
    List<Room> findAllRoomByUser(@Param("id") Long id);

    @Query("select r from Room r join fetch r.hotel hotel where r.id = :room_id and hotel.id = (select u.hotel.id from User u where u.id = :user_id)")
    Optional<Room> findRoomByUser_Authorize(Long user_id,Long room_id);

    // Trang phòng của 1 hotel — dùng cho GET /api/v1/hotel/{id_hotel}/rooms.
    // Lọc thẳng theo khoá ngoại hotel_id, không join/load entity Hotel.
    @Query("select r from Room r where r.hotel.id = :hotelId")
    Page<Room> findRoomsByHotelId(@Param("hotelId") Long hotelId, Pageable pageable);

    // Đổ sẵn quan hệ của Room theo lô id để tránh N+1 khi map cả trang. Mỗi
    // query fetch tối đa 1 collection; chạy chung 1 persistence context
    // (@Transactional ở service) nên khởi tạo đúng các Room instance đang managed.
    @Query("select distinct r from Room r left join fetch r.roomType where r.id in :ids")
    List<Room> fetchRoomType(@Param("ids") Collection<Long> ids);

    @Query("select distinct r from Room r left join fetch r.views where r.id in :ids")
    List<Room> fetchViews(@Param("ids") Collection<Long> ids);

    @Query("select distinct r from Room r left join fetch r.images where r.id in :ids")
    List<Room> fetchImages(@Param("ids") Collection<Long> ids);

    // Hotel.averagePrice = AVG(Room.price) của mọi phòng thuộc hotel. JPQL AVG()
    // luôn trả Double, null nếu hotel chưa có phòng nào.
    @Query("select avg(r.price) from Room r where r.hotel.id = :hotelId")
    Double avgPriceByHotel(@Param("hotelId") Long hotelId);

    // ResRoomTypeDTO.minPrice: giá thấp nhất trong các phòng của từng loại -> [roomTypeId, BigDecimal].
    @Query("select r.roomType.id, min(r.price) from Room r where r.roomType.id in :ids group by r.roomType.id")
    List<Object[]> minPriceByRoomTypeIds(@Param("ids") Collection<Long> ids);

    // View gộp (DISTINCT) từ các phòng của 1 loại phòng / 1 hotel.
    @Query("select distinct v from Room r join r.views v where r.roomType.id = :id order by v.id")
    List<View> findViewsByRoomType(@Param("id") Long id);

    @Query("select distinct v from Room r join r.views v where r.hotel.id = :hotelId order by v.id")
    List<View> findViewsByHotel(@Param("hotelId") Long hotelId);

    // Bản theo lô cho danh sách loại phòng: mỗi dòng = {Long roomTypeId, View view}.
    // Có thể trùng (nhiều phòng cùng view) — service tự gộp DISTINCT theo view id.
    @Query("select r.roomType.id, v from Room r join r.views v where r.roomType.id in :ids order by v.id")
    List<Object[]> findViewsByRoomTypeIds(@Param("ids") Collection<Long> ids);

    // Tổng số phòng theo loại phòng: mỗi dòng = {Long roomTypeId, Long count}.
    @Query("select r.roomType.id, count(r) from Room r where r.roomType.id in :ids group by r.roomType.id")
    List<Object[]> countByRoomTypeIds(@Param("ids") Collection<Long> ids);

    // Phòng còn trống của 1 loại phòng trong [checkIn, checkOut):
    //  - status = AVAILABLE (MAINTENANCE không tính)
    //  - viewId != null -> chỉ phòng có view đó; null -> không lọc view
    //  - NO active room_calendar row (expiresAt null or > now) in [checkIn, checkOut)
    //    (docs/modules/Booking/RoomCalendar.md). Expired Pending does not block;
    //    another booking's checkOut day has no row.
    @Query("""
            select r from Room r
            where r.roomType.id = :roomTypeId
              and r.status = com.Mini_OTA.rebuild.util.constant.RoomStatus.AVAILABLE
              and (:viewId is null or exists (
                    select 1 from Room r2 join r2.views v2 where r2.id = r.id and v2.id = :viewId))
              and not exists (
                    select 1 from RoomCalendar rc
                    where rc.room = r
                      and rc.id.nightDate >= :checkIn
                      and rc.id.nightDate < :checkOut
                      and (rc.expiresAt is null or rc.expiresAt > :now))
            order by r.roomNumber
            """)
    List<Room> findAvailable(@Param("roomTypeId") Long roomTypeId,
                             @Param("viewId") Long viewId,
                             @Param("checkIn") LocalDate checkIn,
                             @Param("checkOut") LocalDate checkOut,
                             @Param("now") LocalDateTime now);

    // Như findAvailable nhưng đếm theo lô loại phòng (không lọc view) cho
    // GET /hotels/{id}/room-types. Mỗi dòng = {Long roomTypeId, Long count}.
    @Query("""
            select r.roomType.id, count(r) from Room r
            where r.roomType.id in :ids
              and r.status = com.Mini_OTA.rebuild.util.constant.RoomStatus.AVAILABLE
              and not exists (
                    select 1 from RoomCalendar rc
                    where rc.room = r
                      and rc.id.nightDate >= :checkIn
                      and rc.id.nightDate < :checkOut
                      and (rc.expiresAt is null or rc.expiresAt > :now))
            group by r.roomType.id
            """)
    List<Object[]> countAvailableByRoomTypeIds(@Param("ids") Collection<Long> ids,
                                               @Param("checkIn") LocalDate checkIn,
                                               @Param("checkOut") LocalDate checkOut,
                                               @Param("now") LocalDateTime now);

    // Held nights of the room (active room_calendar rows, nightDate >= today);
    // RoomService.delete returns 409 if > 0.
    @Query("""
            select count(rc) from RoomCalendar rc
            where rc.id.roomId = :roomId
              and rc.id.nightDate >= :today
              and (rc.expiresAt is null or rc.expiresAt > :now)
            """)
    long countUpcomingBookings(@Param("roomId") Long roomId,
                               @Param("today") LocalDate today,
                               @Param("now") LocalDateTime now);

    // Mọi booking (kể cả đã qua / đã huỷ) của phòng — booking_rooms.room_id là
    // khoá ngoại NOT NULL, còn dòng nào thì không xoá được phòng.
    @Query("select count(br) from BookingRoom br where br.room.id = :roomId")
    long countAllBookings(@Param("roomId") Long roomId);

    // Mọi booking của các phòng thuộc hotel — xoá hotel bị chặn 409 nếu > 0
    // (Room.bookingRooms không còn cascade xoá lịch sử booking).
    @Query("select count(br) from BookingRoom br where br.room.hotel.id = :hotelId")
    long countBookingsByHotelId(@Param("hotelId") Long hotelId);

    // Tag khuyến mãi cho khách (docs/modules/Discount/DISCOUNT_API.md mục 4):
    // discount cùng hotel với phòng, active, chưa hết hạn (endDate >= today),
    // áp cho phòng (discount_rooms chứa phòng, hoặc rỗng = mọi phòng). Mỗi dòng
    // = {Long roomId, Discounts discount}; 1 query cho cả lô phòng (không N+1).
    @Query("""
            select r.id, d from Room r, Discounts d
            where r.id in :roomIds
              and d.hotel = r.hotel
              and d.active = true
              and d.endDate >= :today
              and (d.rooms is empty or r member of d.rooms)
            order by d.startDate asc, d.id asc
            """)
    List<Object[]> findDiscountTagsByRoomIds(@Param("roomIds") Collection<Long> roomIds, @Param("today") LocalDate today);

    // Cùng quy tắc như findDiscountTagsByRoomIds nhưng gom theo loại phòng
    // (Discount vẫn gắn theo Room). Mỗi dòng = {Long roomTypeId, Discounts};
    // có thể trùng discount (nhiều phòng cùng loại) — service tự gộp theo id.
    // Loại phòng chưa có phòng nào thì không có tag.
    @Query("""
            select r.roomType.id, d from Room r, Discounts d
            where r.roomType.id in :roomTypeIds
              and d.hotel = r.hotel
              and d.active = true
              and d.endDate >= :today
              and (d.rooms is empty or r member of d.rooms)
            order by d.startDate asc, d.id asc
            """)
    List<Object[]> findDiscountTagsByRoomTypeIds(@Param("roomTypeIds") Collection<Long> roomTypeIds, @Param("today") LocalDate today);

    // Discount có thể áp cho các phòng trong khoảng đêm [firstNight, lastNight]
    // (BookingService.create). Lọc thô ở DB; chọn discount từng đêm do
    // DiscountPricing làm. Mỗi dòng = {Long roomId, Discounts discount}.
    @Query("""
            select r.id, d from Room r, Discounts d
            where r.id in :roomIds
              and d.hotel = r.hotel
              and d.active = true
              and d.startDate <= :lastNight
              and d.endDate >= :firstNight
              and (d.rooms is empty or r member of d.rooms)
            """)
    List<Object[]> findApplicableDiscountsByRoomIds(@Param("roomIds") Collection<Long> roomIds,
                                                    @Param("firstNight") LocalDate firstNight,
                                                    @Param("lastNight") LocalDate lastNight);
}
