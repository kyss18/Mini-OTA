package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Province;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProvincesRepository extends JpaRepository<Province, Long> {
}
