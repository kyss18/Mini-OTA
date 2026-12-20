package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.PanoramaHotspot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface PanoramaHotspotRepository extends JpaRepository<PanoramaHotspot, String> {
    @Query("select h from PanoramaHotspot h left join fetch h.targetScene "
            + "where h.scene.id in :sceneIds order by h.sortOrder asc, h.id asc")
    List<PanoramaHotspot> findBySceneIds(@Param("sceneIds") Collection<String> sceneIds);

    // Hotspot CỦA CÁC SCENE KHÁC đang trỏ tới scene này (hotspot của chính nó
    // không tính — chúng đi theo scene khi bị xoá). Dùng để báo trước khi xoá.
    @Query("select h from PanoramaHotspot h join fetch h.scene s left join fetch s.room "
            + "where h.targetScene.id = :sceneId and s.id <> :sceneId order by s.sortOrder asc, h.sortOrder asc")
    List<PanoramaHotspot> findIncoming(@Param("sceneId") String sceneId);

    // Hotspot của scene NGOÀI phòng (hành lang, hoặc phòng khác) đang trỏ vào scene
    // của phòng này — hotspot giữa các scene trong cùng phòng không tính vì chúng
    // biến mất cùng nhau. Dùng để báo trước khi xoá phòng. Trả về dòng phẳng, CỐ Ý
    // không nạp entity: DB sắp cascade xoá các scene này, entity còn nằm trong
    // persistence context sẽ gây lỗi lúc flush (xem PanoramaSceneRepository.findIdByMediaId).
    // Room không còn field name: tên phòng = "<loại phòng> - <số phòng>" (như Room.displayName).
    @Query("select s.nameVi as sceneName, concat(rt.name, ' - ', r.roomNumber) as scopeName, h.nameVi as hotspotName "
            + "from PanoramaHotspot h join h.scene s left join s.room r left join r.roomType rt join h.targetScene t "
            + "where t.room.id = :roomId and (s.room is null or s.room.id <> :roomId) "
            + "order by s.sortOrder asc, h.sortOrder asc")
    List<IncomingLink> findIncomingToRoom(@Param("roomId") Long roomId);

    // scopeName = tên phòng của scene nguồn, null nếu là scene cấp hotel.
    interface IncomingLink {
        String getSceneName();

        String getScopeName();

        String getHotspotName();
    }

    @Modifying
    @Query("delete from PanoramaHotspot h where h.scene.id = :sceneId")
    void deleteAllByScene(@Param("sceneId") String sceneId);
}
