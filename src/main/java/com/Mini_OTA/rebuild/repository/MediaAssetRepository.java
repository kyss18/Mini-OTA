package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.MediaAsset;
import com.Mini_OTA.rebuild.util.constant.MediaKind;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MediaAssetRepository extends JpaRepository<MediaAsset, String> {
    List<MediaAsset> findByOwnerTypeAndOwnerIdOrderBySortOrderAsc(MediaOwnerType ownerType, Long ownerId);

    List<MediaAsset> findByOwnerTypeAndOwnerIdAndKindOrderBySortOrderAsc(
            MediaOwnerType ownerType, Long ownerId, MediaKind kind);

    // Dùng cho TourService: ảnh PANORAMA của nhiều room cùng lúc.
    List<MediaAsset> findByKindAndOwnerTypeAndOwnerIdInOrderBySortOrderAsc(
            MediaKind kind, MediaOwnerType ownerType, java.util.Collection<Long> ownerIds);

    // Dùng cho MediaService.syncLegacyThumbnailsFromMediaAssets (backfill
    // Hotel.image/Room.thumbnail hàng loạt) — không lọc theo owner cụ thể.
    List<MediaAsset> findByKind(MediaKind kind);

    // Ảnh MỒ CÔI: chủ đã bị xoá. Bảng này cố ý không có khoá ngoại tới hotels/rooms
    // (xem MediaAsset) nên phải tự đối chiếu. Xem MediaService.findOrphans.
    @Query("select m from MediaAsset m where m.ownerType = com.Mini_OTA.rebuild.util.constant.MediaOwnerType.HOTEL "
            + "and not exists (select 1 from Hotel h where h.id = m.ownerId)")
    List<MediaAsset> findOrphansOfHotels();

    @Query("select m from MediaAsset m where m.ownerType = com.Mini_OTA.rebuild.util.constant.MediaOwnerType.ROOM "
            + "and not exists (select 1 from Room r where r.id = m.ownerId)")
    List<MediaAsset> findOrphansOfRooms();

    @Query("select m from MediaAsset m where m.ownerType = com.Mini_OTA.rebuild.util.constant.MediaOwnerType.ROOM_TYPE "
            + "and not exists (select 1 from RoomType rt where rt.id = m.ownerId)")
    List<MediaAsset> findOrphansOfRoomTypes();
}
