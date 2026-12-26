package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.BookingRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BookingRoomRepository extends JpaRepository<BookingRoom, Long> {
}
