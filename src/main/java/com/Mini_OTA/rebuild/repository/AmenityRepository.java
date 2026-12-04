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

    // Kiểm tra id + scope 1 lần: id nào không có trong kết quả = không tồn tại
    // hoặc sai scope -> 400.
    List<Amenities> findByIdInAndScope(Collection<Long> ids, AmenityScope scope);

    // Tên duy nhất trong cùng scope, không phân biệt hoa thường (tên đã trim ở service).
    boolean existsByNameIgnoreCaseAndScope(String name, AmenityScope scope);

    boolean existsByNameIgnoreCaseAndScopeAndIdNot(String name, AmenityScope scope, Long id);

    // Xoá tiện nghi: load luôn các RoomType/Hotel đang gắn để gỡ liên kết trước.
    @Query("select distinct a from Amenities a left join fetch a.roomTypes left join fetch a.hotels where a.id = :id")
    Optional<Amenities> findDetail(@Param("id") Long id);
}
