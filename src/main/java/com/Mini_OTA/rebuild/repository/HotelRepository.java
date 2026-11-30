package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelDTo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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
    // Toạ độ lưu dạng chuỗi và admin nhập tay: CASE đảm bảo chỉ tính khoảng cách với
    // toạ độ hợp lệ, vì ST_Distance_Sphere ném lỗi khi ra ngoài miền giá trị — nếu không,
    // một hotel nhập sai sẽ làm hỏng tìm kiếm của mọi người. Gần nhất xếp trước.
    @Query(value = """
            SELECT h.* FROM hotels h
            WHERE h.id <> 0
              AND (:query IS NULL OR h.name LIKE CONCAT('%', :query, '%'))
              AND CASE
                    WHEN h.latitude REGEXP '^-?[0-9]+([.][0-9]+)?$'
                     AND h.longitude REGEXP '^-?[0-9]+([.][0-9]+)?$'
                     AND CAST(h.latitude AS DECIMAL(10,6)) BETWEEN -90 AND 90
                     AND CAST(h.longitude AS DECIMAL(10,6)) BETWEEN -180 AND 180
                    THEN ST_Distance_Sphere(
                           POINT(CAST(h.longitude AS DECIMAL(10,6)), CAST(h.latitude AS DECIMAL(10,6))),
                           POINT(:lng, :lat)) <= :radiusMeters
                    ELSE FALSE
                  END
            ORDER BY ST_Distance_Sphere(
                       POINT(CAST(h.longitude AS DECIMAL(10,6)), CAST(h.latitude AS DECIMAL(10,6))),
                       POINT(:lng, :lat))
            """, nativeQuery = true)
    List<Hotel> findNearby(@Param("lat") double lat, @Param("lng") double lng,
                           @Param("radiusMeters") double radiusMeters, @Param("query") String query);

    long countByImageStartingWith(String prefix);
    List<Hotel> findByImageStartingWith(String prefix);

    // Hotel "hệ thống" id=0 — đại diện cho admin toàn quyền (không quản lý 1
    // hotel cụ thể nào), xem StartupRunner.seedSystemHotel(). hotels.id là
    // AUTO_INCREMENT nên chèn literal 0 cần bật NO_AUTO_VALUE_ON_ZERO cho
    // đúng session — mặc định MySQL coi 0 giống NULL (tự sinh id mới, không
    // phải 0 thật) nếu thiếu cờ này. 2 method dưới PHẢI được gọi trong CÙNG 1
    // transaction (cùng connection) để cờ session áp dụng đúng lúc insert.
    @Modifying
    @Query(value = "SET SESSION sql_mode = CONCAT(@@sql_mode, ',NO_AUTO_VALUE_ON_ZERO')", nativeQuery = true)
    void enableZeroAutoIncrementForThisSession();

    @Modifying
    @Query(value = "INSERT IGNORE INTO hotels (id, name, address) VALUES (0, :name, :address)", nativeQuery = true)
    void insertSystemHotelRow(@Param("name") String name, @Param("address") String address);
}
