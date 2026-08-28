package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Ward;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WardRepository extends JpaRepository<Ward, String> {

    List<Ward> findByProvinceId(String provinceId);
}
