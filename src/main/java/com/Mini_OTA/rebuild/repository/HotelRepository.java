package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelDTo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HotelRepository extends JpaRepository<Hotel, Long>, JpaSpecificationExecutor<Hotel> {

    Optional<ResHotelDTo> findProjectedById(Long id);
    @Query("""

SELECT h

FROM Hotel h

JOIN FETCH h.ward hw

JOIN FETCH hw.province


""")
    Page<Hotel> findByMe(Pageable pageable);
    long countByImageStartingWith(String prefix);
    List<Hotel> findByImageStartingWith(String prefix);
}
