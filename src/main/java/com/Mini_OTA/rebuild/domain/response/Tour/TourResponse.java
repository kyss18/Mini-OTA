package com.Mini_OTA.rebuild.domain.response.Tour;

import com.Mini_OTA.rebuild.util.constant.HotspotType;

import java.util.List;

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
            Double heading,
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
