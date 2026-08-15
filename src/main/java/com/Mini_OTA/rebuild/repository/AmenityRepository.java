package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Province;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AmenityRepository extends JpaRepository<Amenities, Long>, JpaSpecificationExecutor<Amenities> {
    Boolean existsByNameAndIcon(String name, String icon);
    @Query("select distinct a from Amenities a left join a.rooms r left join r.amenities where a.id=:id")
    Optional<Amenities> findDetail(Long id);
    String name(String name);
}
