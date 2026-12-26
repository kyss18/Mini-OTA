package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AmenityRepository extends JpaRepository<Amenities, Long>, JpaSpecificationExecutor<Amenities> {
    List<Amenities> findByScope(AmenityScope scope);

    List<Amenities> findByIdInAndScope(Collection<Long> ids, AmenityScope scope);

    boolean existsByNameIgnoreCaseAndScope(String name, AmenityScope scope);

    boolean existsByNameIgnoreCaseAndScopeAndIdNot(String name, AmenityScope scope, Long id);

    @Query("select distinct a from Amenities a left join fetch a.roomTypes left join fetch a.hotels where a.id = :id")
    Optional<Amenities> findDetail(@Param("id") Long id);
}
