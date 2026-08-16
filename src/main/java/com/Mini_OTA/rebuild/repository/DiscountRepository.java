package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Discounts;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DiscountRepository extends JpaRepository<Discounts, Long>, JpaSpecificationExecutor<Discounts> {
    @Query("select d from Discounts d left join fetch d.details dd left join fetch dd.room where d.id =:id")
    Optional<Discounts> findDetail(Long id);
}
