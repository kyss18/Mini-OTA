package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.RoomType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoomTypeReopository extends JpaRepository<RoomType, Long>, JpaSpecificationExecutor<RoomType> {
    Optional<RoomType> findByIdAndRoomTypeName(Long id, String roomTypeName);
}
