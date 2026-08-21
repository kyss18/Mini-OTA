package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.View;
import com.Mini_OTA.rebuild.domain.Wishlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface WishlistRepository extends JpaRepository<Wishlist, Long> {
    Iterable<Long> user(User user);

    List<Wishlist> findAllByUserId(Long userId);
    Optional<Wishlist> findByRoomIdAndUserId(Long roomId, Long userId);
}
