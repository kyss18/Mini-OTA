package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.PanoramaScene;
import com.Mini_OTA.rebuild.domain.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PanoramaSceneRepository extends JpaRepository<PanoramaScene, String> {
    // JOIN FETCH media + room để dựng cả tour trong 1 query, không N+1.
    @Query("select s from PanoramaScene s join fetch s.media left join fetch s.room "
            + "where s.hotel.id = :hotelId order by s.sortOrder asc, s.id asc")
    List<PanoramaScene> findTourScenes(@Param("hotelId") Long hotelId);

    boolean existsByMedia_Id(String mediaId);

    // Chỉ lấy ID (scalar), CỐ Ý không nạp entity: khi xoá ảnh, DB cascade xoá dòng
    // scene; nếu entity PanoramaScene còn nằm trong persistence context (trỏ tới
    // MediaAsset đã xoá) thì lúc flush Hibernate ném TransientPropertyValueException.
    // Xem TourMediaDeleteHook.findBlockers.
    @Query("select s.id from PanoramaScene s where s.media.id = :mediaId")
    Optional<String> findIdByMediaId(@Param("mediaId") String mediaId);

    // Phòng đổi loại -> scene của phòng đổi theo (RoomService.updateEntity).
    @Modifying
    @Query("update PanoramaScene s set s.roomType = :roomType where s.room.id = :roomId")
    void updateRoomTypeByRoomId(@Param("roomId") Long roomId, @Param("roomType") RoomType roomType);

    // room == null: các scene cấp hotel.
    List<PanoramaScene> findByHotel_IdAndRoomIsNull(Long hotelId);

    List<PanoramaScene> findByHotel_IdAndRoom_Id(Long hotelId, Long roomId);
}
