package com.Mini_OTA.rebuild.media;

import org.springframework.data.jpa.repository.JpaRepository;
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
}
