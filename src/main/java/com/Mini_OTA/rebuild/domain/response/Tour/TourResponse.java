package com.Mini_OTA.rebuild.domain.response.Tour;

import com.Mini_OTA.rebuild.util.constant.HotspotType;

import java.util.List;

// Toàn bộ đồ thị tour của 1 hotel trong 1 payload — viewer luôn cần cả hotel
// (từ 1 phòng vẫn đi ra hành lang sang phòng khác được). Song ngữ: trả cả
// nameVi/nameEn để FE tự chọn theo ngôn ngữ đang dùng (En trống -> lùi về Vi).
public record TourResponse(Long hotelId, String startSceneId, List<SceneDto> scenes) {

    public record SceneDto(
            String id,
            String mediaId,
            String imageUrl,
            Long roomId,
            Long roomTypeId,
            String nameVi,
            String nameEn,
            boolean entry,
            int sortOrder,
            List<HotspotDto> hotspots) {
    }

    public record HotspotDto(
            String id,
            HotspotType type,
            double yaw,
            double pitch,
            String nameVi,
            String nameEn,
            String descriptionVi,
            String descriptionEn,
            String targetSceneId) {
    }
}
