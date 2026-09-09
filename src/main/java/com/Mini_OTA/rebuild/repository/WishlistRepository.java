package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.View;
import com.Mini_OTA.rebuild.domain.Wishlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WishlistRepository extends JpaRepository<Wishlist, Long> {
    Iterable<Long> user(User user);

    List<Wishlist> findAllByUserId(Long userId);
    Optional<Wishlist> findByRoomIdAndUserId(Long roomId, Long userId);

    // Check nhanh "user này đã lưu room này chưa" bằng đúng 1 query, trả boolean.
    @Query("select (count(w) > 0) from Wishlist w where w.room.id = :roomId and w.user.id = :userId")
    boolean existsByRoomAndUser(@Param("roomId") Long roomId, @Param("userId") Long userId);

    // Danh sách roomId user này đã lưu — 1 query, chỉ lấy id (không kéo entity
    // Wishlist/Room). Dùng để gắn cờ wishlisted cho từng phòng trong list.
    @Query("select w.room.id from Wishlist w where w.user.id = :userId")
    List<Long> findRoomIdsByUserId(@Param("userId") Long userId);
}
