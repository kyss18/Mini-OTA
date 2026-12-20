package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.View;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ViewRepository extends JpaRepository<View, Long> {
    boolean existsByNameAndIcon(String name, String icon);
    @Query("select distinct v from View v left join fetch v.rooms r left join fetch r.amenities where v.id=:id")
    Optional<View> findDetail(Long id);

    Boolean existsByName(String name);
}
