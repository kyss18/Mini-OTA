package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Discounts;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface DiscountRepository extends JpaRepository<Discounts, Long>, JpaSpecificationExecutor<Discounts> {
    // Danh sách quản trị: lấy kèm hotel (hotelId/hotelName) trong cùng query;
    // rooms (roomIds) nạp theo lô nhờ @BatchSize trên Discounts.rooms.
    @Override
    @EntityGraph(attributePaths = {"hotel"})
    Page<Discounts> findAll(Specification<Discounts> spec, Pageable pageable);

    // Xoá discount: booking cũ đã snapshot tên/giá trị/số tiền nên chỉ cần gỡ
    // khoá ngoại (tương đương ON DELETE SET NULL), chạy chung transaction với
    // delete ở DiscountService.delete.
    @Modifying(flushAutomatically = true)
    @Query("update BookingRoom br set br.discount = null where br.discount.id = :discountId")
    int detachFromBookingRooms(@Param("discountId") Long discountId);

    @Modifying(flushAutomatically = true)
    @Query("update BookingRoomDiscount brd set brd.discount = null where brd.discount.id = :discountId")
    int detachFromBookingRoomDiscounts(@Param("discountId") Long discountId);
}
