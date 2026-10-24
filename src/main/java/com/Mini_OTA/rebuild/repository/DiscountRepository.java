package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Discounts;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface DiscountRepository extends JpaRepository<Discounts, Long>, JpaSpecificationExecutor<Discounts> {

    // Gọi trước khi xoá 1 phòng: bảng nối do Discounts sở hữu nên xoá Room không tự dọn.
    @Modifying
    @Query(value = "DELETE FROM discount_rooms WHERE room_id = :roomId", nativeQuery = true)
    void unlinkRoom(@Param("roomId") Long roomId);
}
