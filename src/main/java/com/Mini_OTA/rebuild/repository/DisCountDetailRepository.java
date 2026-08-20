package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.DiscountDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DisCountDetailRepository extends JpaRepository<DiscountDetail, Long> {
}
