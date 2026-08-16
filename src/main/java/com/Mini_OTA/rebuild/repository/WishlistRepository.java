package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.View;
import com.Mini_OTA.rebuild.domain.Wishlist;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WishlistRepository extends JpaRepository<Wishlist, Long> {
}
