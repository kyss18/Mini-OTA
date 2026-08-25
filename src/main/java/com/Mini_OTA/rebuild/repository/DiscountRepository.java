package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Discounts;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface DiscountRepository extends JpaRepository<Discounts, Long>, JpaSpecificationExecutor<Discounts> {
//    @Query("select d from Discounts d left join fetch d.rooms dr where d.id=:id")
//    Optional<Discounts> findDetail(Long id);
@Query("""

    SELECT d

    FROM Discounts d

    WHERE d.id IN :discountIds

      AND d.user.id = :userId

""")

List<Discounts> findAllByIdsAndOwnerId(
        @Param("discountIds") List<Long> discountIds,
        @Param("userId") Long userId

);
@Query("select d from Discounts d join fetch d.user where d.id in :discountId")
    List<Discounts> findAllByIds(List<Long> discountId);


}
