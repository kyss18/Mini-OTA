package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.DiscountDetail;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;

@Repository
public interface DisCountDetailRepository extends JpaRepository<DiscountDetail, Long> {
    @Modifying
    @Query("""

    DELETE FROM DiscountDetail dd

    WHERE dd.room.id = :roomId

      AND dd.discounts.id IN :discountIds

""")

    void deleteByRoomIdAndDiscountIds(

            @Param("roomId") Long roomId,

            @Param("discountIds") Collection<Long> discountIds

    );
}
